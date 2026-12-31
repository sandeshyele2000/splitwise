package com.sandesh.spliteasy.feature.ledger

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.PaymentDTO
import com.sandesh.spliteasy.feature.groups.GroupArtwork
import com.sandesh.spliteasy.feature.guidance.FirstUseGuide
import com.sandesh.spliteasy.feature.guidance.FirstUseTip
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.math.BigDecimal
import java.util.Currency

private enum class GroupSection(val label: Int) {
    Expenses(R.string.ledger_expenses),
    Balances(R.string.ledger_balances),
    Members(R.string.ledger_members),
    Insights(R.string.group_insights),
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
    onInvite: (() -> Unit)? = null,
    onAddFriends: (() -> Unit)? = null,
    showFirstUse: Boolean = false,
    onDismissFirstUse: () -> Unit = {},
) {
    var section by rememberSaveable(id) { mutableStateOf(GroupSection.Expenses) }
    var settingsOpen by rememberSaveable(id) { mutableStateOf(false) }
    val pending by
        remember(viewModel, viewer, id) { viewModel.pending(viewer, id) }
            .collectAsStateWithLifecycle(emptyList())
    val savedBalances by
        remember(viewModel, viewer, id) { viewModel.savedBalances(viewer, id) }
            .collectAsStateWithLifecycle(false)
    val sections = rememberSaveableStateHolder()
    val group = state.group
    val owner = group?.ownerId == viewer
    val addLabel = stringResource(R.string.add_expense)
    BackHandler(enabled = state.busy) {}
    sections.SaveableStateProvider(section) {
        val scrollState = rememberScrollState()
        SEScreen(
            scrollToTop =
                if (section == GroupSection.Expenses) rememberSEScrollToTopAction(scrollState)
                else null,
            title = stringResource(R.string.ledger_group),
            onBack = onBack.takeUnless { state.busy },
            actions = {
                if (owner) {
                    SEIconButton(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.ledger_settings),
                        onClick = { settingsOpen = true },
                        enabled = !state.busy,
                        elevated = false,
                        outlined = false,
                        size = SETheme.dimensions.iconButtonSmall,
                        iconSize = SETheme.dimensions.iconSmall,
                    )
                }
            },
            isRefreshing = state.refreshing,
            refreshEnabled = !state.busy,
            onRefresh = { viewModel.refresh(id) },
            floatingActionButton = {
                if (group != null && !state.busy && section == GroupSection.Expenses) {
                    SEFab(addLabel, listOf(SEFabAction(addLabel, onAddExpense)))
                }
            },
        ) {
            Column(Modifier.fillMaxSize()) {
                if (state.busy && !state.refreshing && !state.settledLoading) {
                    Box(
                        Modifier.fillMaxWidth()
                            .then(if (group == null) Modifier.weight(1f) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        SEProgressIndicator(Modifier.padding(SESpacing.sectionGap))
                    }
                }
                if (group != null) {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(
                                horizontal = SESpacing.screenPadding,
                                vertical = SESpacing.large,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
                    ) {
                        GroupArtwork(
                            group.name,
                            Modifier.size(SETheme.dimensions.groupCoverCompact),
                        )
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall),
                        ) {
                            SEText(group.name, style = SETheme.typography.titleLarge)
                            SEText(
                                pluralStringResource(
                                    R.plurals.group_member_count,
                                    state.members.size,
                                    state.members.size,
                                ),
                                style = SETheme.typography.bodySmall,
                                color = SETheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                    FirstUseTip(
                        FirstUseGuide.Ledger,
                        visible = showFirstUse && !state.busy && !settingsOpen,
                        onDismiss = onDismissFirstUse,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SETabs(
                            items =
                                GroupSection.entries.map {
                                    SETabItem(it, stringResource(it.label))
                                },
                            selected = section,
                            onSelect = { section = it },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Column(
                        Modifier.weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(SESpacing.screenPadding)
                            .padding(
                                bottom =
                                    if (section == GroupSection.Expenses)
                                        SETheme.dimensions.floatingActionsInset
                                    else SESpacing.none
                            ),
                        verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
                    ) {
                        if (state.failed) {
                            SEText(
                                stringResource(R.string.ledger_group_request_failed),
                                color = SETheme.colors.error,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (savedBalances) SEText(stringResource(R.string.offline_saved_balances))
                        when (section) {
                            GroupSection.Expenses -> {
                                pending.forEach { change ->
                                    val message =
                                        when {
                                            change.rejected -> R.string.offline_rejected
                                            change.expenseId != null || change.removalRequested ->
                                                R.string.offline_delete_pending
                                            else -> R.string.offline_create_pending
                                        }
                                    SEText(stringResource(message, change.description))
                                    if (
                                        change.expenseId == null &&
                                            !change.removalRequested &&
                                            !change.rejected
                                    ) {
                                        LedgerButton(
                                            R.string.ledger_delete_expense,
                                            {
                                                viewModel.removePending(viewer, change.key)
                                            },
                                            true,
                                        )
                                    }
                                    if (change.rejected) {
                                        LedgerButton(
                                            R.string.offline_dismiss,
                                            {
                                                viewModel.dismissRejected(viewer, change.key)
                                            },
                                            true,
                                        )
                                    }
                                }
                                val removed =
                                    pending
                                        .filterNot { it.rejected }
                                        .mapNotNull { it.expenseId }
                                        .toSet()
                                GroupExpenses(
                                    state.copy(
                                        expenses = state.expenses.filterNot { it.id in removed },
                                        settledExpenses =
                                            state.settledExpenses.filterNot { it.id in removed },
                                    ),
                                    group,
                                    viewer,
                                    onEditExpense,
                                    onDelete = { viewModel.deleteExpense(id, it) },
                                    loadPhoto = { viewModel.photo(id, it) },
                                    onMore = { viewModel.moreExpenses(id) },
                                    onLoadSettled = { viewModel.ensureSettledExpenses(id) },
                                    onRetrySettled = { viewModel.loadSettledExpenses(id) },
                                    onMoreSettled = {
                                        viewModel.loadSettledExpenses(id, more = true)
                                    },
                                )
                            }
                            GroupSection.Members -> {
                                GroupMembers(state, owner, viewModel, id)
                                if (owner) {
                                    onInvite?.let {
                                        SEButton(
                                            stringResource(R.string.invite_group),
                                            it,
                                            Modifier.fillMaxWidth(),
                                            enabled = !state.busy,
                                        )
                                    }
                                    onAddFriends?.let {
                                        SEButton(
                                            stringResource(R.string.friends_add),
                                            it,
                                            Modifier.fillMaxWidth(),
                                            enabled = !state.busy,
                                            style = SEButtonStyle.Secondary,
                                        )
                                    }
                                }
                            }
                            GroupSection.Balances -> GroupBalances(state, group, viewer, viewModel)
                            GroupSection.Insights ->
                                GroupInsightsSection(group, viewer, state, viewModel)
                        }
                    }
                } else if (state.failed) {
                    Column(
                        Modifier.fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(SESpacing.screenPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
                    ) {
                        SEIllustration(
                            painterResource(R.drawable.mascot_retry),
                            contentDescription = null,
                        )
                        SEText(
                            stringResource(R.string.ledger_group_request_failed),
                            color = SETheme.colors.error,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
    if (settingsOpen && group != null && owner) {
        SEBottomSheet(
            title = stringResource(R.string.ledger_settings),
            onDismissRequest = { settingsOpen = false },
        ) { _ ->
            Column(
                Modifier.weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SESpacing.sectionGap),
            ) {
                GroupSettings(
                    group,
                    state,
                    viewModel,
                    onMembers = {
                        settingsOpen = false
                        section = GroupSection.Members
                    },
                    onInvite =
                        onInvite?.let { invite ->
                            {
                                settingsOpen = false
                                invite()
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun GroupBalances(
    state: GroupLedgerState,
    group: GroupDTO,
    viewer: Long,
    viewModel: GroupLedgerViewModel,
) {
    val locale = LocalConfiguration.current.locales[0]
    val balance = state.balances ?: return
    var paymentIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    SEText(stringResource(R.string.ledger_balances), style = SETheme.typography.titleLarge)
    balance.balances.forEach { row ->
        val color =
            when {
                row.net < 0 -> SETheme.feedback.moneyOwed
                row.net > 0 -> SETheme.feedback.moneyReceivable
                else -> SETheme.colors.onSurfaceVariant
            }
        SECard(Modifier.fillMaxWidth()) {
            MemberIdentity(
                row.userId,
                state.members,
                supportingText =
                    stringResource(
                        when {
                            row.net < 0 -> R.string.group_to_pay
                            row.net > 0 -> R.string.group_to_receive
                            else -> R.string.group_settled
                        }
                    ),
                trailing = {
                    SEText(
                        formatMoney(kotlin.math.abs(row.net), group.currency, locale),
                        color = color,
                        style = SETheme.typography.labelLarge,
                    )
                },
            )
        }
    }
    SEText(
        stringResource(R.string.ledger_suggested_payments),
        style = SETheme.typography.titleLarge,
    )
    GroupSettlementStatus(state)
    balance.suggestedPayments.forEachIndexed { index, payment ->
        SECard(Modifier.fillMaxWidth()) {
            SettlementPayment(payment, group.currency, state.members)
            if (viewer == payment.fromUserId || viewer == group.ownerId) {
                SEButton(
                    stringResource(R.string.ledger_record_settlement),
                    { paymentIndex = index },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                    style = SEButtonStyle.Secondary,
                    elevated = false,
                )
            }
        }
    }
    SEText(stringResource(R.string.ledger_settlements), style = SETheme.typography.titleLarge)
    if (state.settlements.isEmpty() && !state.busy && !state.failed) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // The no-suggestions state already has an illustration immediately above.
            if (balance.suggestedPayments.isNotEmpty()) {
                SEIllustration(painterResource(R.drawable.mascot_empty_history), null)
            }
            SEText(
                stringResource(R.string.ledger_no_recorded_settlements),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
    state.settlements.forEach { row ->
        SECard(Modifier.fillMaxWidth()) {
            SettlementPayment(
                PaymentDTO(row.fromUserId, row.toUserId, row.amount),
                group.currency,
                state.members,
            )
        }
    }
    if (state.moreSettlements)
        LedgerButton(
            R.string.ledger_load_more,
            { viewModel.moreSettlements(group.id) },
            !state.busy,
        )

    paymentIndex
        ?.let { index -> balance.suggestedPayments.getOrNull(index) }
        ?.let { suggestion ->
            SettlementConfirm(
                suggestion,
                group.currency,
                state,
                onCancel = { paymentIndex = null },
                onConfirm = { payment ->
                    paymentIndex = null
                    viewModel.settle(group.id, payment)
                },
            )
        }
}

@Composable
internal fun GroupSettlementStatus(state: GroupLedgerState) {
    val balance = state.balances ?: return
    if (balance.suggestedPayments.isNotEmpty()) return
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SESpacing.small),
    ) {
        if (!state.busy && !state.failed) {
            SEIllustration(
                painterResource(
                    if (state.showSettledIllustration) R.drawable.mascot_settled_up
                    else R.drawable.mascot_empty_history
                ),
                contentDescription = null,
            )
        }
        SEText(
            stringResource(R.string.ledger_no_payments),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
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
    var input by
        rememberSaveable(suggestion) {
            mutableStateOf(
                BigDecimal.valueOf(maxAmount, Currency.getInstance(currency).defaultFractionDigits)
                    .toPlainString()
            )
        }
    val amount = parseMinorUnits(input, currency, locale)?.takeIf { it in 1..maxAmount }
    val payment = suggestion.copy(amount = amount ?: maxAmount)
    SEModal(
        title = stringResource(R.string.ledger_record_settlement),
        onDismissRequest = onCancel,
        actions = {
            key(amount) {
                SESlideButton(
                    label = stringResource(R.string.ledger_slide_record_settlement),
                    onConfirm = { onConfirm(payment) },
                    enabled = amount != null,
                )
            }
        },
    ) {
        SettlementPayment(payment, currency, state.members)
        LedgerField(R.string.expense_amount, input, { input = it }, true, KeyboardType.Decimal)
    }
}

@Composable
private fun GroupSettings(
    group: GroupDTO,
    state: GroupLedgerState,
    viewModel: GroupLedgerViewModel,
    onMembers: () -> Unit,
    onInvite: (() -> Unit)? = null,
) {
    var name by rememberSaveable(group.id, group.name) { mutableStateOf(group.name) }
    var deleting by rememberSaveable(group.id) { mutableStateOf(false) }
    val trimmed = name.trim()
    val canDelete = state.expenses.isEmpty() && state.settlements.isEmpty()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap)) {
        MemberIdentity(
            group.ownerId,
            state.members,
            supportingText = stringResource(R.string.group_role_owner),
        )
        SEText(
            stringResource(R.string.ledger_currency_fixed, group.currency),
            style = SETheme.typography.bodySmall,
        )
        LedgerField(R.string.ledger_group_name, name, { name = it }, !state.busy)
        SEButton(
            stringResource(R.string.ledger_save_group),
            onClick = { viewModel.rename(group.id, trimmed) },
            enabled =
                !state.busy &&
                    trimmed != group.name &&
                    trimmed.codePointCount(0, trimmed.length) in 1..100,
            modifier = Modifier.fillMaxWidth(),
        )
        SEButton(
            stringResource(R.string.ledger_manage_members),
            onMembers,
            enabled = !state.busy,
            style = SEButtonStyle.Text,
            color = SEButtonColor.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
        onInvite?.let { invite ->
            SEButton(
                stringResource(R.string.invite_group),
                invite,
                Modifier.fillMaxWidth(),
                enabled = !state.busy,
                style = SEButtonStyle.Text,
            )
        }
        if (state.failed) {
            SEText(
                stringResource(R.string.ledger_request_failed),
                color = SETheme.colors.error,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
        SEText(
            stringResource(R.string.ledger_delete_group),
            style = SETheme.typography.titleMedium,
            color = SETheme.colors.error,
        )
        SEText(
            stringResource(R.string.ledger_delete_group_help),
            style = SETheme.typography.bodySmall,
            color = SETheme.colors.onSurfaceVariant,
        )
        SEButton(
            stringResource(R.string.ledger_delete_group),
            onClick = { deleting = true },
            enabled = !state.busy && canDelete,
            style = SEButtonStyle.Text,
            color = SEButtonColor.Danger,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (deleting) {
        SEModal(
            title = stringResource(R.string.ledger_delete_group),
            onDismissRequest = { deleting = false },
            actions = {
                SEButton(
                    stringResource(R.string.ledger_cancel),
                    { deleting = false },
                    style = SEButtonStyle.Text,
                )
                SEButton(
                    stringResource(R.string.ledger_delete_group),
                    {
                        deleting = false
                        viewModel.deleteGroup(group.id)
                    },
                    enabled = !state.busy && canDelete,
                    style = SEButtonStyle.Danger,
                )
            },
        ) {
            SEText(stringResource(R.string.ledger_confirm_delete_group, group.name))
        }
    }
}

@Composable
internal fun LedgerDestructiveConfirm(
    label: Int,
    message: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    SEModal(
        title = stringResource(label),
        onDismissRequest = onCancel,
        actions = {
            SEButton(stringResource(label), onConfirm, style = SEButtonStyle.Danger)
        },
    ) {
        SEText(message)
    }
}

@Composable
private fun GroupInsightsSection(
    group: GroupDTO,
    viewer: Long,
    state: GroupLedgerState,
    model: GroupLedgerViewModel,
) {
    var budgets by rememberSaveable(group.id) { mutableStateOf(false) }
    LaunchedEffect(group.id, budgets, state.busy) {
        if (!state.busy && !state.failed) {
            if (budgets && state.budgets == null) model.loadBudgets(group.id, true)
            else if (!budgets && state.analytics == null) model.loadAnalytics(group.id)
        }
    }
    SETabs(
        listOf(
            SETabItem(false, stringResource(R.string.ledger_analytics)),
            SETabItem(true, stringResource(R.string.ledger_budgets)),
        ),
        budgets,
        { budgets = it },
        enabled = !state.busy,
        modifier = Modifier.fillMaxWidth(),
    )
    if (budgets) GroupBudgets(group, viewer, state, model)
    else GroupAnalytics(group, state) { model.loadAnalytics(group.id) }
}
