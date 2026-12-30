package com.sandesh.spliteasy.feature.ledger

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.SettlementCheckpointDTO
import com.spliteasy.designsystem.R as DesignSystemR
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun GroupExpenses(
    state: GroupLedgerState,
    group: GroupDTO,
    viewer: Long,
    onEdit: (Long) -> Unit,
    onDelete: (ExpenseDTO) -> Unit,
    onMore: () -> Unit,
    onLoadSettled: () -> Unit,
    onRetrySettled: () -> Unit,
    onMoreSettled: () -> Unit,
    loadPhoto: suspend (String) -> ByteArray,
) {
    var photo by remember { mutableStateOf<String?>(null) }
    photo?.let { id -> ExpensePhotoDialog({ loadPhoto(id) }, { photo = null }) }
    var selectedId by rememberSaveable(group.id) { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable(group.id) { mutableStateOf(false) }
    val checkpoint = state.checkpoint
    var expanded by rememberSaveable(group.id, checkpoint?.id) { mutableStateOf(false) }
    LaunchedEffect(expanded, checkpoint?.id, state.busy) {
        if (expanded && !state.busy && checkpoint != null) onLoadSettled()
    }
    if (state.expenses.isEmpty() && checkpoint == null && !state.busy && !state.failed) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small),
        ) {
            SEIllustration(painterResource(R.drawable.mascot_empty_history), null)
            SEText(
                stringResource(R.string.ledger_no_expenses),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
    state.expenses.forEach { expense ->
        ExpenseHistoryCard(expense, group, state) { selectedId = expense.id }
    }
    if (state.moreExpenses) LedgerButton(R.string.ledger_load_more, onMore, !state.busy)
    checkpoint?.let {
        CheckpointHeader(it, expanded) { expanded = !expanded }
        if (expanded) {
            state.settledExpenses.forEach { expense ->
                ExpenseHistoryCard(expense, group, state) { selectedId = expense.id }
            }
            if (state.settledLoading)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SEProgressIndicator()
                }
            if (state.settledFailed) {
                SEText(
                    stringResource(R.string.checkpoint_load_failed),
                    color = SETheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                LedgerButton(
                    R.string.invite_retry,
                    onRetrySettled,
                    !state.busy,
                    style = SEButtonStyle.Text,
                )
            } else if (state.moreSettledExpenses) {
                LedgerButton(R.string.ledger_load_more, onMoreSettled, !state.busy)
            }
        }
    }
    (state.expenses + state.settledExpenses)
        .firstOrNull { it.id == selectedId }
        ?.let { expense ->
            if (deleting) {
                LedgerDestructiveConfirm(
                    R.string.ledger_delete_expense,
                    expense.description,
                    onCancel = { deleting = false },
                    onConfirm = {
                        deleting = false
                        selectedId = null
                        onDelete(expense)
                    },
                )
            } else {
                ExpenseDetailsSheet(
                    expense,
                    group,
                    state.members,
                    viewer,
                    onDismiss = { selectedId = null },
                    onEdit = {
                        selectedId = null
                        onEdit(expense.id)
                    },
                    onDelete = { deleting = true },
                    onPhoto = { photo = it },
                )
            }
        }
}

@Composable
private fun ExpenseHistoryCard(
    expense: ExpenseDTO,
    group: GroupDTO,
    state: GroupLedgerState,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val date =
        remember(expense.expenseDate, locale) {
            runCatching {
                    LocalDate.parse(expense.expenseDate)
                        .format(
                            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
                        )
                }
                .getOrDefault(expense.expenseDate)
        }
    SECard(Modifier.fillMaxWidth(), onClick = onClick, enabled = !state.busy) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
            verticalAlignment = Alignment.Top,
        ) {
            SEText(expense.description, Modifier.weight(1f), style = SETheme.typography.titleMedium)
            SEText(
                formatMoney(expense.amount, group.currency, locale),
                Modifier.weight(1f),
                style = SETheme.typography.titleMedium,
                textAlign = TextAlign.End,
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                MemberIdentity(
                    expense.paidBy,
                    state.members,
                    supportingText = stringResource(R.string.group_paid_by_label),
                )
            }
            SEText(
                date,
                Modifier.weight(1f),
                textAlign = TextAlign.End,
                style = SETheme.typography.bodySmall,
                color = SETheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CheckpointHeader(
    checkpoint: SettlementCheckpointDTO,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val date =
        remember(checkpoint.settledAt, locale) {
            runCatching {
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                    .withLocale(locale)
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.parse(checkpoint.settledAt))
            }
                .getOrNull()
        }
    val count =
        pluralStringResource(
            R.plurals.checkpoint_expense_count,
            checkpoint.expenseCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            checkpoint.expenseCount,
        )
    val status =
        stringResource(
            if (expanded) R.string.checkpoint_expanded else R.string.checkpoint_collapsed
        )
    val motion = SETheme.motion
    val rotation by
        animateFloatAsState(
            if (expanded) 0f else 180f,
            tween(motion.selectionMillis, easing = motion.easing),
            label = "Expense checkpoint chevron",
        )
    SECard(
        Modifier.fillMaxWidth().semantics { stateDescription = status },
        onClick = onToggle,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
        ) {
            SEIcon(
                painterResource(R.drawable.ic_settlement_checkpoint),
                null,
                tint = SETheme.feedback.success,
            )
            Column(Modifier.weight(1f)) {
                SEText(
                    stringResource(R.string.checkpoint_title),
                    style = SETheme.typography.titleSmall,
                )
                SEText(
                    if (date == null) count
                    else stringResource(R.string.checkpoint_summary, count, date),
                    style = SETheme.typography.bodySmall,
                    color = SETheme.colors.onSurfaceVariant,
                )
            }
            SEIcon(
                painterResource(DesignSystemR.drawable.se_ic_calendar_chevron_up),
                contentDescription = null,
                modifier = Modifier.rotate(rotation),
                tint = SETheme.colors.onSurfaceVariant,
            )
        }
    }
}
