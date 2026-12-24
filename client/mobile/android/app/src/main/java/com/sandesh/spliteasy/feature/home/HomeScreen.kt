package com.sandesh.spliteasy.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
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
) {
    SEScreen(
        title = stringResource(R.string.home_title),
        isRefreshing = state.isLoading,
        onRefresh = onRefresh,
        floatingActionButton = { floatingActionButton?.invoke() },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(SESpacing.screenPadding)
                .padding(bottom = if (floatingActionButton == null) SESpacing.none else SESpacing.huge * 3),
            verticalArrangement = Arrangement.spacedBy(SESpacing.sectionGap),
        ) {
            HomeGreeting(name, onGroups)
            RecentActivity(state, onHistory)
        }
    }
}

@Composable
private fun HomeGreeting(name: String, onGroups: () -> Unit) {
    val colors = SETheme.colors
    val shape = SETheme.shapes.large
    Column(
        Modifier.fillMaxWidth().background(colors.primaryContainer, shape).padding(SESpacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(SESpacing.large),
    ) {
        SEText(
            stringResource(R.string.home_greeting, name),
            modifier = Modifier.semantics { heading() },
            color = colors.onPrimaryContainer,
            style = SETheme.typography.headlineLarge,
        )
        SEButton(stringResource(R.string.home_view_groups), onGroups, elevated = false)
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
                    activity.expenses, stringResource(R.string.home_expenses), R.drawable.ic_receipt,
                    modifier = Modifier.weight(1f),
                )
                ActivityMetric(
                    activity.settlements, stringResource(R.string.home_settlements), R.drawable.ic_payment,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (state.hasError) {
            SEText(stringResource(R.string.home_activity_failed), color = SETheme.colors.onSurfaceVariant)
        }
        SEButton(
            stringResource(R.string.home_view_history), onHistory,
            modifier = Modifier.fillMaxWidth(),
            style = SEButtonStyle.Secondary,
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
                .padding(SESpacing.small),
        ) {
            SEIcon(painterResource(icon), contentDescription = null, tint = colors.onSecondaryContainer)
        }
        SEText(stringResource(R.string.home_metric_value, count), style = SETheme.typography.headlineLarge)
        SEText(label, color = colors.onSurfaceVariant, style = SETheme.typography.labelLarge)
    }
}
