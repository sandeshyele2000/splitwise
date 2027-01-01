package com.sandesh.spliteasy.feature.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.CurrencyAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.DailySpendingDTO
import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.feature.ledger.CategoryIcon
import com.sandesh.spliteasy.feature.ledger.LedgerCategory
import com.sandesh.spliteasy.feature.ledger.normalizeCategoryDetail
import io.github.sandeshyele2000.popkit.components.PopKitAccordion
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonColor
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCard
import io.github.sandeshyele2000.popkit.components.PopKitIcon
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitPieChart
import io.github.sandeshyele2000.popkit.components.PopKitPieChartItem
import io.github.sandeshyele2000.popkit.components.PopKitSelect
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency

private data class SpendingCharts(
    val period: BigDecimal,
    val allTime: BigDecimal,
    val categories: List<Pair<String, BigDecimal>>,
)

/** Group days into seven-day buckets; missing days remain zero and no currency is converted. */
internal fun weeklySpending(
    from: LocalDate,
    to: LocalDate,
    days: List<DailySpendingDTO>,
): List<Pair<LocalDate, BigDecimal>> {
    require(to.isAfter(from) && to <= from.plusDays(366))
    val amounts = days.groupBy { LocalDate.parse(it.day) }
    return generateSequence(from) { it.plusDays(7) }
        .takeWhile { it < to }
        .map { start ->
            val end = minOf(start.plusDays(7), to)
            val amount =
                amounts
                    .filterKeys { it >= start && it < end }
                    .values
                    .flatten()
                    .fold(BigDecimal.ZERO) { total, day ->
                        val value = day.amount.toBigDecimal()
                        require(value.signum() >= 0)
                        total + value
                    }
            start to amount
        }
        .toList()
}

@Composable
internal fun SpendingAnalytics(
    analytics: PersonalAnalyticsDTO?,
    failed: Boolean,
    loading: Boolean,
    onRetry: () -> Unit,
    detailed: Boolean = false,
    onExplore: (() -> Unit)? = null,
    currency: String? = null,
    showCurrencyFilter: Boolean = true,
    trendCategory: LedgerCategory = LedgerCategory.All,
    trendDetail: String? = null,
) {
    var selectedCurrency by rememberSaveable { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.medium)) {
        if (!detailed)
            PopKitText(
                stringResource(R.string.home_analytics),
                Modifier.semantics { heading() },
                style = PopKitTheme.typography.titleLarge,
            )
        if (detailed)
            PopKitText(
                stringResource(R.string.analytics_scope),
                color = PopKitTheme.colors.onSurfaceVariant,
            )
        if (failed) {
            if (analytics == null)
                PopKitIllustration(
                    painterResource(R.drawable.mascot_retry),
                    null,
                    Modifier.fillMaxWidth(),
                    size = PopKitTheme.dimensions.illustrationCompact,
                )

            PopKitText(
                stringResource(R.string.home_analytics_failed),
                color = PopKitTheme.colors.error,
            )
            PopKitButton(
                stringResource(R.string.invite_retry),
                onRetry,
                enabled = !loading,
                style = PopKitButtonStyle.Text,
            )
        }
        if (analytics != null && analytics.currencies.isNotEmpty()) {
            val activeCurrency = currency ?: selectedCurrency
            val summary =
                analytics.currencies.firstOrNull { it.currency == activeCurrency }
                    ?: analytics.currencies.first()
            if (showCurrencyFilter && analytics.currencies.size > 1) {
                PopKitSelect(
                    stringResource(R.string.home_analytics_currency),
                    analytics.currencies.map { it.currency },
                    summary.currency,
                    { selectedCurrency = it },
                    { it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            CurrencyAnalytics(
                summary,
                analytics.from,
                analytics.to,
                detailed,
                trendCategory,
                trendDetail,
            )
        } else if (analytics != null) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_empty_history),
                null,
                Modifier.fillMaxWidth(),
                size = PopKitTheme.dimensions.illustrationCompact,
            )
            PopKitText(stringResource(R.string.analytics_empty))
        }
        if (onExplore != null) {
            PopKitButton(
                stringResource(R.string.analytics_explore),
                onExplore,
                style = PopKitButtonStyle.Secondary,
                color = PopKitButtonColor.Tertiary,
                elevated = false,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = { PopKitIcon(painterResource(R.drawable.ic_arrow_right), null) },
            )
        }
    }
}

@Composable
private fun CurrencyAnalytics(
    summary: CurrencyAnalyticsDTO,
    fromValue: String,
    toValue: String,
    detailed: Boolean,
    trendCategory: LedgerCategory,
    trendDetail: String?,
) {
    val locale = LocalConfiguration.current.locales[0]
    val values =
        remember(summary, fromValue, toValue) {
            runCatching {
                Currency.getInstance(summary.currency)
                val from = LocalDate.parse(fromValue)
                val to = LocalDate.parse(toValue)
                val period = summary.periodSpent.toBigDecimal()
                val total = summary.totalSpent.toBigDecimal()
                require(period.signum() >= 0 && total >= period)
                val categories =
                    summary.spendingByCategory.map { it.category to it.amount.toBigDecimal() }
                require(categories.all { it.second.signum() >= 0 })
                require(
                    categories
                        .fold(BigDecimal.ZERO) { sum, it -> sum + it.second }
                        .compareTo(period) == 0
                )
                val weeks = weeklySpending(from, to, summary.spendingByDay)
                require(
                    weeks.fold(BigDecimal.ZERO) { sum, it -> sum + it.second }.compareTo(period) ==
                        0
                )
                if (summary.categorySpendingByDay.isNotEmpty()) {
                    val rows = summary.categorySpendingByDay
                    require(
                        rows.all {
                            val date = LocalDate.parse(it.day)
                            date >= from && date < to && it.amount.toBigDecimal().signum() >= 0
                        }
                    )
                    require(
                        rows
                            .fold(BigDecimal.ZERO) { sum, row -> sum + row.amount.toBigDecimal() }
                            .compareTo(period) == 0
                    )
                }
                SpendingCharts(period, total, categories.sortedByDescending { it.second })
            }
                .getOrNull()
        }
    if (values == null) {
        PopKitText(stringResource(R.string.home_analytics_unavailable))
        return
    }
    val (period, allTime, categories) = values
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val from = LocalDate.parse(fromValue)
    val to = LocalDate.parse(toValue)
    PopKitCard(Modifier.fillMaxWidth()) {
        if (!detailed)
            PopKitText(
                stringResource(R.string.home_month_expenditure),
                style = PopKitTheme.typography.titleMedium,
            )
        PopKitText(summary.currency, style = PopKitTheme.typography.labelLarge)
        if (!detailed)
            PopKitText(
                stringResource(
                    R.string.home_analytics_period,
                    formatter.format(from),
                    formatter.format(to.minusDays(1)),
                )
            )
        PopKitText(
            formatMoney(period, summary.currency, locale),
            style = PopKitTheme.typography.headlineMedium,
        )
        if (detailed)
            PopKitText(
                stringResource(
                    R.string.home_analytics_all_time,
                    formatMoney(allTime, summary.currency, locale),
                )
            )
    }
    if (period.signum() == 0) {
        PopKitIllustration(
            painterResource(R.drawable.mascot_empty_history),
            null,
            Modifier.fillMaxWidth(),
            size = PopKitTheme.dimensions.illustrationCompact,
        )
        PopKitText(stringResource(R.string.analytics_empty))
        return
    }
    if (detailed) {
        val percent = NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 1 }
        var expanded by rememberSaveable(summary.currency) { mutableStateOf(true) }
        PopKitAccordion(
            stringResource(R.string.home_analytics_categories),
            expanded,
            { expanded = it },
            Modifier.fillMaxWidth(),
        ) {
            PopKitPieChart(
                categories
                    .filter { it.second.signum() > 0 }
                    .map { (category, amount) ->
                        val fraction = amount.divide(period, 8, RoundingMode.HALF_UP)
                        val label =
                            LedgerCategory.entries
                                .firstOrNull { it.value == category }
                                ?.let { stringResource(it.label) } ?: category
                        PopKitPieChartItem(
                            label,
                            fraction.toFloat().coerceIn(0f, 1f),
                            stringResource(
                                R.string.home_analytics_chart_value,
                                formatMoney(amount, summary.currency, locale),
                                percent.format(fraction),
                            ),
                        )
                    },
                compact = true,
                leadingContent = { item ->
                    val category =
                        LedgerCategory.entries.firstOrNull {
                            stringResource(it.label) == item.label
                        }
                    CategoryIcon(category ?: LedgerCategory.Other)
                },
            )
            val otherDetails =
                summary.categorySpendingByDay
                    .filter { it.category.equals("other", ignoreCase = true) }
                    .groupBy { normalizeCategoryDetail(it.categoryDetail) }
                    .mapValues { (_, rows) ->
                        rows.fold(BigDecimal.ZERO) { sum, row -> sum + row.amount.toBigDecimal() }
                    }
            if (otherDetails.isNotEmpty()) {
                PopKitText(
                    stringResource(R.string.analytics_other_detail),
                    style = PopKitTheme.typography.titleSmall,
                )
                otherDetails.toSortedMap().forEach { (name, amount) ->
                    PopKitText(
                        stringResource(
                            R.string.home_analytics_chart_value,
                            name.ifBlank { stringResource(R.string.ledger_cat_other) },
                            formatMoney(amount, summary.currency, locale),
                        )
                    )
                }
            }
        }
    }
    SpendingTrend(summary, from, to, detailed, trendCategory, trendDetail)
}
