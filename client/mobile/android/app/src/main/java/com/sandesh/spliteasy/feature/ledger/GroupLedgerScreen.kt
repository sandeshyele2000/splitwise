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
import com.sandesh.spliteasy.ui.theme.SplitEasyFinanceColors
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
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
        PopKitScreen(
            scrollToTop =
                if (section == GroupSection.Expenses) rememberPopKitScrollToTopAction(scrollState)
                else null,
            title = stringResource(R.string.ledger_group),
            onBack = onBack.takeUnless { state.busy },
            actions = {
                if (owner) {
                    PopKitIconButton(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.ledger_settings),
                        onClick = { settingsOpen = true },
                        enabled = !state.busy,
                        elevated = false,
                        outlined = false,
                        size = PopKitTheme.dimensions.iconButtonSmall,
                        iconSize = PopKitTheme.dimensions.iconSmall,
                    )
                }
            },
            isRefreshing = state.refreshing,
            refreshEnabled = !state.busy,
            onRefresh = { viewModel.refresh(id) },
            floatingActionButton = {
                if (group != null && !state.busy && section == GroupSection.Expenses) {
                    PopKitFab(addLabel, listOf(PopKitFabAction(addLabel, onAddExpense)))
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
                        PopKitProgressIndicator(Modifier.padding(PopKitSpacing.sectionGap))
                    }
                }
                if (group != null) {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(
                                horizontal = PopKitSpacing.screenPadding,
                                vertical = PopKitSpacing.large,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PopKitSpacing.medium),
                    ) {
                        GroupArtwork(
                            group.name,
                            Modifier.size(PopKitTheme.dimensions.groupCoverCompact),
                        )
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.extraSmall),
                        ) {
                            PopKitText(group.name, style = PopKitTheme.typography.titleLarge)
                            PopKitText(
                                pluralStringResource(
                                    R.plurals.group_member_count,
                                    state.members.size,
                                    state.members.size,
                                ),
                                style = PopKitTheme.typography.bodySmall,
                                color = PopKitTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                    FirstUseTip(
                        FirstUseGuide.Ledger,
                        visible = showFirstUse && !state.busy && !settingsOpen,
                        onDismiss = onDismissFirstUse,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PopKitTabs(
                            items =
                                GroupSection.entries.map {
                                    PopKitTabItem(it, stringResource(it.label))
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
                            .padding(PopKitSpacing.screenPadding)
                            .padding(
                                bottom =
                                    if (section == GroupSection.Expenses)
                                        PopKitTheme.dimensions.floatingActionsInset
                                    else PopKitSpacing.none
                            ),
                        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
                    ) {
                        if (state.failed) {
                            PopKitText(
                                stringResource(R.string.ledger_group_request_failed),
                                color = PopKitTheme.colors.error,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (savedBalances)
                            PopKitText(stringResource(R.string.offline_saved_balances))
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
                                    PopKitText(stringResource(message, change.description))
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
                                        PopKitButton(
                                            stringResource(R.string.invite_group),
                                            it,
                                            Modifier.fillMaxWidth(),
                                            enabled = !state.busy,
                                        )
                                    }
                                    onAddFriends?.let {
                                        PopKitButton(
                                            stringResource(R.string.friends_add),
                                            it,
                                            Modifier.fillMaxWidth(),
                                            enabled = !state.busy,
                                            style = PopKitButtonStyle.Secondary,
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
                            .padding(PopKitSpacing.screenPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
                    ) {
                        PopKitIllustration(
                            painterResource(R.drawable.mascot_retry),
                            contentDescription = null,
                        )
                        PopKitText(
                            stringResource(R.string.ledger_group_request_failed),
                            color = PopKitTheme.colors.error,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
    if (settingsOpen && group != null && owner) {
        PopKitBottomSheet(
            title = stringResource(R.string.ledger_settings),
            onDismissRequest = { settingsOpen = false },
        ) { _ ->
            Column(
                Modifier.weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PopKitSpacing.sectionGap),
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
    PopKitText(stringResource(R.string.ledger_balances), style = PopKitTheme.typography.titleLarge)
    balance.balances.forEach { row ->
        val color =
            when {
                row.net < 0 -> SplitEasyFinanceColors.moneyOwed
                row.net > 0 -> SplitEasyFinanceColors.moneyReceivable
                else -> PopKitTheme.colors.onSurfaceVariant
            }
        PopKitCard(Modifier.fillMaxWidth()) {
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
                    PopKitText(
                        formatMoney(kotlin.math.abs(row.net), group.currency, locale),
                        color = color,
                        style = PopKitTheme.typography.labelLarge,
                    )
                },
            )
        }
    }
    PopKitText(
        stringResource(R.string.ledger_suggested_payments),
        style = PopKitTheme.typography.titleLarge,
    )
    GroupSettlementStatus(state)
    balance.suggestedPayments.forEachIndexed { index, payment ->
        PopKitCard(Modifier.fillMaxWidth()) {
            SettlementPayment(payment, group.currency, state.members)
            if (viewer == payment.fromUserId || viewer == group.ownerId) {
                PopKitButton(
                    stringResource(R.string.ledger_record_settlement),
                    { paymentIndex = index },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                    style = PopKitButtonStyle.Secondary,
                    elevated = false,
                )
            }
        }
    }
    PopKitText(
        stringResource(R.string.ledger_settlements),
        style = PopKitTheme.typography.titleLarge,
    )
    if (state.settlements.isEmpty() && !state.busy && !state.failed) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // The no-suggestions state already has an illustration immediately above.
            if (balance.suggestedPayments.isNotEmpty()) {
                PopKitIllustration(painterResource(R.drawable.mascot_empty_history), null)
            }
            PopKitText(
                stringResource(R.string.ledger_no_recorded_settlements),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
    state.settlements.forEach { row ->
        PopKitCard(Modifier.fillMaxWidth()) {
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
        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small),
    ) {
        if (!state.busy && !state.failed) {
            PopKitIllustration(
                painterResource(
                    if (state.showSettledIllustration) R.drawable.mascot_settled_up
                    else R.drawable.mascot_empty_history
                ),
                contentDescription = null,
            )
        }
        PopKitText(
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
    PopKitModal(
        title = stringResource(R.string.ledger_record_settlement),
        onDismissRequest = onCancel,
        actions = {
            key(amount) {
                PopKitSlideButton(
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
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
    ) {
        MemberIdentity(
            group.ownerId,
            state.members,
            supportingText = stringResource(R.string.group_role_owner),
        )
        PopKitText(
            stringResource(R.string.ledger_currency_fixed, group.currency),
            style = PopKitTheme.typography.bodySmall,
        )
        LedgerField(R.string.ledger_group_name, name, { name = it }, !state.busy)
        PopKitButton(
            stringResource(R.string.ledger_save_group),
            onClick = { viewModel.rename(group.id, trimmed) },
            enabled =
                !state.busy &&
                    trimmed != group.name &&
                    trimmed.codePointCount(0, trimmed.length) in 1..100,
            modifier = Modifier.fillMaxWidth(),
        )
        PopKitButton(
            stringResource(R.string.ledger_manage_members),
            onMembers,
            enabled = !state.busy,
            style = PopKitButtonStyle.Text,
            color = PopKitButtonColor.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
        onInvite?.let { invite ->
            PopKitButton(
                stringResource(R.string.invite_group),
                invite,
                Modifier.fillMaxWidth(),
                enabled = !state.busy,
                style = PopKitButtonStyle.Text,
            )
        }
        if (state.failed) {
            PopKitText(
                stringResource(R.string.ledger_request_failed),
                color = PopKitTheme.colors.error,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small),
    ) {
        PopKitText(
            stringResource(R.string.ledger_delete_group),
            style = PopKitTheme.typography.titleMedium,
            color = PopKitTheme.colors.error,
        )
        PopKitText(
            stringResource(R.string.ledger_delete_group_help),
            style = PopKitTheme.typography.bodySmall,
            color = PopKitTheme.colors.onSurfaceVariant,
        )
        PopKitButton(
            stringResource(R.string.ledger_delete_group),
            onClick = { deleting = true },
            enabled = !state.busy && canDelete,
            style = PopKitButtonStyle.Text,
            color = PopKitButtonColor.Danger,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (deleting) {
        PopKitModal(
            title = stringResource(R.string.ledger_delete_group),
            onDismissRequest = { deleting = false },
            actions = {
                PopKitButton(
                    stringResource(R.string.ledger_cancel),
                    { deleting = false },
                    style = PopKitButtonStyle.Text,
                )
                PopKitButton(
                    stringResource(R.string.ledger_delete_group),
                    {
                        deleting = false
                        viewModel.deleteGroup(group.id)
                    },
                    enabled = !state.busy && canDelete,
                    style = PopKitButtonStyle.Danger,
                )
            },
        ) {
            PopKitText(stringResource(R.string.ledger_confirm_delete_group, group.name))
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
    PopKitModal(
        title = stringResource(label),
        onDismissRequest = onCancel,
        actions = {
            PopKitButton(stringResource(label), onConfirm, style = PopKitButtonStyle.Danger)
        },
    ) {
        PopKitText(message)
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
    PopKitTabs(
        listOf(
            PopKitTabItem(false, stringResource(R.string.ledger_analytics)),
            PopKitTabItem(true, stringResource(R.string.ledger_budgets)),
        ),
        budgets,
        { budgets = it },
        enabled = !state.busy,
        modifier = Modifier.fillMaxWidth(),
    )
    if (budgets) GroupBudgets(group, viewer, state, model)
    else GroupAnalytics(group, state) { model.loadAnalytics(group.id) }
}
