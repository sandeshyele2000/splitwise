package com.sandesh.spliteasy.feature.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.feature.ledger.CategoryIcon
import com.sandesh.spliteasy.feature.ledger.LedgerCategory
import com.sandesh.spliteasy.feature.ledger.normalizeCategoryDetail
import com.spliteasy.designsystem.components.SEBottomSheet
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEDatePickerDialog
import com.spliteasy.designsystem.components.SEIconButton
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SESelect
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class AnalyticsPeriod(val label: Int) {
    Last30Days(R.string.analytics_last_30),
    Last90Days(R.string.analytics_last_90),
    ThisYear(R.string.analytics_this_year),
    Custom(R.string.analytics_custom),
}

@Composable
internal fun AnalyticsScreen(
    state: AnalyticsUiState,
    onApply: (LocalDate, LocalDate) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    val scroll = rememberScrollState()
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf(LedgerCategory.All) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var currency by rememberSaveable { mutableStateOf<String?>(null) }
    SEScreen(
        title = stringResource(R.string.home_analytics),
        onBack = onBack,
        onRefresh = onRefresh,
        isRefreshing = state.refreshing,
        actions = {
            SEIconButton(
                painterResource(R.drawable.ic_filter),
                stringResource(R.string.analytics_filters),
                { filtersOpen = true },
                elevated = false,
                outlined = false,
            )
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(SETheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large),
        ) {
            if (state.loading) SEProgressIndicator()
            SpendingAnalytics(
                state.analytics,
                state.failed,
                state.loading,
                onRefresh,
                detailed = true,
                currency = currency,
                showCurrencyFilter = false,
                trendCategory = category,
                trendDetail = detail,
            )
        }
    }
    if (filtersOpen) {
        SEBottomSheet(stringResource(R.string.analytics_filters), { filtersOpen = false }) { dismiss
            ->
            Column(
                Modifier.weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
            ) {
                AnalyticsFilters(
                    state.from,
                    state.through,
                    state.analytics?.currencies?.map { it.currency }.orEmpty(),
                    currency,
                    category,
                    detail,
                    state.analytics
                        ?.currencies
                        .orEmpty()
                        .flatMap { it.categorySpendingByDay }
                        .filter { it.category.equals("other", ignoreCase = true) }
                        .map { normalizeCategoryDetail(it.categoryDetail) }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .sorted(),
                ) { from, through, selected, selectedCategory, selectedDetail ->
                    currency = selected
                    category = selectedCategory
                    detail = selectedDetail
                    onApply(from, through)
                    dismiss()
                }
            }
        }
    }
}

@Composable
private fun AnalyticsFilters(
    appliedFrom: LocalDate,
    appliedThrough: LocalDate,
    currencies: List<String>,
    appliedCurrency: String?,
    appliedCategory: LedgerCategory,
    appliedDetail: String?,
    otherDetails: List<String>,
    onApply: (LocalDate, LocalDate, String?, LedgerCategory, String?) -> Unit,
) {
    var draftCategory by rememberSaveable(appliedCategory) { mutableStateOf(appliedCategory) }
    var draftDetail by rememberSaveable(appliedDetail) { mutableStateOf(appliedDetail) }
    var draftCurrency by rememberSaveable(appliedCurrency) { mutableStateOf(appliedCurrency) }
    var from by rememberSaveable(appliedFrom) { mutableStateOf(appliedFrom.toString()) }
    var through by rememberSaveable(appliedThrough) { mutableStateOf(appliedThrough.toString()) }
    var period by
        rememberSaveable(appliedFrom, appliedThrough) {
            val today = LocalDate.now()
            mutableStateOf(
                when {
                    appliedThrough != today -> AnalyticsPeriod.Custom
                    appliedFrom == today.minusDays(29) -> AnalyticsPeriod.Last30Days
                    appliedFrom == today.minusDays(89) -> AnalyticsPeriod.Last90Days
                    appliedFrom == today.withDayOfYear(1) -> AnalyticsPeriod.ThisYear
                    else -> AnalyticsPeriod.Custom
                }
            )
        }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    val start = LocalDate.parse(from)
    val end = LocalDate.parse(through)
    val valid = validAnalyticsRange(start, end)
    val locale = LocalConfiguration.current.locales[0]
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    SESelect(
        stringResource(R.string.personal_analytics_range),
        AnalyticsPeriod.entries,
        period,
        { selected ->
            period = selected
            val today = LocalDate.now()
            val first =
                when (selected) {
                    AnalyticsPeriod.Last30Days -> today.minusDays(29)
                    AnalyticsPeriod.Last90Days -> today.minusDays(89)
                    AnalyticsPeriod.ThisYear -> today.withDayOfYear(1)
                    AnalyticsPeriod.Custom -> start
                }
            from = first.toString()
            if (selected != AnalyticsPeriod.Custom) through = today.toString()
        },
        { stringResource(it.label) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (currencies.size > 1) {
        SESelect(
            stringResource(R.string.home_analytics_currency),
            currencies,
            draftCurrency?.takeIf { it in currencies } ?: currencies.first(),
            { draftCurrency = it },
            { it },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    SESelect(
        stringResource(R.string.analytics_trend_category),
        LedgerCategory.entries,
        draftCategory,
        {
            draftCategory = it
            draftDetail = null
        },
        { stringResource(it.label) },
        modifier = Modifier.fillMaxWidth(),
        leadingContent = { CategoryIcon(it) },
    )
    if (draftCategory == LedgerCategory.Other && otherDetails.isNotEmpty()) {
        SESelect(
            stringResource(R.string.analytics_other_detail),
            listOf("") + otherDetails,
            draftDetail.orEmpty(),
            { draftDetail = it.ifBlank { null } },
            { if (it.isBlank()) stringResource(R.string.analytics_other_all) else it },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (period == AnalyticsPeriod.Custom) {
        SEButton(
            stringResource(
                R.string.activity_date_button,
                stringResource(R.string.activity_range_start),
                start.format(formatter),
            ),
            { picker = "from" },
            style = SEButtonStyle.Secondary,
            elevated = false,
            modifier = Modifier.fillMaxWidth(),
        )
        SEButton(
            stringResource(
                R.string.activity_date_button,
                stringResource(R.string.activity_range_end),
                end.format(formatter),
            ),
            { picker = "through" },
            style = SEButtonStyle.Secondary,
            elevated = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (!valid)
        SEText(stringResource(R.string.analytics_invalid_range), color = SETheme.colors.error)
    SEButton(
        stringResource(R.string.activity_apply_filters),
        {
            onApply(
                start,
                end,
                draftCurrency?.takeIf { it in currencies } ?: currencies.firstOrNull(),
                draftCategory,
                draftDetail.takeIf { draftCategory == LedgerCategory.Other },
            )
        },
        enabled = valid,
        modifier = Modifier.fillMaxWidth(),
    )
    picker?.let { field ->
        val selected = if (field == "from") start else end
        SEDatePickerDialog(
            selectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            onConfirm = { millis ->
                val date =
                    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                if (field == "from") from = date else through = date
                picker = null
            },
            onDismissRequest = { picker = null },
        )
    }
}
