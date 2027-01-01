package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.SettlementCheckpointDTO
import io.github.sandeshyele2000.popkit.components.PopKitAccordion
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCard
import io.github.sandeshyele2000.popkit.components.PopKitIcon
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitProgressIndicator
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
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
    photo?.let { id -> ExpensePhotoDialog(id, { loadPhoto(id) }, { photo = null }) }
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
            verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
        ) {
            PopKitIllustration(painterResource(R.drawable.mascot_empty_history), null)
            PopKitText(
                stringResource(R.string.ledger_no_expenses),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
    state.expenses.forEach { expense ->
        ExpenseHistoryCard(expense, group, state, viewer) { selectedId = expense.id }
    }
    if (state.moreExpenses) LedgerButton(R.string.ledger_load_more, onMore, !state.busy)
    checkpoint?.let {
        CheckpointSection(it, expanded, { expanded = !expanded }) {
            state.settledExpenses.forEach { expense ->
                ExpenseHistoryCard(expense, group, state, viewer) { selectedId = expense.id }
            }
            if (state.settledLoading)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PopKitProgressIndicator()
                }
            if (state.settledFailed) {
                if (state.settledExpenses.isEmpty())
                    PopKitIllustration(
                        painterResource(R.drawable.mascot_retry),
                        null,
                        Modifier.fillMaxWidth(),
                        size = PopKitTheme.dimensions.illustrationCompact,
                    )
                PopKitText(
                    stringResource(R.string.checkpoint_load_failed),
                    color = PopKitTheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                LedgerButton(
                    R.string.invite_retry,
                    onRetrySettled,
                    !state.busy,
                    style = PopKitButtonStyle.Text,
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
                    loadPhoto = loadPhoto,
                )
            }
        }
}

@Composable
private fun ExpenseHistoryCard(
    expense: ExpenseDTO,
    group: GroupDTO,
    state: GroupLedgerState,
    viewer: Long,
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
    PopKitCard(Modifier.fillMaxWidth(), onClick = onClick, enabled = !state.busy) {
        PopKitText(expense.description, style = PopKitTheme.typography.titleMedium)
        PopKitText(
            stringResource(
                R.string.home_expense_total,
                formatMoney(expense.amount, group.currency, locale),
            ),
            style = PopKitTheme.typography.labelLarge,
        )
        expense.shares
            .firstOrNull { it.userId == viewer }
            ?.let { share ->
                PopKitText(
                    stringResource(
                        R.string.history_your_share,
                        formatMoney(share.amount, group.currency, locale),
                    ),
                    style = PopKitTheme.typography.bodyMedium,
                )
            }
        PopKitText(
            stringResource(
                R.string.expense_list_metadata,
                stringResource(
                    R.string.history_paid_by,
                    memberLabel(expense.paidBy, state.members),
                ),
                date,
            ),
            style = PopKitTheme.typography.bodySmall,
            color = PopKitTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun CheckpointSection(
    checkpoint: SettlementCheckpointDTO,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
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
    PopKitAccordion(
        title = stringResource(R.string.checkpoint_title),
        expanded = expanded,
        onExpandedChange = { onToggle() },
        modifier = Modifier.fillMaxWidth().testTag("settled-expenses-group"),
        supportingText =
            if (date == null) count else stringResource(R.string.checkpoint_summary, count, date),
        leadingIcon = {
            PopKitIcon(
                painterResource(R.drawable.ic_settlement_checkpoint),
                null,
                tint = PopKitTheme.feedback.success,
            )
        },
        content = content,
    )
}
