package com.sandesh.spliteasy.feature.groups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.feature.guidance.FirstUseGuide
import com.sandesh.spliteasy.feature.guidance.FirstUseTip
import com.sandesh.spliteasy.feature.ledger.userLabel
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarGroup
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import kotlinx.coroutines.launch

@Composable
fun GroupsScreen(
    state: GroupsUiState,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onDismissConfirmation: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGroup: ((Long) -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    onJoinInvite: (() -> Unit)? = null,
    showFirstUse: Boolean = false,
    onDismissFirstUse: () -> Unit = {},
) {
    val listState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    val normalizedQuery = query.trim()
    val visibleGroups = state.groups.filter { it.name.contains(normalizedQuery, ignoreCase = true) }
    LaunchedEffect(state.createdGroup?.id) {
        if (state.createdGroup != null) {
            query = ""
            listState.scrollToItem(0)
        }
    }
    SEScreen(
        modifier = modifier,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        refreshEnabled = !state.isLoadingMore,
        title = stringResource(R.string.groups_title),
        floatingActionButton = {
            floatingActionButton?.let { action ->
                FirstUseTip(
                    FirstUseGuide.Groups,
                    visible = showFirstUse && state.createdGroup == null,
                    onDismiss = onDismissFirstUse,
                ) {
                    action()
                }
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val available = maxWidth - SESpacing.screenPadding * 2 - SESpacing.itemGap
            val columns =
                if (
                    available / 2 / LocalDensity.current.fontScale >=
                        SETheme.dimensions.groupCardMinimumWidth
                )
                    2
                else 1
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = SESpacing.screenPadding,
                        top = SESpacing.screenPadding,
                        end = SESpacing.screenPadding,
                        bottom =
                            if (floatingActionButton == null) SESpacing.screenPadding
                            else SETheme.dimensions.floatingActionsInset,
                    ),
                verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
                horizontalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
            ) {
                if (state.groups.isNotEmpty()) {
                    item(key = "filter", span = { GridItemSpan(maxLineSpan) }) {
                        GroupsFilter(query, state.groups.size) {
                            query = it
                            scope.launch { listState.scrollToItem(0) }
                        }
                    }
                }
                state.createdGroup?.let { group ->
                    item(key = "confirmation", span = { GridItemSpan(maxLineSpan) }) {
                        GroupCreatedCard(group.name, onDismissConfirmation)
                    }
                }
                if (state.hasError || state.loadMoreFailed) {
                    item(key = "load-status", span = { GridItemSpan(maxLineSpan) }) {
                        GroupsLoadStatus(
                            showIllustration =
                                state.hasError && state.groups.isEmpty() && !state.isLoading,
                        )
                    }
                }
                if (state.isLoading && !state.isRefreshing && state.groups.isEmpty()) {
                    item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            SEProgressIndicator()
                        }
                    }
                }
                if (!state.isLoading && !state.hasError && state.groups.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { GroupsEmpty() }
                }
                if (query.isNotBlank() && visibleGroups.isEmpty() && state.groups.isNotEmpty()) {
                    item(key = "no-matches", span = { GridItemSpan(maxLineSpan) }) {
                        GroupsNoMatches()
                    }
                }
                items(visibleGroups, key = { it.id }) { group ->
                    GroupCard(group, onOpenGroup?.let { open -> { open(group.id) } })
                }
                if (
                    state.canLoadMore &&
                        !state.isLoading &&
                        !state.hasError &&
                        !state.loadMoreFailed
                ) {
                    item(key = "pagination", span = { GridItemSpan(maxLineSpan) }) {
                        GroupsPagination(
                            isLoading = state.isLoadingMore,
                            onLoadMore = onLoadMore,
                        )
                    }
                }
                onJoinInvite?.let { open ->
                    item(key = "join-invite", span = { GridItemSpan(maxLineSpan) }) {
                        SEButton(
                            stringResource(R.string.invite_paste_title),
                            open,
                            Modifier.fillMaxWidth(),
                            style = SEButtonStyle.Primary,
                            elevated = false,
                            shine = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupsFilter(query: String, count: Int, onQueryChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
        SETextField(
            query,
            onQueryChange,
            labelText = stringResource(R.string.groups_filter_label),
            singleLine = true,
            leadingIcon = {
                SEIcon(painterResource(R.drawable.ic_search), contentDescription = null)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        SEText(
            stringResource(R.string.groups_loaded_count, count),
            style = SETheme.typography.labelMedium,
            color = SETheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun GroupsLoadStatus(showIllustration: Boolean) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SESpacing.small),
    ) {
        if (showIllustration) {
            SEIllustration(
                painterResource(R.drawable.mascot_retry),
                null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SEText(
            stringResource(R.string.groups_pull_to_refresh),
            color = SETheme.colors.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GroupsNoMatches() {
    SEIllustration(
        painterResource(R.drawable.mascot_empty_groups),
        null,
        Modifier.fillMaxWidth(),
        size = SETheme.dimensions.illustrationCompact,
    )
    SEText(
        stringResource(R.string.groups_filter_empty),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun GroupsEmpty() {
    SECard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(SESpacing.small),
            verticalArrangement = Arrangement.spacedBy(SESpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SEIllustration(
                painterResource(R.drawable.mascot_empty_groups),
                contentDescription = null,
            )
            SEText(
                stringResource(R.string.groups_empty_title),
                style = SETheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            SEText(
                stringResource(R.string.groups_empty),
                color = SETheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GroupCard(group: GroupDTO, onClick: (() -> Unit)?) {
    SECard(Modifier.fillMaxWidth(), onClick = onClick) {
        GroupArtwork(
            group.name,
            Modifier.fillMaxWidth().height(SETheme.dimensions.groupCoverHeight),
        )
        SEText(
            group.name,
            style = SETheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        GroupMemberAvatars(group)
    }
}

@Composable
private fun GroupCreatedCard(name: String, onDismiss: () -> Unit) {
    SECard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        SEText(stringResource(R.string.group_created, name), style = SETheme.typography.titleMedium)
        SEButton(
            stringResource(R.string.dismiss),
            onDismiss,
            style = SEButtonStyle.Text,
            elevated = false,
        )
    }
}

@Composable
private fun GroupsPagination(isLoading: Boolean, onLoadMore: () -> Unit) {
    SEButton(
        text = stringResource(R.string.load_more_groups),
        onClick = onLoadMore,
        loading = isLoading,
        style = SEButtonStyle.Text,
        elevated = false,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun GroupMemberAvatars(group: GroupDTO) {
    val count = group.memberCount ?: return
    if (count == 0) return
    val names = group.members.take(3).map { userLabel(it.userId, it.name) }.joinToString(", ")
    SEAvatarGroup(
        group.members.map { it.avatar?.toConfig() ?: SEAvatarConfig() },
        description = pluralStringResource(R.plurals.group_avatar_members, count, count, names),
        totalCount = count,
    )
}
