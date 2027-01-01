package com.sandesh.spliteasy.feature.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HistoryFilter(val apiValue: String?) {
    All(null),
    Expenses("expense"),
    Settlements("settlement"),
}

data class HistoryUiState(
    val filter: HistoryFilter = HistoryFilter.All,
    val selectedDate: LocalDate = LocalDate.now(),
    val rangeStart: LocalDate? = null,
    val rangeEnd: LocalDate? = null,
    val zoneId: String = ZoneId.systemDefault().id,
    val userId: Long? = null,
    val transactions: List<TransactionDTO> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasError: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val nextCursor: String? = null,
    val isRefreshing: Boolean = false,
)

@HiltViewModel
class HistoryViewModel
@Inject
constructor(
    private val repository: TransactionsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            HistoryUiState(
                filter =
                    HistoryFilter.entries.firstOrNull {
                        it.name == savedStateHandle.get<String>(FILTER)
                    } ?: HistoryFilter.All,
                selectedDate = savedDate(DATE) ?: LocalDate.now(),
                rangeStart = savedDate(RANGE_START),
                rangeEnd = savedDate(RANGE_END),
            )
        )
    val uiState = _uiState.asStateFlow()
    private var request: Job? = null
    private var dataGeneration = 0

    suspend fun poll(): Boolean {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || current.userId == null) return true
        val generation = dataGeneration
        return try {
            val (from, to) = activityDayBounds(current.selectedDate, ZoneId.of(current.zoneId))
            val rows = mutableListOf<TransactionDTO>()
            var cursor: String? = null
            do {
                val page =
                    repository.getTransactions(
                        PAGE_SIZE,
                        cursor,
                        current.filter.apiValue,
                        from,
                        to,
                    )
                rows += page.items
                cursor = page.nextCursor
            } while (cursor != null && rows.size < current.transactions.size)
            currentCoroutineContext().ensureActive()
            if (generation == dataGeneration) {
                _uiState.update {
                    it.copy(
                        transactions = rows.distinctBy { row -> row.key },
                        nextCursor = cursor,
                        hasError = false,
                        loadMoreFailed = false,
                    )
                }
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }

    private var seenLedgerRevision: Int? = null

    fun refreshIfLedgerChanged(revision: Int) {
        val previous = seenLedgerRevision
        seenLedgerRevision = revision
        if (previous != null && previous != revision) loadPage(append = false)
    }

    init {
        loadPage(append = false)
    }

    private fun savedDate(key: String): LocalDate? =
        savedStateHandle.get<String>(key)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun onDateSelected(date: LocalDate) {
        val current = _uiState.value
        if (
            date == current.selectedDate ||
                current.rangeStart?.let { date.isBefore(it) } == true ||
                current.rangeEnd?.let { date.isAfter(it) } == true
        )
            return
        savedStateHandle[DATE] = date.toString()
        _uiState.value =
            HistoryUiState(
                filter = current.filter,
                selectedDate = date,
                rangeStart = current.rangeStart,
                rangeEnd = current.rangeEnd,
            )
        loadPage(append = false)
    }

    fun onFilterChange(filter: HistoryFilter) =
        applyFilters(filter, _uiState.value.rangeStart, _uiState.value.rangeEnd)

    fun applyFilters(filter: HistoryFilter, start: LocalDate?, end: LocalDate?) {
        require((start == null) == (end == null) && (start == null || !end!!.isBefore(start)))
        val current = _uiState.value
        if (current.filter == filter && current.rangeStart == start && current.rangeEnd == end)
            return
        val date =
            when {
                start != null && current.selectedDate.isBefore(start) -> start
                end != null && current.selectedDate.isAfter(end) -> end
                else -> current.selectedDate
            }
        savedStateHandle[FILTER] = filter.name
        savedStateHandle[DATE] = date.toString()
        savedStateHandle[RANGE_START] = start?.toString()
        savedStateHandle[RANGE_END] = end?.toString()
        _uiState.value =
            HistoryUiState(filter = filter, selectedDate = date, rangeStart = start, rangeEnd = end)
        loadPage(append = false)
    }

    fun refresh() = loadPage(append = false, refreshing = true)

    fun loadMore() = loadPage(append = true)

    private fun loadPage(append: Boolean, refreshing: Boolean = false) {
        if (!append) _uiState.update { it.copy(zoneId = ZoneId.systemDefault().id) }
        val current = _uiState.value
        if (
            append &&
                (current.isLoading ||
                    current.isLoadingMore ||
                    current.hasError ||
                    current.nextCursor == null)
        )
            return
        if (!append) request?.cancel()
        dataGeneration++
        _uiState.update {
            it.copy(
                isLoading = !append,
                isRefreshing = refreshing,
                isLoadingMore = append,
                hasError = false,
                loadMoreFailed = false,
            )
        }
        request = viewModelScope.launch {
            try {
                val (from, to) = activityDayBounds(current.selectedDate, ZoneId.of(current.zoneId))
                val page =
                    repository.getTransactions(
                        limit = PAGE_SIZE,
                        cursor = if (append) current.nextCursor else null,
                        type = current.filter.apiValue,
                        from = from,
                        to = to,
                    )
                currentCoroutineContext().ensureActive()
                _uiState.update {
                    it.copy(
                        userId = page.userId,
                        transactions =
                            (if (append) it.transactions + page.items else page.items).distinctBy {
                                item ->
                                item.key
                            },
                        nextCursor = page.nextCursor,
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        hasError = !append,
                        loadMoreFailed = append,
                    )
                }
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val FILTER = "history_filter"
        const val DATE = "activity_date"
        const val RANGE_START = "activity_range_start"
        const val RANGE_END = "activity_range_end"
    }
}
