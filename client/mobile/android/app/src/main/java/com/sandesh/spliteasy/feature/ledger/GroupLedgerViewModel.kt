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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class GroupLedgerState(
    val group: GroupDTO? = null,
    val members: List<LedgerMember> = emptyList(),
    val expenses: List<ExpenseDTO> = emptyList(),
    val balances: BalancesDTO? = null,
    val settlements: List<SettlementDTO> = emptyList(),
    val moreExpenses: Boolean = false,
    val checkpoint: SettlementCheckpointDTO? = null,
    val settledExpenses: List<ExpenseDTO> = emptyList(),
    val moreSettledExpenses: Boolean = false,
    val settledLoading: Boolean = false,
    val settledFailed: Boolean = false,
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
                        (expenses.isNotEmpty() ||
                            settlements.isNotEmpty() ||
                            (checkpoint?.expenseCount ?: 0) > 0)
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

    private var dataGeneration = 0

    suspend fun poll(id: Long): Boolean {
        val current = _state.value
        if (current.busy || current.group?.id != id || current.deleted) return true
        return try {
            load(id, preservePages = true)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }

    private var requestedGroup: Long? = null
    private var pendingChange: Long? = null
    private var nextExpenseOffset: Int? = null
    private var nextSettledOffset: Int? = null
    private var requestedSettledCheckpoint: Long? = null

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

    private suspend fun fetchAnalytics(id: Long): LedgerAnalyticsDTO {
        val end = LocalDate.now().plusDays(1)
        return ledger.analytics(id, end.minusDays(30).toString(), end.toString())
    }

    private suspend fun readAnalytics(id: Long) {
        val analytics = fetchAnalytics(id)
        _state.update { it.copy(analytics = analytics) }
    }

    private suspend fun readBudgets(id: Long, reset: Boolean) {
        val previous = if (reset) emptyList() else _state.value.budgets.orEmpty()
        val page = ledger.budgets(id, previous.size)
        _state.update { it.copy(budgets = previous + page, moreBudgets = page.size == PageSize) }
    }

    fun moreExpenses(id: Long) {
        val offset = nextExpenseOffset ?: return
        request {
            val page = boundHistory(id, offset, false) ?: return@request
            nextExpenseOffset = page.nextOffset
            _state.update {
                it.copy(
                    expenses = (it.expenses + page.expenses).distinctBy { row -> row.id },
                    moreExpenses = page.nextOffset != null,
                )
            }
        }
    }

    fun ensureSettledExpenses(id: Long) {
        val checkpoint = _state.value.checkpoint ?: return
        if (requestedSettledCheckpoint != checkpoint.id) loadSettledExpenses(id)
    }

    fun loadSettledExpenses(id: Long, more: Boolean = false) {
        val checkpoint = _state.value.checkpoint ?: return
        if (_state.value.busy) return
        val offset = if (more) nextSettledOffset ?: return else 0
        requestedSettledCheckpoint = checkpoint.id
        request {
            _state.update { it.copy(settledLoading = true, settledFailed = false) }
            try {
                val page = boundHistory(id, offset, true) ?: return@request
                nextSettledOffset = page.nextOffset
                _state.update {
                    it.copy(
                        settledExpenses =
                            ((if (more) it.settledExpenses else emptyList()) + page.expenses)
                                .distinctBy { row -> row.id },
                        moreSettledExpenses = page.nextOffset != null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.update { it.copy(settledFailed = true) }
            } finally {
                if (currentCoroutineContext().isActive)
                    _state.update { it.copy(settledLoading = false) }
            }
        }
    }

    private suspend fun boundHistory(
        id: Long,
        offset: Int,
        settled: Boolean,
    ): ExpenseHistoryPageDTO? =
        try {
            ledger.expenseHistory(id, offset, settled, _state.value.checkpoint?.id ?: 0)
        } catch (error: HttpException) {
            if (error.code() != 409 && !(settled && error.code() == 404)) throw error
            requestedSettledCheckpoint = null
            nextSettledOffset = null
            _state.update {
                it.copy(
                    checkpoint = null,
                    settledExpenses = emptyList(),
                    moreSettledExpenses = false,
                )
            }
            load(id)
            null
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

    fun removePending(owner: Long, key: String) = viewModelScope.launch {
        ledger.removePending(owner, key)
    }

    fun dismissRejected(owner: Long, key: String) = viewModelScope.launch {
        ledger.dismissRejected(owner, key)
    }

    fun savedBalances(owner: Long, group: Long) = ledger.savedBalances(owner, group)

    suspend fun photo(group: Long, id: String) = ledger.photo(group, id)

    fun pending(owner: Long, group: Long) = ledger.pending(owner, group)

    fun deleteExpense(group: Long, expense: ExpenseDTO) =
        change(group) {
            ledger.submitDelete(group, expense)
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
        }

    private fun request(refreshing: Boolean = false, action: suspend () -> Unit) {
        if (_state.value.busy) return
        dataGeneration++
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

    private suspend fun load(id: Long, preservePages: Boolean = false) = coroutineScope {
        val generation = dataGeneration
        val previous = _state.value
        var optionalFailed = false
        suspend fun <T> readOptional(cached: T?, fetch: suspend () -> T): T? {
            if (cached == null) return null
            return try {
                fetch()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                optionalFailed = true
                cached
            }
        }
        val group = async { groups.getGroup(id) }
        val members = async { ledger.members(id) }
        val expenses = async {
            readHistory(id, if (preservePages) previous.expenses.size else 0)
        }
        val balances = async { ledger.balances(id) }
        val settlements = async {
            val rows = mutableListOf<SettlementDTO>()
            do {
                val page = ledger.settlements(id, rows.size)
                rows += page
                if (page.size < PageSize) break
            } while (preservePages && rows.size < previous.settlements.size)
            rows
        }
        val analytics = async { readOptional(previous.analytics) { fetchAnalytics(id) } }
        val budgets = async {
            readOptional(previous.budgets) {
                val rows = mutableListOf<BudgetDTO>()
                do {
                    val page = ledger.budgets(id, rows.size)
                    rows += page
                    if (page.size < PageSize) break
                } while (preservePages && rows.size < previous.budgets.orEmpty().size)
                rows
            }
        }
        val history = expenses.await()
        val sameCheckpoint = previous.checkpoint?.id == history.checkpoint?.id
        val settledHistory =
            if (
                preservePages &&
                    sameCheckpoint &&
                    requestedSettledCheckpoint != null &&
                    !previous.settledFailed
            ) {
                readHistory(
                    id,
                    previous.settledExpenses.size,
                    settled = true,
                    checkpointId = history.checkpoint?.id,
                )
            } else null
        val loadedSettlements = settlements.await()
        val loadedGroup = group.await()
        val loadedMembers = members.await()
        val loadedBalances = balances.await()
        val loadedAnalytics = analytics.await()
        val loadedBudgets = budgets.await()
        currentCoroutineContext().ensureActive()
        // A save, filter change, manual refresh or page request always wins over an older poll.
        if (generation != dataGeneration) return@coroutineScope true
        nextExpenseOffset = history.nextOffset
        if (!sameCheckpoint) {
            requestedSettledCheckpoint = null
            nextSettledOffset = null
        } else if (settledHistory != null) {
            nextSettledOffset = settledHistory.nextOffset
        }
        _state.update {
            it.copy(
                group = loadedGroup,
                failed = optionalFailed && (!preservePages || it.failed),
                members = loadedMembers,
                expenses = history.expenses,
                balances = loadedBalances,
                settlements = loadedSettlements,
                moreExpenses = history.nextOffset != null,
                checkpoint = history.checkpoint,
                settledExpenses =
                    settledHistory?.expenses
                        ?: if (sameCheckpoint) it.settledExpenses else emptyList(),
                moreSettledExpenses =
                    settledHistory?.let { page -> page.nextOffset != null }
                        ?: (sameCheckpoint && it.moreSettledExpenses),
                settledFailed = sameCheckpoint && it.settledFailed,
                moreSettlements =
                    loadedSettlements.isNotEmpty() && loadedSettlements.size % PageSize == 0,
                analytics = loadedAnalytics,
                budgets = loadedBudgets,
                moreBudgets =
                    loadedBudgets?.let { rows ->
                        rows.isNotEmpty() && rows.size % PageSize == 0
                    } ?: false,
            )
        }
        !optionalFailed
    }

    private suspend fun readHistory(
        id: Long,
        count: Int,
        settled: Boolean = false,
        checkpointId: Long? = null,
    ): ExpenseHistoryPageDTO {
        var page = ledger.expenseHistory(id, settled = settled, checkpointId = checkpointId)
        val rows = page.expenses.toMutableList()
        val checkpoint = page.checkpoint
        while (rows.size < count) {
            val offset = page.nextOffset ?: break
            page = ledger.expenseHistory(id, offset, settled, checkpoint?.id ?: 0)
            rows += page.expenses
        }
        return ExpenseHistoryPageDTO(rows.distinctBy { it.id }, checkpoint, page.nextOffset)
    }

    private companion object {
        const val PageSize = 20
    }
}
