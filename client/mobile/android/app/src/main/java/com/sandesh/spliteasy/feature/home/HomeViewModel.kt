package com.sandesh.spliteasy.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.ProgressionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.LedgerRepository
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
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
    val progression: ProgressionDTO? = null,
    val progressionFailed: Boolean = false,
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
    private val ledger: LedgerRepository,
    private val groups: GroupsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    private var seenLedgerRevision: Pair<Int, Int>? = null
    private var pendingRefresh = false
    private var groupsOffset = 0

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
        _uiState.update { it.copy(isLoading = true, hasError = false, progressionFailed = false) }
        viewModelScope.launch {
            supervisorScope {
                val recentRequest = async {
                    read { repository.getTransactions(HomeActivityLimit, null, null).items }
                }
                val progressionRequest = async { read { ledger.progression() } }
                val groupRequest = async { read { groups.getGroups(20, 0) } }
                val recent = recentRequest.await()
                val progression = progressionRequest.await()
                val groupPage = groupRequest.await()
                if (groupPage != null) groupsOffset = groupPage.size
                _uiState.update { previous ->
                    previous.copy(
                        isLoading = false,
                        hasError = recent == null,
                        activity =
                            recent?.let {
                                HomeActivity(
                                    it.count { row -> row.type == TransactionType.Expense },
                                    it.count { row -> row.type == TransactionType.Settlement },
                                )
                            } ?: previous.activity,
                        recentTransactions = recent?.take(3) ?: previous.recentTransactions,
                        progression = progression ?: previous.progression,
                        progressionFailed = progression == null,
                        groups = groupPage ?: previous.groups,
                        groupsFailed = groupPage == null,
                        moreGroups = groupPage?.let { it.size == 20 } ?: previous.moreGroups,
                    )
                }
            }
            flushPendingRefresh()
        }
    }

    fun loadMoreGroups() {
        val state = _uiState.value
        if (state.isLoading || state.loadingMoreGroups || !state.moreGroups) return
        _uiState.update { it.copy(loadingMoreGroups = true, groupsFailed = false) }
        viewModelScope.launch {
            val page = read { groups.getGroups(20, groupsOffset) }
            if (page != null) groupsOffset += page.size
            _uiState.update {
                it.copy(
                    groups =
                        if (page == null) it.groups
                        else (it.groups + page).distinctBy { group -> group.id },
                    loadingMoreGroups = false,
                    groupsFailed = page == null,
                    moreGroups = page?.let { rows -> rows.size == 20 } ?: it.moreGroups,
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

    private suspend fun <T> read(block: suspend () -> T): T? =
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
}
