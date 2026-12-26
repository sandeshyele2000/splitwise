package com.sandesh.spliteasy.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.ProgressionDTO
import com.sandesh.spliteasy.data.repository.LedgerRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal const val HomeActivityLimit = 20

data class HomeActivity(val expenses: Int, val settlements: Int)

data class HomeUiState(
    val activity: HomeActivity? = null,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val recentTransactions: List<TransactionDTO> = emptyList(),
    val progression: ProgressionDTO? = null,
    val progressionFailed: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TransactionsRepository,
    private val ledger: LedgerRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    private var seenLedgerRevision: Int? = null

    fun refreshIfLedgerChanged(revision: Int) {
        val previous = seenLedgerRevision
        seenLedgerRevision = revision
        if (previous != null && previous != revision) refresh()
    }

    init {
        refresh()
    }

    fun refresh() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, hasError = false, progressionFailed = false) }
        viewModelScope.launch {
            supervisorScope {
                val recentRequest = async { read { repository.getTransactions(HomeActivityLimit, null, null).items } }
                val progressionRequest = async { read { ledger.progression() } }
                val recent = recentRequest.await()
                val progression = progressionRequest.await()
                _uiState.update { previous ->
                    previous.copy(
                        isLoading = false, hasError = recent == null,
                        activity = recent?.let { HomeActivity(it.count { row -> row.type == TransactionType.Expense }, it.count { row -> row.type == TransactionType.Settlement }) } ?: previous.activity,
                        recentTransactions = recent?.take(3) ?: previous.recentTransactions,
                        progression = progression ?: previous.progression,
                        progressionFailed = progression == null,
                    )
                }
            }
        }
    }

    private suspend fun <T> read(block: suspend () -> T): T? = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}
