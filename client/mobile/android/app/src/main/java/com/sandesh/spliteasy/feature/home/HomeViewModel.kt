package com.sandesh.spliteasy.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.GroupsRepository.Companion.GROUP_PAGE_SIZE
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

internal const val HomeActivityLimit = 20

data class HomeActivity(val expenses: Int, val settlements: Int)

data class HomeUiState(
    val activity: HomeActivity? = null,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val recentTransactions: List<TransactionDTO> = emptyList(),
    val groups: List<GroupDTO> = emptyList(),
    val groupsFailed: Boolean = false,
    val moreGroups: Boolean = false,
    val loadingMoreGroups: Boolean = false,
)

@HiltViewModel
class HomeViewModel
@Inject
constructor(
    private val repository: TransactionsRepository,
    private val groups: GroupsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    private var seenLedgerRevision: Pair<Int, Int>? = null
    private var pendingRefresh = false
    private var groupsOffset = 0
    private var dataGeneration = 0

    suspend fun poll(): Boolean {
        val current = _uiState.value
        if (current.isLoading || current.loadingMoreGroups || current.activity == null) return true
        return loadOverview(preservePages = true)
    }

    fun refreshIfLedgerChanged(revision: Int, membershipRevision: Int = 0) {
        val revisions = revision to membershipRevision
        val previous = seenLedgerRevision
        seenLedgerRevision = revisions
        if (previous != null && previous != revisions) {
            if (_uiState.value.isLoading || _uiState.value.loadingMoreGroups) pendingRefresh = true
            else refresh()
        }
    }

    init {
        refresh()
    }

    fun refresh() {
        if (_uiState.value.isLoading || _uiState.value.loadingMoreGroups) return
        dataGeneration++
        _uiState.update { it.copy(isLoading = true, hasError = false) }
        viewModelScope.launch {
            loadOverview(preservePages = false)
            flushPendingRefresh()
        }
    }

    private suspend fun loadOverview(preservePages: Boolean): Boolean = supervisorScope {
        val generation = dataGeneration
        val recentRequest = async {
            read { repository.getTransactions(HomeActivityLimit, null, null).items }
        }
        val groupRequest = async {
            read {
                if (preservePages) groups.getLoadedGroups(groupsOffset)
                else groups.getGroups(GROUP_PAGE_SIZE, 0)
            }
        }
        val recent = recentRequest.await()
        val rows = groupRequest.await()
        currentCoroutineContext().ensureActive()
        if (generation != dataGeneration) return@supervisorScope true
        if (rows != null) groupsOffset = rows.size
        _uiState.update { previous ->
            previous.copy(
                isLoading = false,
                activity = recent?.let(::activitySummary) ?: previous.activity,
                recentTransactions = recent?.take(3) ?: previous.recentTransactions,
                hasError = recent == null && (!preservePages || previous.hasError),
                groups = rows ?: previous.groups,
                groupsFailed = rows == null && (!preservePages || previous.groupsFailed),
                moreGroups =
                    rows?.let {
                        it.isNotEmpty() && it.size % GROUP_PAGE_SIZE == 0
                    } ?: previous.moreGroups,
            )
        }
        recent != null && rows != null
    }

    fun loadMoreGroups() {
        val state = _uiState.value
        if (state.isLoading || state.loadingMoreGroups || !state.moreGroups) return
        dataGeneration++
        _uiState.update { it.copy(loadingMoreGroups = true, groupsFailed = false) }
        viewModelScope.launch {
            val page = read { groups.getGroups(GROUP_PAGE_SIZE, groupsOffset) }
            if (page != null) groupsOffset += page.size
            _uiState.update {
                it.copy(
                    groups =
                        if (page == null) it.groups
                        else (it.groups + page).distinctBy { group -> group.id },
                    loadingMoreGroups = false,
                    groupsFailed = page == null,
                    moreGroups =
                        page?.let { rows -> rows.size == GROUP_PAGE_SIZE } ?: it.moreGroups,
                )
            }
            flushPendingRefresh()
        }
    }

    private fun flushPendingRefresh() {
        if (pendingRefresh) {
            pendingRefresh = false
            refresh()
        }
    }

    private fun activitySummary(rows: List<TransactionDTO>) =
        HomeActivity(
            rows.count { it.type == TransactionType.Expense },
            rows.count { it.type == TransactionType.Settlement },
        )

    private suspend fun <T> read(block: suspend () -> T): T? =
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
}
