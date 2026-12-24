package com.sandesh.spliteasy.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
)

@HiltViewModel
class HomeViewModel @Inject constructor(private val repository: TransactionsRepository) : ViewModel() {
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
        _uiState.update { it.copy(isLoading = true, hasError = false) }
        viewModelScope.launch {
            try {
                val recent = repository.getTransactions(limit = HomeActivityLimit, cursor = null, type = null).items
                val expenses = recent.count { it.type == TransactionType.Expense }
                _uiState.value = HomeUiState(activity = HomeActivity(expenses, recent.size - expenses))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }
}
