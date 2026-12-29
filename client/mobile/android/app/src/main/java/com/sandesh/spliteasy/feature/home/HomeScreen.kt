package com.sandesh.spliteasy.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.rememberSEScrollToTopAction
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun HomeScreen(
    name: String,
    state: HomeUiState,
    onRefresh: () -> Unit,
    onGroups: () -> Unit,
    onHistory: () -> Unit,
    floatingActionButton: (@Composable () -> Unit)? = null,
    onOpenGroup: (Long) -> Unit = {},
    onMoreGroups: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    SEScreen(
        title = stringResource(R.string.home_title),
        scrollToTop = rememberSEScrollToTopAction(scrollState),
        isRefreshing = state.isLoading,
        onRefresh = onRefresh,
        floatingActionButton = { floatingActionButton?.invoke() },
    ) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(scrollState)
                .padding(SESpacing.screenPadding)
                .padding(
                    bottom =
                        if (floatingActionButton == null) SESpacing.none
                        else SETheme.dimensions.floatingActionsInset
                ),
            verticalArrangement = Arrangement.spacedBy(SESpacing.sectionGap),
        ) {
            HomeGreeting(name, onGroups)
            HomeGroupBalances(state, onOpenGroup, onMoreGroups, onRefresh)
            HomeProgression(state)
            RecentActivity(state, onHistory)
        }
    }
}

@Composable
private fun HomeGreeting(name: String, onGroups: () -> Unit) {
    val colors = SETheme.colors
    val shape = SETheme.shapes.large
    Column(
        Modifier.fillMaxWidth()
            .background(colors.secondaryContainer, shape)
            .padding(SESpacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(SESpacing.large),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SEText(
                stringResource(R.string.home_greeting, name),
                modifier = Modifier.weight(1f).semantics { heading() },
                color = colors.onSecondaryContainer,
                style = SETheme.typography.headlineLarge,
            )
            SEIllustration(
                painterResource(R.drawable.mascot_welcome),
                null,
                size = SETheme.dimensions.illustrationCompact,
            )
        }
        SEButton(
            stringResource(R.string.home_view_groups),
            onGroups,
            color = SEButtonColor.Secondary,
            elevated = false,
        )
    }
}

@Composable
private fun RecentActivity(state: HomeUiState, onHistory: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.medium)) {
        SEText(
            stringResource(R.string.home_recent_activity),
            modifier = Modifier.semantics { heading() },
            style = SETheme.typography.titleLarge,
        )
        state.activity?.let { activity ->
            SEText(
                stringResource(R.string.home_recent_activity_scope, HomeActivityLimit),
                color = SETheme.colors.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SESpacing.small),
                verticalArrangement = Arrangement.spacedBy(SESpacing.small),
                maxItemsInEachRow = 2,
            ) {
                ActivityMetric(
                    activity.expenses,
                    stringResource(R.string.home_expenses),
                    R.drawable.ic_receipt,
                    modifier = Modifier.weight(1f),
                )
                ActivityMetric(
                    activity.settlements,
                    stringResource(R.string.home_settlements),
                    R.drawable.ic_payment,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (state.hasError) {
            SEText(
                stringResource(R.string.home_activity_failed),
                color = SETheme.colors.onSurfaceVariant,
            )
        }
        if (state.recentTransactions.isNotEmpty()) {
            val locale = LocalConfiguration.current.locales[0]
            state.recentTransactions.forEach { transaction ->
                val expense = transaction.type == TransactionType.Expense
                SECard(Modifier.fillMaxWidth()) {
                    SEText(
                        stringResource(
                            R.string.ledger_group_currency,
                            transaction.groupName,
                            transaction.currency,
                        ),
                        style = SETheme.typography.labelMedium,
                        color = SETheme.colors.onSurfaceVariant,
                    )
                    SEText(
                        if (expense)
                            transaction.description ?: stringResource(R.string.history_expense)
                        else stringResource(R.string.history_settlement),
                        style = SETheme.typography.titleMedium,
                    )
                    SEText(
                        if (expense && transaction.yourShare != null) {
                            stringResource(
                                R.string.history_your_share,
                                formatMoney(transaction.yourShare, transaction.currency, locale),
                            )
                        } else {
                            stringResource(
                                if (expense) R.string.home_expense_total
                                else R.string.home_settlement_amount,
                                formatMoney(transaction.amount, transaction.currency, locale),
                            )
                        }
                    )
                }
            }
        }
        SEButton(
            stringResource(R.string.home_view_history),
            onHistory,
            modifier = Modifier.fillMaxWidth(),
            color = SEButtonColor.Secondary,
            elevated = false,
        )
    }
}

@Composable
private fun ActivityMetric(count: Int, label: String, icon: Int, modifier: Modifier) {
    val colors = SETheme.colors
    SECard(modifier) {
        Box(
            Modifier.clip(SETheme.shapes.small)
                .background(colors.secondaryContainer)
                .padding(SESpacing.small)
        ) {
            SEIcon(
                painterResource(icon),
                contentDescription = null,
                tint = colors.onSecondaryContainer,
            )
        }
        SEText(
            stringResource(R.string.home_metric_value, count),
            style = SETheme.typography.headlineLarge,
        )
        SEText(label, color = colors.onSurfaceVariant, style = SETheme.typography.labelLarge)
    }
}
