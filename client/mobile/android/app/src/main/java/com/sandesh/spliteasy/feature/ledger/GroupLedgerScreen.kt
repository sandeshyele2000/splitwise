package com.sandesh.spliteasy.feature.ledger

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.PaymentDTO
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.math.BigDecimal
import java.util.Currency

private enum class GroupSection(val label: Int) {
    Expenses(R.string.ledger_expenses),
    Members(R.string.ledger_members),
    Balances(R.string.ledger_balances),
    Analytics(R.string.ledger_analytics),
    Budgets(R.string.ledger_budgets),
    Settings(R.string.ledger_settings),
}

@Composable
internal fun GroupLedgerScreen(
    id: Long,
    viewer: Long,
    state: GroupLedgerState,
    viewModel: GroupLedgerViewModel,
    onBack: () -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(GroupSection.Expenses) }
    val group = state.group
    val owner = group?.ownerId == viewer
    val addLabel = stringResource(R.string.add_expense)
    BackHandler(enabled = state.busy) {}
    SEScreen(
        title = group?.name ?: stringResource(R.string.ledger_group),
        onBack = onBack.takeUnless { state.busy },
        isRefreshing = state.busy,
        onRefresh = { viewModel.refresh(id) },
        floatingActionButton = {
            if (group != null && !state.busy) SEFab(addLabel, listOf(SEFabAction(addLabel, onAddExpense)))
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(SESpacing.screenPadding).padding(bottom = SESpacing.huge * 3),
            verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
        ) {
            if (state.failed) {
                SEText(stringResource(R.string.ledger_group_request_failed), color = SETheme.colors.error)
            }
            if (group != null) {
                SEText(stringResource(R.string.ledger_currency, group.currency))
                SESelect(
                    label = stringResource(R.string.ledger_section),
                    options = GroupSection.entries.filter { it != GroupSection.Settings || owner },
                    selected = section,
                    onSelected = { section = it },
                    optionLabel = { stringResource(it.label) },
                    enabled = !state.busy,
                )
                when (section) {
                    GroupSection.Expenses -> GroupExpenses(state, group, viewer, onEditExpense,
                        onDelete = { viewModel.deleteExpense(id, it) }, onMore = { viewModel.moreExpenses(id) })
                    GroupSection.Members -> GroupMembers(state, owner, viewModel, id)
                    GroupSection.Balances -> GroupBalances(state, group, viewer, viewModel)
                    GroupSection.Analytics -> GroupAnalytics(group, state) { viewModel.loadAnalytics(id) }
                    GroupSection.Budgets -> GroupBudgets(group, viewer, state, viewModel)
                    GroupSection.Settings -> if (owner) GroupSettings(group, state.busy, viewModel)
                }
            }
        }
    }
}

@Composable
private fun GroupExpenses(
    state: GroupLedgerState,
    group: GroupDTO,
    viewer: Long,
    onEdit: (Long) -> Unit,
    onDelete: (ExpenseDTO) -> Unit,
    onMore: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    if (state.expenses.isEmpty()) SEText(stringResource(R.string.ledger_no_expenses))
    state.expenses.forEach { expense ->
        SECard(Modifier.fillMaxWidth(), onClick = { selectedId = expense.id }, enabled = !state.busy) {
            SEText(expense.description, style = SETheme.typography.titleMedium)
            SEText(formatMoney(expense.amount, group.currency, locale))
            SEText(stringResource(R.string.ledger_paid_by, memberLabel(expense.paidBy, state.members)))
        }
    }
    if (state.moreExpenses) LedgerButton(R.string.ledger_load_more, onMore, !state.busy)

    state.expenses.firstOrNull { it.id == selectedId }?.let { expense ->
        if (deleting) {
            LedgerConfirm(
                R.string.ledger_delete_expense, expense.description,
                onCancel = { deleting = false },
                onConfirm = { deleting = false; selectedId = null; onDelete(expense) },
            )
        } else {
            SEBottomSheet(expense.description, onDismissRequest = { selectedId = null }) { _ ->
                SEText(formatMoney(expense.amount, group.currency, locale), style = SETheme.typography.titleLarge)
                SEText(stringResource(R.string.ledger_paid_by, memberLabel(expense.paidBy, state.members)))
                SEText(expense.expenseDate)
                expense.shares.forEach { share ->
                    SEText(stringResource(R.string.ledger_member_amount, memberLabel(share.userId, state.members),
                        formatMoney(share.amount, group.currency, locale)))
                }
                if (viewer == expense.createdBy || viewer == group.ownerId) {
                    LedgerButton(R.string.edit_expense, { selectedId = null; onEdit(expense.id) })
                    LedgerButton(R.string.ledger_delete_expense, { deleting = true })
                }
            }
        }
    }
}

@Composable
private fun GroupMembers(state: GroupLedgerState, owner: Boolean, viewModel: GroupLedgerViewModel, group: Long) {
    var lookup by rememberSaveable { mutableStateOf("") }
    var removing by rememberSaveable { mutableStateOf<Long?>(null) }
    var directory by rememberSaveable { mutableStateOf(false) }
    val enabled = !state.busy
    state.members.forEach { member ->
        SECard(Modifier.fillMaxWidth()) {
            SEText(memberLabel(member.id, state.members))
            if (owner && member.id != state.group?.ownerId) {
                LedgerButton(R.string.ledger_remove_member, { removing = member.id }, enabled)
            }
        }
    }
    if (owner) {
        LedgerButton(R.string.ledger_user_directory, {
            directory = true
            viewModel.loadUsers(reset = true)
        }, enabled)
        LedgerField(R.string.ledger_member_lookup, lookup, { lookup = it }, enabled, KeyboardType.Number)
        val id = lookup.toLongOrNull()?.takeIf { it > 0 }
        LedgerButton(R.string.ledger_find_member, { id?.let(viewModel::findMember) }, enabled && id != null)
        state.candidate?.takeIf { it.id == id }?.let { candidate ->
            SECard(Modifier.fillMaxWidth()) {
                SEText(candidate.name)
                if (state.members.none { it.id == candidate.id }) {
                    LedgerButton(R.string.ledger_add_member, { viewModel.addMember(group, candidate.id) }, enabled)
                } else SEText(stringResource(R.string.ledger_already_member))
            }
        }
    }
    if (directory) {
        SEBottomSheet(stringResource(R.string.ledger_user_directory), onDismissRequest = { directory = false }) { _ ->
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
                state.directory.filter { candidate -> state.members.none { it.id == candidate.id } }.forEach { candidate ->
                    SECard(Modifier.fillMaxWidth(), onClick = {
                        directory = false
                        viewModel.addMember(group, candidate.id)
                    }, enabled = enabled) {
                        SEText(candidate.name)
                        SEText(candidate.email)
                    }
                }
                if (state.moreUsers) LedgerButton(R.string.ledger_load_more, { viewModel.loadUsers() }, enabled)
                if (state.busy) SEProgressIndicator()
                if (state.failed) SEText(stringResource(R.string.ledger_request_failed))
            }
        }
    }
    removing?.let { id ->
        LedgerConfirm(
            R.string.ledger_remove_member, memberLabel(id, state.members),
            onCancel = { removing = null },
            onConfirm = { removing = null; viewModel.removeMember(group, id) },
        )
    }
}

@Composable
private fun GroupBalances(state: GroupLedgerState, group: GroupDTO, viewer: Long, viewModel: GroupLedgerViewModel) {
    val locale = LocalConfiguration.current.locales[0]
    val balance = state.balances ?: return
    var paymentIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var undoId by rememberSaveable { mutableStateOf<Long?>(null) }
    SEText(stringResource(R.string.ledger_balances), style = SETheme.typography.titleLarge)
    balance.balances.forEach { row ->
        SEText(stringResource(R.string.ledger_member_amount, memberLabel(row.userId, state.members),
            formatMoney(row.net, group.currency, locale)))
    }
    SEText(stringResource(R.string.ledger_suggested_payments), style = SETheme.typography.titleLarge)
    if (balance.suggestedPayments.isEmpty()) SEText(stringResource(R.string.ledger_no_payments))
    balance.suggestedPayments.forEachIndexed { index, payment ->
        SECard(Modifier.fillMaxWidth()) {
            SEText(paymentLabel(payment, group.currency, state))
            if (viewer == payment.fromUserId || viewer == group.ownerId) {
                LedgerButton(R.string.ledger_record_settlement, { paymentIndex = index }, !state.busy)
            }
        }
    }
    SEText(stringResource(R.string.ledger_settlements), style = SETheme.typography.titleLarge)
    state.settlements.forEachIndexed { index, row ->
        SECard(Modifier.fillMaxWidth()) {
            SEText(paymentLabel(PaymentDTO(row.fromUserId, row.toUserId, row.amount), group.currency, state))
            if (index == 0 && (viewer == row.createdBy || viewer == group.ownerId)) {
                LedgerButton(R.string.ledger_undo_settlement, { undoId = row.id }, !state.busy)
            }
        }
    }
    if (state.moreSettlements) LedgerButton(R.string.ledger_load_more, { viewModel.moreSettlements(group.id) }, !state.busy)

    paymentIndex?.let { index -> balance.suggestedPayments.getOrNull(index) }?.let { suggestion ->
        SettlementConfirm(
            suggestion, group.currency, state,
            onCancel = { paymentIndex = null },
            onConfirm = { payment -> paymentIndex = null; viewModel.settle(group.id, payment) },
        )
    }
    undoId?.let { id ->
        LedgerConfirm(
            R.string.ledger_undo_settlement, stringResource(R.string.ledger_confirm_undo),
            onCancel = { undoId = null },
            onConfirm = { undoId = null; viewModel.undo(group.id, id) },
        )
    }
}

@Composable
private fun SettlementConfirm(
    suggestion: PaymentDTO,
    currency: String,
    state: GroupLedgerState,
    onCancel: () -> Unit,
    onConfirm: (PaymentDTO) -> Unit,
) {
    val maxAmount = suggestion.amount.coerceAtMost(1_000_000_000_000L)
    val locale = LocalConfiguration.current.locales[0]
    var input by rememberSaveable(suggestion) {
        mutableStateOf(BigDecimal.valueOf(maxAmount, Currency.getInstance(currency).defaultFractionDigits).toPlainString())
    }
    val amount = parseMinorUnits(input, currency, locale)?.takeIf { it in 1..maxAmount }
    val payment = suggestion.copy(amount = amount ?: maxAmount)
    SEModal(
        title = stringResource(R.string.ledger_record_settlement),
        onDismissRequest = onCancel,
        actions = { LedgerButton(R.string.ledger_confirm, { onConfirm(payment) }, amount != null) },
    ) {
        SEText(stringResource(R.string.ledger_confirm_external_payment, paymentLabel(payment, currency, state)))
        LedgerField(R.string.expense_amount, input, { input = it }, true, KeyboardType.Decimal)
    }
}

@Composable
private fun paymentLabel(payment: PaymentDTO, currency: String, state: GroupLedgerState): String = stringResource(
    R.string.ledger_payment, memberLabel(payment.fromUserId, state.members), memberLabel(payment.toUserId, state.members),
    formatMoney(payment.amount, currency, LocalConfiguration.current.locales[0]),
)

@Composable
private fun GroupSettings(group: GroupDTO, busy: Boolean, viewModel: GroupLedgerViewModel) {
    var name by rememberSaveable(group.name) { mutableStateOf(group.name) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val trimmed = name.trim()
    LedgerField(R.string.ledger_group_name, name, { name = it }, !busy)
    LedgerButton(R.string.ledger_save_group, { viewModel.rename(group.id, trimmed) },
        !busy && trimmed != group.name && trimmed.codePointCount(0, trimmed.length) in 1..100)
    LedgerButton(R.string.ledger_delete_group, { deleting = true }, !busy)
    if (deleting) {
        LedgerConfirm(
            R.string.ledger_delete_group, stringResource(R.string.ledger_confirm_delete_group, group.name),
            onCancel = { deleting = false },
            onConfirm = { deleting = false; viewModel.deleteGroup(group.id) },
        )
    }
}

@Composable
private fun LedgerConfirm(label: Int, message: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    SEModal(
        title = stringResource(label),
        onDismissRequest = onCancel,
        actions = { LedgerButton(R.string.ledger_confirm, onConfirm) },
    ) { SEText(message) }
}
