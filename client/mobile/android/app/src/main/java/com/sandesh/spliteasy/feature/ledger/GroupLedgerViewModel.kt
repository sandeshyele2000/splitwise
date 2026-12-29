package com.sandesh.spliteasy.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.*
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.data.repository.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GroupLedgerState(
    val group: GroupDTO? = null,
    val members: List<LedgerMember> = emptyList(),
    val expenses: List<ExpenseDTO> = emptyList(),
    val balances: BalancesDTO? = null,
    val settlements: List<SettlementDTO> = emptyList(),
    val moreExpenses: Boolean = false,
    val moreSettlements: Boolean = false,
    val busy: Boolean = false,
    val refreshing: Boolean = false,
    val metadataRevision: Int = 0,
    val failed: Boolean = false,
    val revision: Int = 0,
    val analytics: LedgerAnalyticsDTO? = null,
    val budgets: List<BudgetDTO>? = null,
    val moreBudgets: Boolean = false,
    val deleted: Boolean = false,
) {
    val showSettledIllustration: Boolean
        get() =
            !busy &&
                !failed &&
                balances?.let { balance ->
                    balance.balances.isNotEmpty() &&
                        balance.balances.all { it.net == 0L } &&
                        balance.suggestedPayments.isEmpty() &&
                        (expenses.isNotEmpty() || settlements.isNotEmpty())
                } == true
}

@HiltViewModel
class GroupLedgerViewModel
@Inject
constructor(
    private val groups: GroupsRepository,
    private val ledger: LedgerRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(GroupLedgerState())
    val state = _state.asStateFlow()

    private var requestedGroup: Long? = null
    private var pendingChange: Long? = null

    private var reportedLedgerRevision = 0
    private var reportedMetadataRevision = 0

    fun consumeLedgerChange(): Boolean {
        val revision = _state.value.revision
        if (revision == reportedLedgerRevision) return false
        reportedLedgerRevision = revision
        return true
    }

    fun consumeMetadataChange(): Boolean {
        val revision = _state.value.metadataRevision
        if (revision == reportedMetadataRevision) return false
        reportedMetadataRevision = revision
        return true
    }

    fun ensureLoaded(id: Long) {
        if (requestedGroup != id) reload(id)
    }

    fun refresh(id: Long) = reload(id, refreshing = true)

    fun refreshAfterChange(id: Long) {
        if (_state.value.busy) {
            pendingChange = id
            return
        }
        reload(id)
    }

    private fun reload(id: Long, refreshing: Boolean = false) {
        if (_state.value.busy) return
        requestedGroup = id
        request(refreshing) {
            load(id)
            if (_state.value.analytics != null) readAnalytics(id)
            if (_state.value.budgets != null) readBudgets(id, reset = true)
        }
    }

    fun loadAnalytics(id: Long) = request { readAnalytics(id) }

    fun loadBudgets(id: Long, reset: Boolean) = request { readBudgets(id, reset) }

    fun saveBudget(id: Long, budget: BudgetDTO?, payload: BudgetRequest) = request {
        ledger.saveBudget(id, budget, payload)
        readBudgets(id, reset = true)
    }

    fun deleteBudget(id: Long, budget: BudgetDTO) = request {
        ledger.deleteBudget(id, budget)
        readBudgets(id, reset = true)
    }

    private suspend fun readAnalytics(id: Long) {
        val end = LocalDate.now().plusDays(1)
        val analytics = ledger.analytics(id, end.minusDays(30).toString(), end.toString())
        _state.update { it.copy(analytics = analytics) }
    }

    private suspend fun readBudgets(id: Long, reset: Boolean) {
        val previous = if (reset) emptyList() else _state.value.budgets.orEmpty()
        val page = ledger.budgets(id, previous.size)
        _state.update { it.copy(budgets = previous + page, moreBudgets = page.size == PageSize) }
    }

    fun moreExpenses(id: Long) = request {
        val page = ledger.expenses(id, _state.value.expenses.size)
        _state.update {
            it.copy(expenses = it.expenses + page, moreExpenses = page.size == PageSize)
        }
    }

    fun moreSettlements(id: Long) = request {
        val page = ledger.settlements(id, _state.value.settlements.size)
        _state.update {
            it.copy(settlements = it.settlements + page, moreSettlements = page.size == PageSize)
        }
    }

    fun removeMember(group: Long, user: Long) =
        change(group, metadataChanged = true) { ledger.removeMember(group, user) }

    fun rename(group: Long, name: String) =
        change(group, metadataChanged = true) { ledger.rename(group, name) }

    fun settle(group: Long, payment: PaymentDTO) = change(group) { ledger.settle(group, payment) }

    fun undo(group: Long, id: Long) = change(group) { ledger.undoSettlement(group, id) }

    fun deleteExpense(group: Long, expense: ExpenseDTO) =
        change(group) {
            ledger.deleteExpense(group, expense.id, expense.version)
        }

    fun deleteGroup(group: Long) = request {
        ledger.deleteGroup(group)
        _state.update {
            it.copy(
                deleted = true,
                revision = it.revision + 1,
                metadataRevision = it.metadataRevision + 1,
            )
        }
    }

    private fun change(group: Long, metadataChanged: Boolean = false, action: suspend () -> Unit) =
        request {
            action()
            _state.update {
                it.copy(
                    revision = it.revision + 1,
                    metadataRevision = it.metadataRevision + if (metadataChanged) 1 else 0,
                )
            }
            load(group)
            if (_state.value.analytics != null) readAnalytics(group)
            if (_state.value.budgets != null) readBudgets(group, reset = true)
        }

    private fun request(refreshing: Boolean = false, action: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, refreshing = refreshing, failed = false) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.update { it.copy(failed = true) }
            } finally {
                if (isActive) {
                    _state.update { it.copy(busy = false, refreshing = false) }
                    pendingChange?.let { id ->
                        pendingChange = null
                        refreshAfterChange(id)
                    }
                }
            }
        }
    }

    private suspend fun load(id: Long) = coroutineScope {
        val group = async { groups.getGroup(id) }
        val members = async { ledger.members(id) }
        val expenses = async { ledger.expenses(id, 0) }
        val balances = async { ledger.balances(id) }
        val settlements = async { ledger.settlements(id, 0) }
        val loadedExpenses = expenses.await()
        val loadedSettlements = settlements.await()
        val loadedGroup = group.await()
        val loadedMembers = members.await()
        val loadedBalances = balances.await()
        _state.update {
            it.copy(
                group = loadedGroup,
                members = loadedMembers,
                expenses = loadedExpenses,
                balances = loadedBalances,
                settlements = loadedSettlements,
                moreExpenses = loadedExpenses.size == PageSize,
                moreSettlements = loadedSettlements.size == PageSize,
            )
        }
    }

    private companion object {
        const val PageSize = 20
    }
}
