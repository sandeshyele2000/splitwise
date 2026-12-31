package com.sandesh.spliteasy.feature.analytics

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
import com.spliteasy.designsystem.components.SEAccordion
import com.spliteasy.designsystem.components.SEBarChart
import com.spliteasy.designsystem.components.SEBarChartItem
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SELineChart
import com.spliteasy.designsystem.components.SELineChartItem
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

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
    var expanded by rememberSaveable(summary.currency) { mutableStateOf(true) }
    val locale = LocalConfiguration.current.locales[0]
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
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
    SEAccordion(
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
            SEText(stringResource(R.string.analytics_trend_unavailable))
        } else if (weeks.all { it.second.signum() == 0 }) {
            SEIllustration(
                painterResource(R.drawable.mascot_empty_history),
                null,
                Modifier.fillMaxWidth(),
                size = SETheme.dimensions.illustrationCompact,
            )
            SEText(stringResource(R.string.analytics_empty))
        } else {
            val max = weeks.maxOf { it.second }.max(BigDecimal.ONE)
            fun fraction(amount: BigDecimal) =
                amount.divide(max, 8, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
            if (detailed) {
                SELineChart(
                    weeks.map { (date, amount) ->
                        SELineChartItem(
                            formatter.format(date),
                            fraction(amount),
                            formatMoney(amount, summary.currency, locale),
                        )
                    },
                    maximumLabel = formatMoney(max, summary.currency, locale),
                    minimumLabel = formatMoney(BigDecimal.ZERO, summary.currency, locale),
                )
            } else {
                SEBarChart(
                    weeks.map { (date, amount) ->
                        SEBarChartItem(
                            stringResource(
                                R.string.home_analytics_week,
                                formatter.format(date),
                                formatter.format(minOf(date.plusDays(6), to.minusDays(1))),
                            ),
                            fraction(amount),
                            formatMoney(amount, summary.currency, locale),
                        )
                    }
                )
            }
        }
    }
}
