package com.sandesh.spliteasy.feature.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun GroupsScreen(
    state: GroupsUiState,
    onRefresh: () -> Unit,
    onCreateGroup: () -> Unit,
    onLoadMore: () -> Unit,
    onDismissConfirmation: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGroup: ((Long) -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.createdGroup?.id) {
        if (state.createdGroup != null) listState.scrollToItem(0)
    }
    SEScreen(
        modifier = modifier,
        isRefreshing = state.isLoading,
        onRefresh = onRefresh,
        refreshEnabled = !state.isLoadingMore,
        title = stringResource(R.string.groups_title),
        floatingActionButton = { floatingActionButton?.invoke() },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = SESpacing.screenPadding, top = SESpacing.screenPadding, end = SESpacing.screenPadding,
                bottom = if (floatingActionButton == null) SESpacing.screenPadding else SESpacing.huge * 3,
            ),
            verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
        ) {
            item(key = "intro") {
                Column(verticalArrangement = Arrangement.spacedBy(SESpacing.large)) {
                    SEText(
                        stringResource(R.string.groups_description),
                        style = SETheme.typography.bodyLarge,
                        color = SETheme.colors.onSurfaceVariant,
                    )
                    SEButton(
                        text = stringResource(R.string.create_group),
                        onClick = onCreateGroup,
                        elevated = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            state.createdGroup?.let { group ->
                item(key = "confirmation") {
                    GroupCreatedCard(group.name, onDismissConfirmation)
                }
            }
            if (state.hasError || state.loadMoreFailed) {
                item(key = "load-status") {
                    SEText(
                        stringResource(R.string.groups_pull_to_refresh),
                        color = SETheme.colors.onSurfaceVariant,
                    )
                }
            }
            if (!state.isLoading && !state.hasError && state.groups.isEmpty()) {
                item(key = "empty") { GroupsEmpty() }
            }
            items(state.groups, key = { it.id }) { group ->
                GroupCard(group, onOpenGroup?.let { open -> { open(group.id) } })
            }
            if (state.canLoadMore && !state.isLoading && !state.hasError && !state.loadMoreFailed) {
                item(key = "pagination") {
                    GroupsPagination(
                        isLoading = state.isLoadingMore,
                        onLoadMore = onLoadMore,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupsEmpty() {
    SECard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(SESpacing.small),
            verticalArrangement = Arrangement.spacedBy(SESpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SEIcon(painterResource(R.drawable.ic_groups), contentDescription = null, tint = SETheme.colors.primary)
            SEText(stringResource(R.string.groups_empty_title), style = SETheme.typography.titleLarge)
            SEText(stringResource(R.string.groups_empty), color = SETheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun GroupCard(group: GroupDTO, onClick: (() -> Unit)?) {
    SECard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SESpacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.background(SETheme.colors.primaryContainer, SETheme.shapes.small).padding(SESpacing.medium),
                contentAlignment = Alignment.Center,
            ) {
                SEIcon(painterResource(R.drawable.ic_groups), null, tint = SETheme.colors.onPrimaryContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall)) {
                SEText(group.name, style = SETheme.typography.titleLarge)
                SEText(
                    stringResource(R.string.group_currency_selected, group.currency),
                    style = SETheme.typography.bodyMedium,
                    color = SETheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GroupCreatedCard(name: String, onDismiss: () -> Unit) {
    SECard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        SEText(stringResource(R.string.group_created, name), style = SETheme.typography.titleMedium)
        SEButton(
            stringResource(R.string.dismiss), onDismiss,
            style = SEButtonStyle.Text, elevated = false,
        )
    }
}

@Composable
private fun GroupsPagination(isLoading: Boolean, onLoadMore: () -> Unit) {
    SEButton(
        text = stringResource(R.string.load_more_groups),
        onClick = onLoadMore,
        loading = isLoading,
        style = SEButtonStyle.Secondary,
        elevated = false,
        modifier = Modifier.fillMaxWidth(),
    )
}
