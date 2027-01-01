package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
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
    loadPhoto: suspend (String) -> ByteArray,
) {
    val locale = LocalConfiguration.current.locales[0]
    val date = runCatching {
        LocalDate.parse(expense.expenseDate)
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }
        .getOrDefault(expense.expenseDate)
    PopKitBottomSheet(stringResource(R.string.expense_details), onDismiss) { _ ->
        LazyColumn(
            Modifier.weight(1f, fill = false).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.large),
        ) {
            item(key = "summary") {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
                ) {
                    PopKitText(expense.description, style = PopKitTheme.typography.titleLarge)
                    PopKitText(
                        formatMoney(expense.amount, group.currency, locale),
                        style = PopKitTheme.typography.headlineMedium,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
                    ) {
                        CategoryIcon(
                            LedgerCategory.entries.firstOrNull {
                                it.value.equals(expense.category, ignoreCase = true)
                            } ?: LedgerCategory.Other
                        )
                        PopKitText(
                            categoryLabel(expense.category),
                            style = PopKitTheme.typography.labelMedium,
                            color = PopKitTheme.colors.secondary,
                        )
                    }
                    PopKitText(
                        date,
                        style = PopKitTheme.typography.bodySmall,
                        color = PopKitTheme.colors.onSurfaceVariant,
                    )
                }
            }
            if (
                expense.category.equals("other", ignoreCase = true) &&
                    expense.categoryDetail.isNotBlank()
            )
                item(key = "category-detail") {
                    PopKitText(
                        stringResource(
                            R.string.expense_category_detail_value,
                            expense.categoryDetail,
                        )
                    )
                }
            if (expense.notes.isNotBlank())
                item(key = "notes") {
                    Column(Modifier.fillMaxWidth()) {
                        PopKitText(
                            stringResource(R.string.expense_notes),
                            style = PopKitTheme.typography.titleSmall,
                        )
                        PopKitText(expense.notes)
                    }
                }
            if (expense.photos.isNotEmpty()) {
                item(key = "photos") {
                    ExpensePhotoGallery(expense.photos, loadPhoto, onOpen = onPhoto)
                }
            }
            item(key = "payer") {
                MemberIdentity(
                    expense.paidBy,
                    members,
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = stringResource(R.string.group_paid_by_label),
                )
            }
            if (expense.createdBy != expense.paidBy) {
                item(key = "recorder") {
                    MemberIdentity(
                        expense.createdBy,
                        members,
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = stringResource(R.string.group_recorded_by),
                    )
                }
            }
            item(key = "split") {
                Column(verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.large)) {
                    PopKitDivider()
                    val split =
                        stringResource(
                            when (expense.splitType) {
                                "exact" -> R.string.expense_exact
                                "percentage" -> R.string.expense_percentage
                                else -> R.string.expense_equal
                            }
                        )
                    PopKitText(
                        stringResource(R.string.expense_split_summary, expense.shares.size, split),
                        style = PopKitTheme.typography.titleSmall,
                    )
                }
            }
            items(expense.shares, key = { it.userId }) { share ->
                MemberIdentity(
                    share.userId,
                    members,
                    modifier = Modifier.fillMaxWidth(),
                    supportingText =
                        if (share.userId == viewer) stringResource(R.string.group_you) else null,
                    trailing = {
                        PopKitText(
                            formatMoney(share.amount, group.currency, locale),
                            style = PopKitTheme.typography.labelLarge,
                        )
                    },
                )
            }
        }
        if (viewer == expense.createdBy || viewer == group.ownerId) {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.extraSmall),
            ) {
                PopKitButton(
                    stringResource(R.string.edit_expense),
                    onEdit,
                    modifier = Modifier.fillMaxWidth(),
                )
                PopKitButton(
                    stringResource(R.string.ledger_delete_expense),
                    onDelete,
                    style = PopKitButtonStyle.Text,
                    color = PopKitButtonColor.Danger,
                    elevated = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
