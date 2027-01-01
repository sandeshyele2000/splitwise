package com.sandesh.spliteasy.feature.analytics

import android.text.format.DateFormat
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
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.CategoryDayDTO
import com.sandesh.spliteasy.data.remote.dto.CurrencyAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.DailySpendingDTO
import com.sandesh.spliteasy.feature.ledger.LedgerCategory
import com.sandesh.spliteasy.feature.ledger.normalizeCategoryDetail
import io.github.sandeshyele2000.popkit.components.PopKitAccordion
import io.github.sandeshyele2000.popkit.components.PopKitBarChart
import io.github.sandeshyele2000.popkit.components.PopKitBarChartItem
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitLineChart
import io.github.sandeshyele2000.popkit.components.PopKitLineChartItem
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal fun categoryTrendDays(
    days: List<CategoryDayDTO>,
    category: String,
    detail: String?,
): List<DailySpendingDTO> =
    days
        .filter {
            (category.equals("all", ignoreCase = true) ||
                it.category.equals(category, ignoreCase = true)) &&
                (detail == null ||
                    normalizeCategoryDetail(it.categoryDetail) == normalizeCategoryDetail(detail))
        }
        .map { DailySpendingDTO(it.day, it.amount) }

@Composable
internal fun SpendingTrend(
    summary: CurrencyAnalyticsDTO,
    from: LocalDate,
    to: LocalDate,
    detailed: Boolean,
    category: LedgerCategory,
    detail: String?,
) {
    var expanded by rememberSaveable(summary.currency, detailed) { mutableStateOf(detailed) }
    val locale = LocalConfiguration.current.locales[0]
    val formatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    val activeDetail = detail.takeIf { category == LedgerCategory.Other }
    val weeks =
        remember(summary, from, to, category, activeDetail) {
            runCatching {
                val days =
                    if (category == LedgerCategory.All) summary.spendingByDay
                    else {
                        require(
                            summary.categorySpendingByDay.isNotEmpty() ||
                                summary.periodSpent.toBigDecimal().signum() == 0
                        )
                        categoryTrendDays(
                            summary.categorySpendingByDay,
                            category.value,
                            activeDetail,
                        )
                    }
                weeklySpending(from, to, days)
            }
                .getOrNull()
        }
    PopKitAccordion(
        stringResource(R.string.home_analytics_trend),
        expanded,
        { expanded = it },
        Modifier.fillMaxWidth(),
        supportingText =
            stringResource(
                R.string.analytics_trend_scope,
                activeDetail ?: stringResource(category.label),
            ),
    ) {
        if (weeks == null) {
            PopKitText(stringResource(R.string.analytics_trend_unavailable))
        } else if (weeks.all { it.second.signum() == 0 }) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_empty_history),
                null,
                Modifier.fillMaxWidth(),
                size = PopKitTheme.dimensions.illustrationCompact,
            )
            PopKitText(stringResource(R.string.analytics_empty))
        } else {
            val max = weeks.maxOf { it.second }.max(BigDecimal.ONE)
            fun fraction(amount: BigDecimal) =
                amount.divide(max, 8, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
            if (detailed) {
                PopKitLineChart(
                    weeks.map { (date, amount) ->
                        PopKitLineChartItem(
                            formatter.format(date),
                            fraction(amount),
                            formatMoney(amount, summary.currency, locale),
                        )
                    },
                    maximumLabel = formatMoney(max, summary.currency, locale),
                    minimumLabel = formatMoney(BigDecimal.ZERO, summary.currency, locale),
                )
            } else {
                PopKitBarChart(
                    weeks.map { (date, amount) ->
                        PopKitBarChartItem(
                            stringResource(
                                R.string.home_analytics_week,
                                formatter.format(date),
                                formatter.format(minOf(date.plusDays(6), to.minusDays(1))),
                            ),
                            fraction(amount),
                            formatMoney(amount, summary.currency, locale),
                        )
                    },
                    color = PopKitTheme.colors.secondary,
                )
            }
            if (weeks.last().first.plusDays(7) > to) {
                PopKitText(
                    stringResource(R.string.analytics_partial_week),
                    style = PopKitTheme.typography.bodySmall,
                    color = PopKitTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}
