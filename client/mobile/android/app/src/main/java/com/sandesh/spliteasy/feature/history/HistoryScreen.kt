package com.sandesh.spliteasy.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SESelect
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onFilterChange: (HistoryFilter) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    SEScreen(
        modifier = modifier,
        isRefreshing = state.isLoading,
        onRefresh = onRefresh,
        refreshEnabled = !state.isLoadingMore,
        title = stringResource(R.string.history_title),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(SESpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
        ) {
            item(key = "filters") {
                HistoryFilters(state.filter) { filter ->
                    listState.requestScrollToItem(0)
                    onFilterChange(filter)
                }
            }
            if (state.hasError || state.loadMoreFailed) {
                item(key = "load-status") {
                    SEText(
                        stringResource(R.string.history_pull_to_refresh),
                        color = SETheme.colors.onSurfaceVariant,
                    )
                }
            }
            if (!state.isLoading && !state.hasError && state.transactions.isEmpty()) {
                item(key = "empty") { HistoryEmpty(state.filter) }
            }
            items(state.transactions, key = { it.key }) { transaction ->
                TransactionCard(transaction, state.userId)
            }
            if (state.nextCursor != null && !state.isLoading && !state.hasError && !state.loadMoreFailed) {
                item(key = "pagination") {
                    HistoryPagination(state.isLoadingMore, onLoadMore)
                }
            }
        }
    }
}

@Composable
private fun HistoryFilters(filter: HistoryFilter, onFilterChange: (HistoryFilter) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.large)) {
        SEText(
            stringResource(R.string.history_description),
            style = SETheme.typography.bodyLarge,
            color = SETheme.colors.onSurfaceVariant,
        )
        SESelect(
            label = stringResource(R.string.history_show),
            options = HistoryFilter.entries,
            selected = filter,
            onSelected = onFilterChange,
            optionLabel = { historyFilterLabel(it) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun historyFilterLabel(filter: HistoryFilter): String = stringResource(
    when (filter) {
        HistoryFilter.All -> R.string.history_all
        HistoryFilter.Expenses -> R.string.history_expenses
        HistoryFilter.Settlements -> R.string.history_settlements
    },
)

@Composable
private fun TransactionCard(transaction: TransactionDTO, viewerId: Long?) {
    val locale = LocalConfiguration.current.locales[0]
    val expense = transaction.type == TransactionType.Expense
    SECard(Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(SESpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SEIcon(
                painterResource(if (expense) R.drawable.ic_receipt else R.drawable.ic_payment),
                contentDescription = null,
                tint = SETheme.colors.primary,
            )
            SEText(
                stringResource(if (expense) R.string.history_expense else R.string.history_settlement),
                style = SETheme.typography.labelLarge,
                color = SETheme.colors.primary,
            )
        }
        SEText(transaction.groupName, style = SETheme.typography.titleSmall, color = SETheme.colors.onSurfaceVariant)
        SEText(transactionTitle(transaction, viewerId), style = SETheme.typography.titleLarge)
        SEText(formatMoney(transaction.amount, transaction.currency, locale), style = SETheme.typography.headlineSmall)
        if (expense) {
            SEText(stringResource(R.string.history_expense_total), style = SETheme.typography.labelMedium)
            SEText(
                if (transaction.payer.id == viewerId) stringResource(R.string.history_you_paid)
                else stringResource(R.string.history_paid_by, transaction.payer.name),
            )
            transaction.yourShare?.let { share ->
                SEText(stringResource(R.string.history_your_share, formatMoney(share, transaction.currency, locale)))
            }
        }
        SEText(
            stringResource(R.string.history_added_at, formatTransactionDate(transaction.createdAt, locale)),
            style = SETheme.typography.bodySmall,
            color = SETheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun transactionTitle(transaction: TransactionDTO, viewerId: Long?): String {
    if (transaction.type == TransactionType.Expense) return transaction.description.orEmpty()
    val payee = transaction.payee ?: return stringResource(R.string.history_settlement)
    return if (transaction.payer.id == viewerId) {
        stringResource(R.string.history_payment_sent, payee.name)
    } else {
        stringResource(R.string.history_payment_received, transaction.payer.name)
    }
}

private fun formatTransactionDate(value: String, locale: Locale): String = runCatching {
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(locale).format(Instant.parse(value).atZone(ZoneId.systemDefault()))
}.getOrDefault(value)

@Composable
private fun HistoryEmpty(filter: HistoryFilter) {
    SECard(Modifier.fillMaxWidth()) {
        SEText(
            stringResource(if (filter == HistoryFilter.All) R.string.history_empty_title else R.string.history_filtered_empty_title),
            style = SETheme.typography.titleLarge,
        )
        SEText(stringResource(R.string.history_empty), color = SETheme.colors.onSurfaceVariant)
    }
}

@Composable
private fun HistoryPagination(isLoading: Boolean, onLoadMore: () -> Unit) {
    SEButton(
        text = stringResource(R.string.history_load_more),
        onClick = onLoadMore,
        loading = isLoading,
        style = SEButtonStyle.Secondary,
        elevated = false,
        modifier = Modifier.fillMaxWidth(),
    )
}
