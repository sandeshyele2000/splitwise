package com.sandesh.spliteasy.feature.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryFilter(val apiValue: String?) {
    All(null), Expenses("expense"), Settlements("settlement"),
}

data class HistoryUiState(
    val filter: HistoryFilter = HistoryFilter.All,
    val userId: Long? = null,
    val transactions: List<TransactionDTO> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasError: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val nextCursor: String? = null,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: TransactionsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        HistoryUiState(filter = HistoryFilter.entries.firstOrNull {
            it.name == savedStateHandle.get<String>(FILTER)
        } ?: HistoryFilter.All),
    )
    val uiState = _uiState.asStateFlow()
    private var request: Job? = null

    private var seenLedgerRevision: Int? = null

    fun refreshIfLedgerChanged(revision: Int) {
        val previous = seenLedgerRevision
        seenLedgerRevision = revision
        if (previous != null && previous != revision) refresh()
    }

    init {
        refresh()
    }

    fun onFilterChange(filter: HistoryFilter) {
        if (filter == _uiState.value.filter) return
        savedStateHandle[FILTER] = filter.name
        _uiState.value = HistoryUiState(filter = filter)
        refresh()
    }

    fun refresh() = loadPage(append = false)

    fun loadMore() = loadPage(append = true)

    private fun loadPage(append: Boolean) {
        val current = _uiState.value
        if (append && (current.isLoading || current.isLoadingMore || current.hasError || current.nextCursor == null)) return
        if (!append) request?.cancel()
        _uiState.update {
            it.copy(
                isLoading = !append, isLoadingMore = append,
                hasError = false, loadMoreFailed = false,
            )
        }
        request = viewModelScope.launch {
            try {
                val page = repository.getTransactions(
                    limit = PAGE_SIZE,
                    cursor = if (append) current.nextCursor else null,
                    type = current.filter.apiValue,
                )
                currentCoroutineContext().ensureActive()
                _uiState.update {
                    it.copy(
                        userId = page.userId,
                        transactions = (if (append) it.transactions + page.items else page.items).distinctBy { item -> item.key },
                        nextCursor = page.nextCursor,
                        isLoading = false, isLoadingMore = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                _uiState.update {
                    it.copy(
                        isLoading = false, isLoadingMore = false,
                        hasError = !append, loadMoreFailed = append,
                    )
                }
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val FILTER = "history_filter"
    }
}
