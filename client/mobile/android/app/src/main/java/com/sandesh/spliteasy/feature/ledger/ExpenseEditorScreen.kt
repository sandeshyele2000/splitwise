package com.sandesh.spliteasy.feature.ledger

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.ExpenseParticipant
import com.sandesh.spliteasy.data.remote.dto.ExpenseRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.util.Currency
import java.util.Locale

@Composable
internal fun ExpenseEditorScreen(
    state: ExpenseEditorState,
    editing: Boolean,
    viewerId: Long,
    onBack: () -> Unit,
    onGroup: (Long) -> Unit,
    onLoadMore: () -> Unit,
    onReload: () -> Unit,
    onSave: (ExpenseRequest?) -> Unit,
) {
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val leave = { if (state.pendingCreate) confirmLeave = true else onBack() }
    BackHandler(enabled = state.busy || state.pendingCreate) { if (!state.busy) leave() }
    SEScreen(
        title = stringResource(if (editing) R.string.edit_expense else R.string.add_expense),
        onBack = leave.takeUnless { state.busy },
        isRefreshing = state.busy,
        onRefresh = onReload.takeIf { state.group == null || state.conflict },
    ) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(SESpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
        ) {
            if (state.failed) {
                SEText(
                    stringResource(when {
                        state.pendingCreate -> R.string.expense_pending
                        state.conflict -> R.string.expense_conflict
                        else -> R.string.ledger_request_failed
                    }),
                    color = SETheme.colors.error,
                )
            }
            val group = state.group
            when {
                group == null && !editing -> {
                    SEText(stringResource(R.string.expense_select_group), style = SETheme.typography.titleLarge)
                    state.groups.forEach { item ->
                        SECard(Modifier.fillMaxWidth(), onClick = { onGroup(item.id) }, enabled = !state.busy) {
                            SEText(item.name, style = SETheme.typography.titleMedium)
                            SEText(item.currency)
                        }
                    }
                    if (state.moreGroups) LedgerButton(R.string.load_more_groups, onLoadMore, !state.busy)
                    if (state.groups.isEmpty() && !state.busy && !state.failed) {
                        SEText(stringResource(R.string.expense_no_group))
                    }
                }
                group != null && state.pendingCreate ->
                    LedgerButton(R.string.expense_retry_same, { onSave(null) }, !state.busy)
                group != null -> key(group.id, state.original?.version) {
                    ExpenseForm(group, state, viewerId, onSave)
                }
            }
        }
    }
    if (confirmLeave) {
        SEModal(
            title = stringResource(R.string.expense_leave_pending),
            onDismissRequest = { confirmLeave = false },
            actions = { LedgerButton(R.string.expense_leave_pending, onBack) },
        ) {
            SEText(stringResource(R.string.expense_leave_pending_message))
        }
    }
}

@Composable
private fun ExpenseForm(group: GroupDTO, state: ExpenseEditorState, viewerId: Long, onSave: (ExpenseRequest) -> Unit) {
    val original = state.original
    val members = state.members.sortedBy { it.id }
    val locale = LocalConfiguration.current.locales[0]
    var description by rememberSaveable { mutableStateOf(original?.description.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf(original?.amount?.let { amountInput(it, group.currency) }.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(original?.expenseDate ?: LocalDate.now().toString()) }
    var payerId by rememberSaveable {
        mutableStateOf(original?.paidBy ?: members.firstOrNull { it.id == viewerId }?.id ?: members.firstOrNull()?.id)
    }
    var category by rememberSaveable {
        mutableStateOf(LedgerCategory.entries.firstOrNull { it.value == original?.category } ?: LedgerCategory.Other)
    }
    var split by rememberSaveable {
        mutableStateOf(if (original != null && original.splitType != "equal") ExpenseSplit.Exact else ExpenseSplit.Equal)
    }
    var selectedIds by rememberSaveable { mutableStateOf(ArrayList(original?.shares?.map { it.userId } ?: members.map { it.id })) }
    var shareAmounts by rememberSaveable { mutableStateOf(ArrayList(members.map { member ->
        original?.shares?.firstOrNull { it.userId == member.id }?.amount?.let { amountInput(it, group.currency) }.orEmpty()
    })) }
    var percentages by rememberSaveable { mutableStateOf(ArrayList(members.map { "" })) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val enabled = !state.busy && !state.conflict
    val total = parseMinorUnits(amount, group.currency, locale)?.takeIf { it > 0 }
    val validDate = runCatching { LocalDate.parse(date).year in 1..9999 }.getOrDefault(false)
    val participants = members.mapIndexedNotNull { index, member ->
        if (member.id !in selectedIds) null else when (split) {
            ExpenseSplit.Equal -> ExpenseParticipant(member.id)
            ExpenseSplit.Exact -> ExpenseParticipant(member.id,
                amount = parseMinorUnits(shareAmounts.getOrElse(index) { "" }, group.currency, locale))
            ExpenseSplit.Percentage -> ExpenseParticipant(member.id,
                basisPoints = parseDecimalUnits(percentages.getOrElse(index) { "" }, 2, locale, 10_000))
        }
    }
    val validSplit = when (split) {
        ExpenseSplit.Equal -> true
        ExpenseSplit.Exact -> participants.all { it.amount != null } && participants.sumOf { it.amount ?: 0 } == total
        ExpenseSplit.Percentage -> participants.all { it.basisPoints != null } &&
            participants.sumOf { it.basisPoints ?: 0 } == 10_000L
    }
    val valid = description.trim().let { it.isNotEmpty() && it.codePointCount(0, it.length) <= 500 } &&
        total != null && validDate && payerId != null && participants.isNotEmpty() &&
        validSplit

    SEText(stringResource(R.string.ledger_group_currency, group.name, group.currency), style = SETheme.typography.titleMedium)
    LedgerField(R.string.expense_description, description, { description = it }, enabled)
    LedgerField(R.string.expense_amount, amount, { amount = it }, enabled, KeyboardType.Decimal)
    LedgerField(R.string.expense_date, date, { date = it }, enabled)
    SESelect(stringResource(R.string.ledger_category), LedgerCategory.entries.drop(1), category,
        { category = it }, { stringResource(it.label) }, enabled = enabled)
    members.firstOrNull { it.id == payerId }?.let { payer ->
        SESelect(
            label = stringResource(R.string.expense_payer), options = members, selected = payer,
            onSelected = { payerId = it.id }, optionLabel = { memberLabel(it.id, members) }, enabled = enabled,
        )
    }
    SESelect(
        label = stringResource(R.string.expense_split), options = ExpenseSplit.entries, selected = split,
        onSelected = { split = it },
        optionLabel = { stringResource(it.label) },
        enabled = enabled,
    )
    if (original?.splitType == "percentage") SEText(stringResource(R.string.expense_edit_percentage))
    SEText(stringResource(R.string.expense_participants), style = SETheme.typography.titleMedium)
    members.forEachIndexed { index, member ->
        val label = memberLabel(member.id, members)
        val checked = member.id in selectedIds
        SECheckbox(checked, { include ->
            selectedIds = ArrayList(if (include) selectedIds + member.id else selectedIds - member.id)
        }, label = label, enabled = enabled)
        if (checked && split == ExpenseSplit.Exact) {
            SETextField(
                value = shareAmounts.getOrElse(index) { "" },
                onValueChange = { value ->
                    shareAmounts = ArrayList(members.indices.map { if (it == index) value else shareAmounts.getOrElse(it) { "" } })
                },
                labelText = stringResource(R.string.expense_share_for, label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(), enabled = enabled,
            )
        }
        if (checked && split == ExpenseSplit.Percentage) {
            SETextField(
                value = percentages.getOrElse(index) { "" },
                onValueChange = { value ->
                    percentages = ArrayList(members.indices.map { if (it == index) value else percentages.getOrElse(it) { "" } })
                },
                labelText = stringResource(R.string.expense_percentage_for, label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(), enabled = enabled,
            )
        }
    }
    if (submitted && !valid) SEText(stringResource(R.string.expense_validation), color = SETheme.colors.error)
    LedgerButton(R.string.expense_review, { submitted = true; confirm = valid }, enabled)
    if (confirm && valid) {
        val payload = ExpenseRequest(description.trim(), total, checkNotNull(payerId), split.value, participants, date, category.value)
        SEModal(
            title = stringResource(R.string.expense_review),
            onDismissRequest = { confirm = false },
            actions = { LedgerButton(R.string.expense_save, { confirm = false; onSave(payload) }, enabled) },
        ) {
            SEText(payload.description, style = SETheme.typography.titleMedium)
            SEText(formatMoney(total, group.currency, locale))
            participants.zip(splitAmounts(total, participants)).forEach { (participant, share) ->
                SEText(stringResource(R.string.ledger_member_amount, memberLabel(participant.userId, members), formatMoney(share, group.currency, locale)))
            }
        }
    }
}

private enum class ExpenseSplit(val value: String, val label: Int) {
    Equal("equal", R.string.expense_equal),
    Exact("exact", R.string.expense_exact),
    Percentage("percentage", R.string.expense_percentage),
}

internal fun splitAmounts(total: Long, participants: List<ExpenseParticipant>): List<Long> {
    if (participants.all { it.amount != null }) return participants.map { checkNotNull(it.amount) }
    val products = participants.map { total * (it.basisPoints ?: 0L) }
    if (participants.any { it.basisPoints != null }) {
        val shares = products.map { it / 10_000 }.toMutableList()
        val remaining = (total - shares.sum()).toInt()
        products.indices.sortedWith(compareByDescending<Int> { products[it] % 10_000 }.thenBy { participants[it].userId })
            .take(remaining).forEach { shares[it]++ }
        return shares
    }
    val remainderIds = participants.map { it.userId }.sorted().take((total % participants.size).toInt()).toSet()
    return participants.map { total / participants.size + if (it.userId in remainderIds) 1 else 0 }
}

internal fun parseMinorUnits(input: String, currency: String, locale: Locale): Long? =
    parseDecimalUnits(input, Currency.getInstance(currency).defaultFractionDigits, locale, 1_000_000_000_000L)

private fun parseDecimalUnits(input: String, digits: Int, locale: Locale, max: Long): Long? {
    val decimal = DecimalFormatSymbols.getInstance(locale).decimalSeparator
    val normalized = input.trim().replace(decimal, '.')
    if (!normalized.matches(Regex("[0-9]+(\\.[0-9]+)?"))) return null
    return runCatching { normalized.toBigDecimal().movePointRight(digits).longValueExact() }
        .getOrNull()?.takeIf { it in 0..max }
}

private fun amountInput(amount: Long, currency: String): String =
    BigDecimal.valueOf(amount, Currency.getInstance(currency).defaultFractionDigits).toPlainString()

@Composable
internal fun LedgerField(label: Int, value: String, onChange: (String) -> Unit, enabled: Boolean, keyboard: KeyboardType = KeyboardType.Text) {
    SETextField(
        value, onChange, modifier = Modifier.fillMaxWidth(), enabled = enabled,
        labelText = stringResource(label), keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    )
}

@Composable
internal fun LedgerButton(label: Int, onClick: () -> Unit, enabled: Boolean = true) {
    SEButton(stringResource(label), onClick, enabled = enabled, elevated = false)
}

@Composable
internal fun memberLabel(id: Long, members: List<LedgerMember>): String =
    members.firstOrNull { it.id == id }?.name ?: stringResource(R.string.ledger_member_id, id)
