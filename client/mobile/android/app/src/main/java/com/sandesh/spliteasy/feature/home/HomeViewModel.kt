package com.sandesh.spliteasy.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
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

internal const val HomeActivityLimit = 3

data class HomeUiState(
    val isLoading: Boolean = false,
    val refreshing: Boolean = false,
    val hasError: Boolean = false,
    val recentTransactions: List<TransactionDTO> = emptyList(),
    val analytics: PersonalAnalyticsDTO? = null,
    val analyticsFailed: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(private val repository: TransactionsRepository) :
    ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()
    private var seenLedgerRevision: Pair<Int, Int>? = null
    private var pendingRefresh = false
    private var dataGeneration = 0
    private var recentLoaded = false

    init {
        load(refreshing = false)
    }

    suspend fun poll(): Boolean {
        if (_uiState.value.isLoading || !recentLoaded) return true
        return loadOverview(polling = true)
    }

    fun refreshIfLedgerChanged(revision: Int, membershipRevision: Int = 0) {
        val revisions = revision to membershipRevision
        val previous = seenLedgerRevision
        seenLedgerRevision = revisions
        if (previous != null && previous != revisions) {
            if (_uiState.value.isLoading) pendingRefresh = true else load(refreshing = false)
        }
    }

    fun refresh() = load(refreshing = true)

    private fun load(refreshing: Boolean) {
        if (_uiState.value.isLoading) return
        dataGeneration++
        _uiState.update { it.copy(isLoading = true, refreshing = refreshing) }
        viewModelScope.launch {
            loadOverview(polling = false)
            if (pendingRefresh) {
                pendingRefresh = false
                load(refreshing = false)
            }
        }
    }

    private suspend fun loadOverview(polling: Boolean): Boolean = supervisorScope {
        val generation = dataGeneration
        val today = LocalDate.now()
        val from = today.withDayOfMonth(1).toString()
        val to = today.plusDays(1).toString()
        val skipAnalytics =
            polling && _uiState.value.analytics == null && _uiState.value.analyticsFailed
        val recentRequest = async {
            read { repository.getTransactions(HomeActivityLimit, null, null).items }
        }
        val analyticsRequest = async {
            if (skipAnalytics) null else read { repository.analytics(from, to) }
        }
        val recent = recentRequest.await()
        val analytics = analyticsRequest.await()
        currentCoroutineContext().ensureActive()
        if (generation != dataGeneration) return@supervisorScope true
        if (recent != null) recentLoaded = true
        _uiState.update { previous ->
            previous.copy(
                isLoading = false,
                refreshing = false,
                recentTransactions = recent?.take(HomeActivityLimit) ?: previous.recentTransactions,
                hasError = recent == null && (!polling || previous.hasError),
                analytics = analytics ?: previous.analytics,
                analyticsFailed =
                    if (skipAnalytics) previous.analyticsFailed
                    else analytics == null && (!polling || previous.analyticsFailed),
            )
        }
        recent != null && (analytics != null || skipAnalytics)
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
