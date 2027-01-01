package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.BudgetDTO
import com.sandesh.spliteasy.data.remote.dto.BudgetRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.components.PopKitAccordion
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency

@Composable
internal fun GroupAnalytics(group: GroupDTO, state: GroupLedgerState, onLoad: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val analytics = state.analytics
    var personal by rememberSaveable(group.id) { mutableStateOf(false) }
    if (analytics == null) {
        if (state.busy)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PopKitProgressIndicator()
            }
        else
            LedgerButton(
                R.string.ledger_show_analytics,
                onLoad,
                style = PopKitButtonStyle.Secondary,
            )
        return
    }
    val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    PopKitCard(Modifier.fillMaxWidth()) {
        PopKitText(
            stringResource(
                R.string.analytics_period,
                LocalDate.parse(analytics.from).format(dates),
                LocalDate.parse(analytics.to).minusDays(1).format(dates),
            )
        )
        PopKitText(
            stringResource(
                R.string.ledger_total_spent,
                formatMoney(analytics.totalSpent.toBigDecimal(), group.currency, locale),
            )
        )
        PopKitText(
            stringResource(
                R.string.ledger_your_spending,
                formatMoney(
                    analytics.personalSpending.totalSpent.toBigDecimal(),
                    group.currency,
                    locale,
                ),
            )
        )
        PopKitText(stringResource(R.string.ledger_expense_count, analytics.expenseCount))
    }
    PopKitTabs(
        items =
            listOf(
                PopKitTabItem(false, stringResource(R.string.analytics_group_spending)),
                PopKitTabItem(true, stringResource(R.string.analytics_your_share)),
            ),
        selected = personal,
        onSelect = { personal = it },
        modifier = Modifier.fillMaxWidth(),
    )
    val categories =
        if (personal) analytics.personalSpending.spendingByCategory
        else analytics.spendingByCategory
    val total =
        (if (personal) analytics.personalSpending.totalSpent else analytics.totalSpent)
            .toBigDecimal()
    val percent = NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 1 }
    var categoriesExpanded by rememberSaveable(group.id) { mutableStateOf(true) }
    PopKitAccordion(
        stringResource(R.string.analytics_categories),
        categoriesExpanded,
        { categoriesExpanded = it },
        Modifier.fillMaxWidth(),
    ) {
        if (total.signum() <= 0) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_empty_history),
                null,
                Modifier.fillMaxWidth(),
                size = PopKitTheme.dimensions.illustrationCompact,
            )

            PopKitText(
                stringResource(R.string.analytics_empty),
                color = PopKitTheme.colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        } else if (categories.isEmpty()) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_retry),
                null,
                Modifier.fillMaxWidth(),
                size = PopKitTheme.dimensions.illustrationCompact,
            )

            PopKitText(
                stringResource(R.string.analytics_unavailable),
                color = PopKitTheme.colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        } else {
            val bars =
                categories
                    .sortedByDescending { it.amount.toBigDecimal() }
                    .map { category ->
                        val fraction =
                            category.amount
                                .toBigDecimal()
                                .divide(total, 8, RoundingMode.HALF_UP)
                                .coerceIn(BigDecimal.ZERO, BigDecimal.ONE)
                        PopKitBarChartItem(
                            label = categoryLabel(category.category),
                            fraction = fraction.toFloat(),
                            valueLabel =
                                stringResource(
                                    R.string.analytics_category_value,
                                    formatMoney(
                                        category.amount.toBigDecimal(),
                                        group.currency,
                                        locale,
                                    ),
                                    percent.format(fraction),
                                ),
                        )
                    }
            PopKitBarChart(bars, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun GroupBudgets(
    group: GroupDTO,
    viewer: Long,
    state: GroupLedgerState,
    viewModel: GroupLedgerViewModel,
) {
    val locale = LocalConfiguration.current.locales[0]
    val owner = viewer == group.ownerId
    var editorId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val budgets = state.budgets
    if (budgets == null) {
        LedgerButton(
            R.string.ledger_show_budgets,
            { viewModel.loadBudgets(group.id, reset = true) },
            !state.busy,
            style = PopKitButtonStyle.Secondary,
        )
        return
    }
    if (owner)
        LedgerButton(
            R.string.ledger_add_budget,
            { editorId = 0L },
            !state.busy,
            style = PopKitButtonStyle.Primary,
            elevated = true,
            color = PopKitButtonColor.Secondary,
        )
    if (budgets.isEmpty()) PopKitText(stringResource(R.string.ledger_no_budgets))
    budgets.forEach { budget ->
        PopKitCard(Modifier.fillMaxWidth()) {
            PopKitText(categoryLabel(budget.category), style = PopKitTheme.typography.titleMedium)
            PopKitText(stringResource(R.string.ledger_analytics_range, budget.from, budget.to))
            PopKitText(
                stringResource(
                    R.string.ledger_budget_progress,
                    formatMoney(budget.spent.toBigDecimal(), group.currency, locale),
                    formatMoney(budget.amount.toBigDecimal(), group.currency, locale),
                    formatMoney(budget.remaining.toBigDecimal(), group.currency, locale),
                )
            )
            if (owner) {
                LedgerButton(R.string.ledger_edit_budget, { editorId = budget.id }, !state.busy)
                LedgerButton(
                    R.string.ledger_delete_budget,
                    { deleteId = budget.id },
                    !state.busy,
                    color = PopKitButtonColor.Danger,
                )
            }
        }
    }
    if (state.moreBudgets)
        LedgerButton(
            R.string.ledger_load_more,
            { viewModel.loadBudgets(group.id, reset = false) },
            !state.busy,
        )

    editorId?.let { id ->
        val budget = budgets.firstOrNull { it.id == id }
        if (id == 0L || budget != null)
            BudgetEditor(group, budget, onDismiss = { editorId = null }) { payload ->
                editorId = null
                viewModel.saveBudget(group.id, budget, payload)
            }
    }
    budgets
        .firstOrNull { it.id == deleteId }
        ?.let { budget ->
            PopKitModal(
                title = stringResource(R.string.ledger_delete_budget),
                onDismissRequest = { deleteId = null },
                actions = {
                    PopKitButton(
                        stringResource(R.string.ledger_delete_budget),
                        {
                            deleteId = null
                            viewModel.deleteBudget(group.id, budget)
                        },
                        style = PopKitButtonStyle.Danger,
                    )
                },
            ) {
                PopKitText(categoryLabel(budget.category))
            }
        }
}

@Composable
private fun BudgetEditor(
    group: GroupDTO,
    budget: BudgetDTO?,
    onDismiss: () -> Unit,
    onSave: (BudgetRequest) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val today = LocalDate.now()
    var category by rememberSaveable {
        mutableStateOf(
            LedgerCategory.entries.firstOrNull { it.value == budget?.category }
                ?: LedgerCategory.All
        )
    }
    var from by rememberSaveable { mutableStateOf(budget?.from ?: today.toString()) }
    var to by rememberSaveable { mutableStateOf(budget?.to ?: today.plusMonths(1).toString()) }
    var input by rememberSaveable {
        mutableStateOf(
            budget
                ?.amount
                ?.let {
                    BigDecimal(it)
                        .movePointLeft(Currency.getInstance(group.currency).defaultFractionDigits)
                        .toPlainString()
                }
                .orEmpty()
        )
    }
    val amount = parseMinorUnits(input, group.currency, locale)?.takeIf { it > 0 }
    val validDates = runCatching {
        val start = LocalDate.parse(from)
        val end = LocalDate.parse(to)
        start.year in 1..9999 && end.year in 1..9999 && end > start && end <= start.plusDays(366)
    }
        .getOrDefault(false)
    PopKitModal(
        title =
            stringResource(
                if (budget == null) R.string.ledger_add_budget else R.string.ledger_edit_budget
            ),
        onDismissRequest = onDismiss,
        actions = {
            LedgerButton(
                R.string.ledger_confirm,
                { amount?.let { onSave(BudgetRequest(category.value, from, to, it)) } },
                amount != null && validDates,
                style = PopKitButtonStyle.Primary,
                elevated = true,
            )
        },
    ) {
        PopKitSelect(
            stringResource(R.string.ledger_category),
            LedgerCategory.entries,
            category,
            { category = it },
            { stringResource(it.label) },
            leadingContent = { CategoryIcon(it) },
        )
        LedgerField(R.string.ledger_date_from, from, { from = it }, true)
        LedgerField(R.string.ledger_date_to, to, { to = it }, true)
        PopKitTextField(
            input,
            { input = it },
            Modifier.fillMaxWidth(),
            labelText = stringResource(R.string.expense_amount),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
}

@Composable
internal fun categoryLabel(value: String): String =
    stringResource(
        (LedgerCategory.entries.firstOrNull { it.value.equals(value, ignoreCase = true) }
                ?: LedgerCategory.Other)
            .label
    )
