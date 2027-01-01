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
import androidx.compose.ui.platform.LocalConfiguration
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
import com.sandesh.spliteasy.core.money.formatMoney
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.feature.guidance.FirstUseGuide
import com.sandesh.spliteasy.feature.guidance.FirstUseTip
import com.sandesh.spliteasy.feature.ledger.userLabel
import com.sandesh.spliteasy.ui.theme.SplitEasyFinanceColors
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonColor
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCard
import io.github.sandeshyele2000.popkit.components.PopKitIcon
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitProgressIndicator
import io.github.sandeshyele2000.popkit.components.PopKitScreen
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.components.PopKitTextField
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarGroup
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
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
    PopKitScreen(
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
            val available = maxWidth - PopKitSpacing.screenPadding * 2 - PopKitSpacing.itemGap
            val columns =
                if (
                    available / 2 / LocalDensity.current.fontScale >=
                        PopKitTheme.dimensions.groupCardMinimumWidth
                )
                    2
                else 1
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = PopKitSpacing.screenPadding,
                        top = PopKitSpacing.screenPadding,
                        end = PopKitSpacing.screenPadding,
                        bottom =
                            if (floatingActionButton == null) PopKitSpacing.screenPadding
                            else PopKitTheme.dimensions.floatingActionsInset,
                    ),
                verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
                horizontalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
            ) {
                onJoinInvite?.let { open ->
                    item(key = "join-invite", span = { GridItemSpan(maxLineSpan) }) {
                        PopKitButton(
                            stringResource(R.string.invite_paste_title),
                            open,
                            Modifier.fillMaxWidth(),
                            style = PopKitButtonStyle.Primary,
                            elevated = false,
                            shine = true,
                            color = PopKitButtonColor.Tertiary,
                        )
                    }
                }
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
                                state.hasError && state.groups.isEmpty() && !state.isLoading
                        )
                    }
                }
                if (state.isLoading && !state.isRefreshing && state.groups.isEmpty()) {
                    item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PopKitProgressIndicator()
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
            }
        }
    }
}

@Composable
private fun GroupsFilter(query: String, count: Int, onQueryChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small)) {
        PopKitTextField(
            query,
            onQueryChange,
            labelText = stringResource(R.string.groups_filter_label),
            singleLine = true,
            leadingIcon = {
                PopKitIcon(painterResource(R.drawable.ic_search), contentDescription = null)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        PopKitText(
            stringResource(R.string.groups_loaded_count, count),
            style = PopKitTheme.typography.labelMedium,
            color = PopKitTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun GroupsLoadStatus(showIllustration: Boolean) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small),
    ) {
        if (showIllustration) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_retry),
                null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        PopKitText(
            stringResource(R.string.groups_pull_to_refresh),
            color = PopKitTheme.colors.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GroupsNoMatches() {
    PopKitIllustration(
        painterResource(R.drawable.mascot_empty_groups),
        null,
        Modifier.fillMaxWidth(),
        size = PopKitTheme.dimensions.illustrationCompact,
    )
    PopKitText(
        stringResource(R.string.groups_filter_empty),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun GroupsEmpty() {
    PopKitCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(PopKitSpacing.small),
            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_empty_groups),
                contentDescription = null,
            )
            PopKitText(
                stringResource(R.string.groups_empty_title),
                style = PopKitTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            PopKitText(
                stringResource(R.string.groups_empty),
                color = PopKitTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GroupCard(group: GroupDTO, onClick: (() -> Unit)?) {
    PopKitCard(Modifier.fillMaxWidth(), onClick = onClick) {
        GroupArtwork(
            group.name,
            Modifier.fillMaxWidth().height(PopKitTheme.dimensions.groupCoverCompact),
        )
        PopKitText(
            group.name,
            style = PopKitTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        PopKitText(
            group.currency,
            style = PopKitTheme.typography.labelMedium,
            color = PopKitTheme.colors.onSurfaceVariant,
        )
        val locale = LocalConfiguration.current.locales[0]
        val owed = group.owed?.toBigIntegerOrNull()?.takeIf { it.signum() >= 0 }?.toBigDecimal()
        val receivable =
            group.receivable?.toBigIntegerOrNull()?.takeIf { it.signum() >= 0 }?.toBigDecimal()
        if (owed != null && receivable != null) {
            if (owed.signum() > 0)
                PopKitText(
                    stringResource(
                        R.string.groups_you_owe,
                        formatMoney(owed, group.currency, locale),
                    ),
                    color = SplitEasyFinanceColors.moneyOwed,
                )
            if (receivable.signum() > 0)
                PopKitText(
                    stringResource(
                        R.string.groups_you_receive,
                        formatMoney(receivable, group.currency, locale),
                    ),
                    color = SplitEasyFinanceColors.moneyReceivable,
                )
            if (owed.signum() == 0 && receivable.signum() == 0)
                PopKitText(
                    stringResource(R.string.groups_settled),
                    color = PopKitTheme.colors.onSurfaceVariant,
                )
        }
        GroupMemberAvatars(group)
    }
}

@Composable
private fun GroupCreatedCard(name: String, onDismiss: () -> Unit) {
    PopKitCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        PopKitText(
            stringResource(R.string.group_created, name),
            style = PopKitTheme.typography.titleMedium,
        )
        PopKitButton(
            stringResource(R.string.dismiss),
            onDismiss,
            style = PopKitButtonStyle.Text,
            elevated = false,
        )
    }
}

@Composable
private fun GroupsPagination(isLoading: Boolean, onLoadMore: () -> Unit) {
    PopKitButton(
        text = stringResource(R.string.load_more_groups),
        onClick = onLoadMore,
        loading = isLoading,
        style = PopKitButtonStyle.Text,
        elevated = false,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun GroupMemberAvatars(group: GroupDTO) {
    val count = group.memberCount ?: return
    if (count == 0) return
    val names = group.members.take(3).map { userLabel(it.userId, it.name) }.joinToString(", ")
    PopKitAvatarGroup(
        group.members.map { it.avatar?.toConfig() ?: PopKitAvatarConfig() },
        description = pluralStringResource(R.plurals.group_avatar_members, count, count, names),
        totalCount = count,
    )
}
