package com.sandesh.spliteasy.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.sandesh.spliteasy.feature.analytics.SpendingAnalytics
import com.sandesh.spliteasy.feature.guidance.FirstUseGuide
import com.sandesh.spliteasy.feature.guidance.FirstUseTip
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonColor
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCard
import io.github.sandeshyele2000.popkit.components.PopKitIcon
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitProgressIndicator
import io.github.sandeshyele2000.popkit.components.PopKitScreen
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatar
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onHistory: () -> Unit,
    floatingActionButton: (@Composable () -> Unit)? = null,
    showFirstUse: Boolean = false,
    onDismissFirstUse: () -> Unit = {},
    onAnalytics: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    PopKitScreen(
        title = stringResource(R.string.home_title),
        isRefreshing = state.refreshing,
        onRefresh = onRefresh,
        floatingActionButton = { floatingActionButton?.invoke() },
    ) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(scrollState)
                .padding(PopKitSpacing.screenPadding)
                .padding(
                    bottom =
                        if (floatingActionButton == null) PopKitSpacing.none
                        else PopKitTheme.dimensions.floatingActionsInset
                ),
            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.sectionGap),
        ) {
            SpendingAnalytics(
                state.analytics,
                state.analyticsFailed,
                state.isLoading,
                onRefresh,
                onExplore = onAnalytics,
            )
            RecentActivity(state, onHistory, showFirstUse, onDismissFirstUse)
        }
    }
}

@Composable
private fun RecentActivity(
    state: HomeUiState,
    onHistory: () -> Unit,
    showFirstUse: Boolean,
    onDismissFirstUse: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.medium)) {
        FirstUseTip(FirstUseGuide.Home, showFirstUse, onDismissFirstUse) {
            PopKitText(
                stringResource(R.string.home_recent_activity),
                modifier = Modifier.semantics { heading() },
                style = PopKitTheme.typography.titleLarge,
            )
        }
        if (state.isLoading && state.recentTransactions.isEmpty()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PopKitProgressIndicator()
            }
        } else if (!state.hasError && state.recentTransactions.isEmpty()) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_empty_history),
                null,
                Modifier.fillMaxWidth(),
                size = PopKitTheme.dimensions.illustrationCompact,
            )
            PopKitText(stringResource(R.string.home_recent_empty))
        }

        if (state.hasError) {
            if (state.recentTransactions.isEmpty())
                PopKitIllustration(
                    painterResource(R.drawable.mascot_retry),
                    null,
                    Modifier.fillMaxWidth(),
                    size = PopKitTheme.dimensions.illustrationCompact,
                )

            PopKitText(
                stringResource(R.string.home_activity_failed),
                color = PopKitTheme.colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        if (state.recentTransactions.isNotEmpty()) {
            val locale = LocalConfiguration.current.locales[0]
            state.recentTransactions.forEach { transaction ->
                val expense = transaction.type == TransactionType.Expense
                PopKitCard(Modifier.fillMaxWidth(), shape = PopKitTheme.shapes.small) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PopKitSpacing.medium),
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small),
                        ) {
                            PopKitText(
                                transaction.groupName,
                                style = PopKitTheme.typography.labelMedium,
                                color = PopKitTheme.colors.onSurfaceVariant,
                            )
                            PopKitText(
                                if (expense)
                                    transaction.description
                                        ?: stringResource(R.string.history_expense)
                                else stringResource(R.string.history_settlement),
                                style = PopKitTheme.typography.titleMedium,
                            )
                            if (!expense) {
                                PopKitText(
                                    stringResource(R.string.history_paid_by, transaction.payer.name)
                                )
                            }
                            PopKitText(
                                if (expense && transaction.yourShare != null) {
                                    stringResource(
                                        R.string.history_your_share,
                                        formatMoney(
                                            transaction.yourShare,
                                            transaction.currency,
                                            locale,
                                        ),
                                    )
                                } else {
                                    stringResource(
                                        if (expense) R.string.home_expense_total
                                        else R.string.home_settlement_amount,
                                        formatMoney(
                                            transaction.amount,
                                            transaction.currency,
                                            locale,
                                        ),
                                    )
                                }
                            )
                        }
                        PopKitAvatar(
                            (transaction.actor ?: transaction.payer).avatar?.toConfig()
                                ?: PopKitAvatarConfig(),
                            contentDescription =
                                stringResource(
                                    if (transaction.actor == null) R.string.history_paid_by
                                    else R.string.history_recorded_by,
                                    (transaction.actor ?: transaction.payer).name,
                                ),
                            modifier = Modifier.size(PopKitTheme.dimensions.compactAvatar),
                        )
                    }
                }
            }
        }
        PopKitButton(
            stringResource(R.string.home_view_history),
            onHistory,
            modifier = Modifier.fillMaxWidth(),
            color = PopKitButtonColor.Secondary,
            style = PopKitButtonStyle.Secondary,
            elevated = false,
            trailingIcon = { PopKitIcon(painterResource(R.drawable.ic_arrow_right), null) },
        )
    }
}
