package com.sandesh.spliteasy.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarSize
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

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
    SEScreen(
        title = stringResource(R.string.home_title),
        isRefreshing = state.refreshing,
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
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.medium)) {
        FirstUseTip(FirstUseGuide.Home, showFirstUse, onDismissFirstUse) {
            SEText(
                stringResource(R.string.home_recent_activity),
                modifier = Modifier.semantics { heading() },
                style = SETheme.typography.titleLarge,
            )
        }
        if (state.isLoading && state.recentTransactions.isEmpty()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                SEProgressIndicator()
            }
        } else if (!state.hasError && state.recentTransactions.isEmpty()) {
            SEIllustration(
                painterResource(R.drawable.mascot_empty_history),
                null,
                Modifier.fillMaxWidth(),
                size = SETheme.dimensions.illustrationCompact,
            )
            SEText(stringResource(R.string.home_recent_empty))
        }

        if (state.hasError) {
            if (state.recentTransactions.isEmpty())
                SEIllustration(
                    painterResource(R.drawable.mascot_retry),
                    null,
                    Modifier.fillMaxWidth(),
                    size = SETheme.dimensions.illustrationCompact,
                )

            SEText(
                stringResource(R.string.home_activity_failed),
                color = SETheme.colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        if (state.recentTransactions.isNotEmpty()) {
            val locale = LocalConfiguration.current.locales[0]
            state.recentTransactions.forEach { transaction ->
                val expense = transaction.type == TransactionType.Expense
                SECard(Modifier.fillMaxWidth(), shape = SETheme.shapes.small) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(SESpacing.small),
                        ) {
                            SEText(
                                transaction.groupName,
                                style = SETheme.typography.labelMedium,
                                color = SETheme.colors.onSurfaceVariant,
                            )
                            SEText(
                                if (expense)
                                    transaction.description
                                        ?: stringResource(R.string.history_expense)
                                else stringResource(R.string.history_settlement),
                                style = SETheme.typography.titleMedium,
                            )
                            if (!expense) {
                                SEText(
                                    stringResource(R.string.history_paid_by, transaction.payer.name)
                                )
                            }
                            SEText(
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
                        SEAvatar(
                            (transaction.actor ?: transaction.payer).avatar?.toConfig()
                                ?: SEAvatarConfig(),
                            contentDescription =
                                stringResource(
                                    if (transaction.actor == null) R.string.history_paid_by
                                    else R.string.history_recorded_by,
                                    (transaction.actor ?: transaction.payer).name,
                                ),
                            size = SEAvatarSize.Large,
                        )
                    }
                }
            }
        }
        SEButton(
            stringResource(R.string.home_view_history),
            onHistory,
            modifier = Modifier.fillMaxWidth(),
            color = SEButtonColor.Secondary,
            style = SEButtonStyle.Secondary,
            elevated = false,
            trailingIcon = { SEIcon(painterResource(R.drawable.ic_arrow_right), null) },
        )
    }
}
