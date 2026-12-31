package com.sandesh.spliteasy.feature.analytics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal fun validAnalyticsRange(from: LocalDate, through: LocalDate): Boolean =
    ChronoUnit.DAYS.between(from, through) in 0L..365L &&
        from.year in 1..9999 &&
        through.year in 1..9999 &&
        through < LocalDate.of(9999, 12, 31)

internal data class AnalyticsUiState(
    val from: LocalDate = LocalDate.now().minusDays(29),
    val through: LocalDate = LocalDate.now(),
    val analytics: PersonalAnalyticsDTO? = null,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val failed: Boolean = false,
)

@HiltViewModel
internal class AnalyticsViewModel
@Inject
constructor(
    private val repository: TransactionsRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow(restoredState())
    val uiState = _uiState.asStateFlow()
    private var request: Job? = null
    private var generation = 0
    private var seenRevision: Pair<Int, Int>? = null
    private var pendingRefresh = false

    init {
        load()
    }

    fun applyRange(from: LocalDate, through: LocalDate) {
        if (!validAnalyticsRange(from, through)) return
        val current = _uiState.value
        if (current.from == from && current.through == through) return
        savedState["analyticsFrom"] = from.toString()
        savedState["analyticsThrough"] = through.toString()
        _uiState.value = AnalyticsUiState(from, through)
        pendingRefresh = false
        load()
    }

    fun refresh() = load(refreshing = true)

    fun refreshIfLedgerChanged(ledger: Int, membership: Int) {
        val revision = ledger to membership
        val previous = seenRevision
        seenRevision = revision
        if (previous != null && previous != revision) {
            if (_uiState.value.loading) pendingRefresh = true else load()
        }
    }

    private fun load(refreshing: Boolean = false) {
        request?.cancel()
        val version = ++generation
        val range = _uiState.value
        _uiState.update { it.copy(loading = true, refreshing = refreshing) }
        request = viewModelScope.launch {
            val analytics =
                try {
                    repository.analytics(
                        range.from.toString(),
                        range.through.plusDays(1).toString(),
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            coroutineContext.ensureActive()
            if (version != generation) return@launch
            _uiState.update {
                it.copy(
                    analytics = analytics ?: it.analytics,
                    loading = false,
                    refreshing = false,
                    failed = analytics == null,
                )
            }
            if (pendingRefresh) {
                pendingRefresh = false
                load()
            }
        }
    }

    private fun restoredState(): AnalyticsUiState {
        val defaults = AnalyticsUiState()
        val from =
            savedState.get<String>("analyticsFrom")?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
        val through =
            savedState.get<String>("analyticsThrough")?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
        return if (from != null && through != null && validAnalyticsRange(from, through)) {
            AnalyticsUiState(from, through)
        } else defaults
    }
}
