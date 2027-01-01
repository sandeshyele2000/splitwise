package com.sandesh.spliteasy.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatar
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun ActivityScreen(
    state: HistoryUiState,
    onDateSelected: (LocalDate) -> Unit,
    onApplyFilters: (HistoryFilter, LocalDate?, LocalDate?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val activeFilterCount =
        (if (state.filter == HistoryFilter.All) 0 else 1) + (if (state.rangeStart == null) 0 else 1)
    val filterStatus =
        pluralStringResource(
            R.plurals.activity_active_filters,
            activeFilterCount,
            activeFilterCount,
        )
    LaunchedEffect(state.selectedDate, state.filter, state.rangeStart, state.rangeEnd) {
        listState.scrollToItem(0)
    }
    PopKitScreen(
        modifier = modifier,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        refreshEnabled = !state.isLoadingMore,
        title = stringResource(R.string.history_title),
        scrollToTop = rememberPopKitScrollToTopAction(listState),
        actions = {
            PopKitIconButton(
                painterResource(R.drawable.ic_filter),
                stringResource(R.string.activity_filter),
                { filtersOpen = true },
                elevated = false,
                outlined = false,
                modifier = Modifier.semantics { stateDescription = filterStatus },
                contentColor =
                    if (state.filter != HistoryFilter.All || state.rangeStart != null)
                        PopKitTheme.colors.secondary
                    else PopKitTheme.colors.onSurface,
            )
        },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = PopKitSpacing.screenPadding,
                    top = PopKitSpacing.small,
                    end = PopKitSpacing.screenPadding,
                    bottom = PopKitTheme.dimensions.touchTarget + PopKitSpacing.huge,
                ),
            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
        ) {
            item(key = "calendar") {
                PopKitCalendar(
                    selectedDate = state.selectedDate,
                    onDateSelected = onDateSelected,
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    minDate = state.rangeStart,
                    maxDate = state.rangeEnd,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.hasError || state.loadMoreFailed) {
                item(key = "load-status") {
                    if (state.transactions.isEmpty())
                        PopKitIllustration(
                            painterResource(R.drawable.mascot_retry),
                            null,
                            Modifier.fillMaxWidth(),
                            size = PopKitTheme.dimensions.illustrationCompact,
                        )

                    PopKitText(
                        stringResource(R.string.history_pull_to_refresh),
                        color = PopKitTheme.colors.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (state.isLoading && !state.isRefreshing && state.transactions.isEmpty()) {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        PopKitProgressIndicator()
                    }
                }
            }
            if (!state.isLoading && !state.hasError && state.transactions.isEmpty()) {
                item(key = "empty") { HistoryEmpty() }
            }
            items(state.transactions, key = { it.key }) { transaction ->
                TransactionRow(transaction, state.userId, state.zoneId)
            }
            if (
                state.nextCursor != null &&
                    !state.isLoading &&
                    !state.hasError &&
                    !state.loadMoreFailed
            ) {
                item(key = "pagination") { HistoryPagination(state.isLoadingMore, onLoadMore) }
            }
        }
    }
    if (filtersOpen) {
        ActivityFiltersSheet(state, onDismiss = { filtersOpen = false }) { filter, start, end ->
            onApplyFilters(filter, start, end)
        }
    }
}

@Composable
private fun TransactionRow(transaction: TransactionDTO, viewerId: Long?, zoneId: String) {
    val locale = LocalConfiguration.current.locales[0]
    val expense = transaction.type == TransactionType.Expense
    PopKitCard(
        Modifier.fillMaxWidth(),
        shape = PopKitTheme.shapes.small,
        contentPadding = PaddingValues(PopKitSpacing.medium),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PopKitSpacing.small),
        ) {
            PopKitAvatar(
                (transaction.actor ?: transaction.payer).avatar?.toConfig() ?: PopKitAvatarConfig(),
                modifier = Modifier.size(PopKitTheme.dimensions.compactAvatar),
                contentDescription =
                    stringResource(
                        if (transaction.actor == null) R.string.history_paid_by
                        else R.string.history_recorded_by,
                        (transaction.actor ?: transaction.payer).name,
                    ),
            )
            Column(Modifier.weight(1f)) {
                PopKitText(
                    transaction.groupName,
                    style = PopKitTheme.typography.labelMedium,
                    color = PopKitTheme.colors.onSurfaceVariant,
                )
                PopKitText(
                    stringResource(
                        if (expense) R.string.history_expense else R.string.history_settlement
                    ),
                    style = PopKitTheme.typography.labelMedium,
                    color = PopKitTheme.colors.tertiary,
                )
            }
        }
        PopKitText(
            transactionTitle(transaction, viewerId),
            style = PopKitTheme.typography.titleMedium,
        )
        PopKitText(
            formatMoney(transaction.amount, transaction.currency, locale),
            style = PopKitTheme.typography.titleLarge,
        )
        if (expense) {
            PopKitText(
                stringResource(R.string.history_expense_total),
                style = PopKitTheme.typography.bodySmall,
            )
            PopKitText(
                if (transaction.payer.id == viewerId) stringResource(R.string.history_you_paid)
                else stringResource(R.string.history_paid_by, transaction.payer.name),
                style = PopKitTheme.typography.bodySmall,
            )
            transaction.yourShare?.let { share ->
                PopKitText(
                    stringResource(
                        R.string.history_your_share,
                        formatMoney(share, transaction.currency, locale),
                    ),
                    style = PopKitTheme.typography.labelLarge,
                )
            }
        }
        PopKitText(
            stringResource(
                R.string.history_added_at,
                formatTransactionDate(transaction.createdAt, locale, zoneId),
            ),
            style = PopKitTheme.typography.bodySmall,
            color = PopKitTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun transactionTitle(transaction: TransactionDTO, viewerId: Long?): String {
    if (transaction.type == TransactionType.Expense) return transaction.description.orEmpty()
    val payee = transaction.payee ?: return stringResource(R.string.history_settlement)
    return if (transaction.payer.id == viewerId) {
        stringResource(R.string.history_payment_sent, payee.name)
    } else if (payee.id == viewerId) {
        stringResource(R.string.history_payment_received, transaction.payer.name)
    } else {
        stringResource(R.string.history_payment_between, transaction.payer.name, payee.name)
    }
}

private fun formatTransactionDate(value: String, locale: Locale, zoneId: String): String =
    runCatching {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .format(Instant.parse(value).atZone(ZoneId.of(zoneId)))
    }
    .getOrDefault(value)

@Composable
private fun HistoryEmpty() {
    PopKitCard(Modifier.fillMaxWidth()) {
        PopKitIllustration(
            painterResource(R.drawable.mascot_empty_history),
            contentDescription = null,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        PopKitText(
            stringResource(R.string.activity_day_empty),
            style = PopKitTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HistoryPagination(isLoading: Boolean, onLoadMore: () -> Unit) {
    PopKitButton(
        text = stringResource(R.string.history_load_more),
        onClick = onLoadMore,
        loading = isLoading,
        style = PopKitButtonStyle.Text,
        elevated = false,
        modifier = Modifier.fillMaxWidth(),
    )
}
