package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SETheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ExpenseDetailsSheet(
    expense: ExpenseDTO,
    group: GroupDTO,
    members: List<LedgerMember>,
    viewer: Long,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPhoto: (String) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val date = runCatching {
        LocalDate.parse(expense.expenseDate)
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }
        .getOrDefault(expense.expenseDate)
    SEBottomSheet(stringResource(R.string.expense_details), onDismiss) { _ ->
        LazyColumn(
            Modifier.weight(1f, fill = false).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large),
        ) {
            item(key = "summary") {
                Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small)) {
                    SEText(expense.description, style = SETheme.typography.titleLarge)
                    SEText(
                        formatMoney(expense.amount, group.currency, locale),
                        style = SETheme.typography.headlineMedium,
                    )
                    SEText(
                        categoryLabel(expense.category),
                        style = SETheme.typography.labelMedium,
                        color = SETheme.colors.secondary,
                    )
                    SEText(
                        date,
                        style = SETheme.typography.bodySmall,
                        color = SETheme.colors.onSurfaceVariant,
                    )
                }
            }
            if (expense.notes.isNotBlank())
                item(key = "notes") {
                    Column {
                        SEText(
                            stringResource(R.string.expense_notes),
                            style = SETheme.typography.titleSmall,
                        )
                        SEText(expense.notes)
                    }
                }
            items(expense.photos) { id ->
                SEButton(
                    stringResource(R.string.expense_view_photo, expense.photos.indexOf(id) + 1),
                    { onPhoto(id) },
                    style = SEButtonStyle.Text,
                )
            }
            item(key = "payer") {
                MemberIdentity(
                    expense.paidBy,
                    members,
                    supportingText = stringResource(R.string.group_paid_by_label),
                )
            }
            if (expense.createdBy != expense.paidBy) {
                item(key = "recorder") {
                    MemberIdentity(
                        expense.createdBy,
                        members,
                        supportingText = stringResource(R.string.group_recorded_by),
                    )
                }
            }
            item(key = "split") {
                Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large)) {
                    SEDivider()
                    val split =
                        stringResource(
                            when (expense.splitType) {
                                "exact" -> R.string.expense_exact
                                "percentage" -> R.string.expense_percentage
                                else -> R.string.expense_equal
                            }
                        )
                    SEText(
                        stringResource(R.string.expense_split_summary, expense.shares.size, split),
                        style = SETheme.typography.titleSmall,
                    )
                }
            }
            items(expense.shares, key = { it.userId }) { share ->
                MemberIdentity(
                    share.userId,
                    members,
                    supportingText =
                        if (share.userId == viewer) stringResource(R.string.group_you) else null,
                    trailing = {
                        SEText(
                            formatMoney(share.amount, group.currency, locale),
                            style = SETheme.typography.labelLarge,
                        )
                    },
                )
            }
        }
        if (viewer == expense.createdBy || viewer == group.ownerId) {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(SETheme.spacing.extraSmall),
            ) {
                SEButton(
                    stringResource(R.string.edit_expense),
                    onEdit,
                    modifier = Modifier.fillMaxWidth(),
                )
                SEButton(
                    stringResource(R.string.ledger_delete_expense),
                    onDelete,
                    style = SEButtonStyle.Text,
                    color = SEButtonColor.Danger,
                    elevated = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
