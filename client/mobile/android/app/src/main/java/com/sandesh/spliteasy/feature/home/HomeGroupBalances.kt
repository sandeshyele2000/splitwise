package com.sandesh.spliteasy.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.feature.groups.GroupMemberAvatars
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
import java.math.BigDecimal

@Composable
internal fun HomeGroupBalances(
    state: HomeUiState,
    onOpenGroup: (Long) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.medium)) {
        SEText(stringResource(R.string.home_group_balances), style = SETheme.typography.titleMedium)
        if (state.isLoading && state.groups.isEmpty())
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                SEProgressIndicator()
            }
        if (!state.isLoading && !state.groupsFailed && state.groups.isEmpty()) {
            SEText(
                stringResource(R.string.home_group_balances_empty),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        state.groups.forEach { group ->
            SECard(Modifier.fillMaxWidth(), onClick = { onOpenGroup(group.id) }) {
                SEText(group.name, style = SETheme.typography.titleMedium)
                GroupMemberAvatars(group)
                val owed = group.owed?.toBigDecimalOrNull()
                val receivable = group.receivable?.toBigDecimalOrNull()
                if (owed == null || receivable == null) {
                    SEText(
                        stringResource(R.string.home_group_balance_unavailable),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    SEText(
                        stringResource(
                            R.string.home_group_owed,
                            formatMoney(owed, group.currency, locale),
                        ),
                        color =
                            if (owed > BigDecimal.ZERO) SETheme.feedback.moneyOwed
                            else SETheme.colors.onSurfaceVariant,
                    )
                    SEText(
                        stringResource(
                            R.string.home_group_receivable,
                            formatMoney(receivable, group.currency, locale),
                        ),
                        color =
                            if (receivable > BigDecimal.ZERO) SETheme.feedback.moneyReceivable
                            else SETheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
        if (state.groupsFailed) {
            SEText(
                stringResource(R.string.home_group_balances_failed),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            SEButton(
                stringResource(R.string.invite_retry),
                onRetry,
                enabled = !state.isLoading && !state.loadingMoreGroups,
                style = SEButtonStyle.Text,
            )
        }
        if (state.moreGroups) {
            SEButton(
                stringResource(R.string.load_more_groups),
                onMore,
                style = SEButtonStyle.Text,
                enabled = !state.isLoading,
                loading = state.loadingMoreGroups,
            )
        }
    }
}
