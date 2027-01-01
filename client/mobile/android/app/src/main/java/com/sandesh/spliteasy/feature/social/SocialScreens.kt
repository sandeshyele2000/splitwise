package com.sandesh.spliteasy.feature.social

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.feature.ledger.userLabel
import io.github.sandeshyele2000.popkit.components.PopKitBottomSheet
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonColor
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCard
import io.github.sandeshyele2000.popkit.components.PopKitCheckbox
import io.github.sandeshyele2000.popkit.components.PopKitIconButton
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitModal
import io.github.sandeshyele2000.popkit.components.PopKitProgressIndicator
import io.github.sandeshyele2000.popkit.components.PopKitScreen
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.components.PopKitTextField
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatar
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarFraming
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarLabel
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarStage
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun displayInviteDate(value: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return runCatching {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(locale)
                .withZone(ZoneId.systemDefault())
                .format(Instant.parse(value))
        }
        .getOrDefault(value)
}

@Composable
internal fun FriendsScreen(
    state: SocialState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onMore: () -> Unit,
    onInvite: () -> Unit,
    onProfile: (Long) -> Unit,
    onPaste: () -> Unit,
    group: Long? = null,
    selected: Set<Long> = emptySet(),
    onToggle: (Long) -> Unit = {},
    onAdd: () -> Unit = {},
) {
    var query by rememberSaveable(group) { mutableStateOf("") }
    val visibleFriends = state.friends.filter { it.name.contains(query.trim(), ignoreCase = true) }
    BackHandler(enabled = group != null && state.busy) {}
    PopKitScreen(
        title = stringResource(if (group == null) R.string.friends_title else R.string.friends_add),
        onBack = onBack.takeUnless { group != null && state.busy },
        isRefreshing = state.refreshing,
        refreshEnabled = !state.busy,
        onRefresh = onRefresh,
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(PopKitTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.itemGap),
        ) {
            if (state.friends.isNotEmpty())
                item(key = "friend-search") {
                    PopKitTextField(
                        query,
                        { query = it },
                        labelText = stringResource(R.string.friends_search_label),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    PopKitText(
                        pluralStringResource(
                            R.plurals.friends_loaded_count,
                            state.friends.size,
                            visibleFriends.size,
                            state.friends.size,
                        ),
                        style = PopKitTheme.typography.bodySmall,
                        color = PopKitTheme.colors.onSurfaceVariant,
                    )
                }
            if (query.isNotBlank() && visibleFriends.isEmpty() && state.friends.isNotEmpty())
                item { PopKitText(stringResource(R.string.friends_search_empty)) }
            if (group == null)
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PopKitButton(
                            stringResource(R.string.invite_friend),
                            onInvite,
                            Modifier.weight(1f),
                            enabled = !state.busy,
                            color = PopKitButtonColor.Tertiary,
                            elevated = false,
                        )
                        PopKitButton(
                            stringResource(R.string.invite_paste_title),
                            onPaste,
                            Modifier.weight(1f),
                            style = PopKitButtonStyle.Secondary,
                            elevated = false,
                        )
                    }
                }
            if (state.busy && state.friends.isEmpty())
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        PopKitProgressIndicator()
                    }
                }
            if (state.friendsFailed || (group != null && state.failed))
                item {
                    if (state.friends.isEmpty())
                        PopKitIllustration(
                            painterResource(R.drawable.mascot_retry),
                            null,
                            Modifier.fillMaxWidth(),
                            size = PopKitTheme.dimensions.illustrationCompact,
                        )
                    PopKitText(
                        stringResource(
                            if (group != null && state.failed && state.errorCode == 409)
                                R.string.invite_group_full
                            else R.string.invite_failed
                        ),
                        color = PopKitTheme.colors.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    PopKitButton(
                        stringResource(R.string.invite_retry),
                        onRefresh,
                        enabled = !state.busy,
                        style = PopKitButtonStyle.Text,
                    )
                }
            if (
                state.friends.isEmpty() &&
                    !state.busy &&
                    !state.friendsFailed &&
                    !(group != null && state.failed)
            )
                item {
                    PopKitIllustration(
                        painterResource(R.drawable.mascot_empty_history),
                        null,
                        Modifier.fillMaxWidth(),
                        size = PopKitTheme.dimensions.illustrationCompact,
                    )

                    PopKitText(
                        stringResource(R.string.friends_empty),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            items(visibleFriends, key = { it.id }) { friend ->
                PopKitCard(
                    Modifier.fillMaxWidth(),
                    onClick = if (group == null) ({ onProfile(friend.id) }) else null,
                ) {
                    if (group == null) FriendIdentity(friend)
                    else {
                        PopKitCheckbox(
                            friend.id in selected,
                            { onToggle(friend.id) },
                            label = userLabel(friend.id, friend.name),
                            enabled = !state.busy && (friend.id in selected || selected.size < 99),
                            leadingContent = {
                                PopKitAvatar(
                                    friend.avatar?.toConfig() ?: PopKitAvatarConfig(),
                                    Modifier.size(PopKitTheme.dimensions.memberAvatar),
                                    null,
                                    shape = CircleShape,
                                    framing = PopKitAvatarFraming.Full,
                                    showBackground = false,
                                )
                            },
                        )
                    }
                }
            }
            if (group != null && selected.isNotEmpty())
                item {
                    PopKitText(
                        stringResource(R.string.friends_selected_count, selected.size),
                        style = PopKitTheme.typography.bodySmall,
                    )
                }
            if (state.more)
                item {
                    PopKitButton(
                        stringResource(R.string.friends_more),
                        onMore,
                        enabled = !state.busy,
                        style = PopKitButtonStyle.Text,
                    )
                }
            if (group != null)
                item {
                    PopKitButton(
                        stringResource(R.string.friends_add),
                        onAdd,
                        Modifier.fillMaxWidth(),
                        enabled = selected.isNotEmpty() && !state.busy,
                        loading = state.busy,
                    )
                }
        }
    }
}

@Composable
private fun FriendIdentity(profile: PublicProfileDTO) {
    PopKitAvatarLabel(
        userLabel(profile.id, profile.name),
        profile.avatar?.toConfig() ?: PopKitAvatarConfig(),
        compact = true,
    )
}

@Composable
internal fun MemberProfileScreen(
    state: ProfileState,
    viewer: Long,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAddFriend: () -> Unit = {},
    onRemoveFriend: () -> Unit = {},
    onOpenGroup: ((Long) -> Unit)? = null,
) {
    var confirmingRemoval by
        rememberSaveable(state.profile?.id, state.profile?.isFriend) { mutableStateOf(false) }
    var managing by
        rememberSaveable(state.profile?.id, state.profile?.isFriend) { mutableStateOf(false) }
    if (managing && state.profile?.isFriend == true) {
        PopKitBottomSheet(stringResource(R.string.friend_manage), { managing = false }) {
            PopKitButton(
                stringResource(R.string.friend_remove),
                {
                    managing = false
                    confirmingRemoval = true
                },
                color = PopKitButtonColor.Danger,
                style = PopKitButtonStyle.Secondary,
                enabled = !state.busy && !state.removingFriend,
            )
        }
    }
    BackHandler(enabled = state.removingFriend) {}
    if (confirmingRemoval && state.profile?.isFriend == true) {
        PopKitModal(
            stringResource(R.string.friend_remove_title),
            { confirmingRemoval = false },
            actions = {
                PopKitButton(
                    stringResource(R.string.ledger_cancel),
                    { confirmingRemoval = false },
                    style = PopKitButtonStyle.Text,
                )
                PopKitButton(
                    stringResource(R.string.friend_remove),
                    {
                        confirmingRemoval = false
                        onRemoveFriend()
                    },
                    color = PopKitButtonColor.Danger,
                )
            },
        ) {
            PopKitText(stringResource(R.string.friend_remove_body, state.profile.name))
        }
    }
    PopKitScreen(
        title = stringResource(R.string.member_profile),
        actions = {
            if (state.profile?.isFriend == true)
                PopKitIconButton(
                    painterResource(R.drawable.ic_settings),
                    stringResource(R.string.friend_manage),
                    { managing = true },
                    enabled = !state.busy && !state.removingFriend,
                    elevated = false,
                    outlined = false,
                )
        },
        onBack = onBack.takeUnless { state.removingFriend },
        onRefresh = onRefresh,
        isRefreshing = state.refreshing,
        refreshEnabled = !state.busy && !state.addingFriend && !state.removingFriend,
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.large),
        ) {
            if (state.busy && state.profile == null)
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        PopKitProgressIndicator()
                    }
                }
            if (state.removingFriend)
                item {
                    Row(
                        Modifier.padding(PopKitTheme.spacing.screenPadding),
                        horizontalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PopKitProgressIndicator()
                        PopKitText(stringResource(R.string.friend_removing))
                    }
                }
            state.profile?.let { profile ->
                item {
                    PopKitAvatarStage(
                        profile.avatar?.toConfig() ?: PopKitAvatarConfig(),
                        Modifier.fillMaxWidth().height(PopKitTheme.dimensions.profileHeader),
                        framing = PopKitAvatarFraming.Full,
                    )
                }
                item {
                    Column(
                        Modifier.padding(horizontal = PopKitTheme.spacing.screenPadding),
                        verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.medium),
                    ) {
                        PopKitText(
                            if (profile.id == viewer) stringResource(R.string.group_you)
                            else profile.name,
                            style = PopKitTheme.typography.headlineSmall,
                        )
                        PopKitText(
                            stringResource(
                                R.string.profile_joined_date,
                                displayInviteDate(profile.createdAt),
                            ),
                            style = PopKitTheme.typography.bodySmall,
                        )
                        if (profile.isFriend) {
                            if (state.removeFriendFailed)
                                PopKitText(
                                    stringResource(R.string.friend_remove_failed),
                                    color = PopKitTheme.colors.error,
                                )
                            PopKitText(
                                stringResource(R.string.friend_connected),
                                color = PopKitTheme.colors.tertiary,
                            )
                        } else if (profile.id != viewer) {
                            PopKitButton(
                                stringResource(R.string.friend_add),
                                onAddFriend,
                                color = PopKitButtonColor.Tertiary,
                                enabled = !state.busy && !state.addingFriend,
                                loading = state.addingFriend,
                            )
                            if (state.addFriendFailed)
                                PopKitText(
                                    stringResource(R.string.friend_add_failed),
                                    color = PopKitTheme.colors.error,
                                )
                        }
                    }
                }
            }
            state.profile?.sharedGroups?.let { groups ->
                item {
                    PopKitText(
                        stringResource(R.string.shared_groups_title),
                        Modifier.padding(horizontal = PopKitTheme.spacing.screenPadding),
                        style = PopKitTheme.typography.titleMedium,
                    )
                }
                if (groups.isEmpty())
                    item {
                        PopKitText(
                            stringResource(R.string.shared_groups_empty),
                            Modifier.padding(horizontal = PopKitTheme.spacing.screenPadding),
                        )
                    }
                items(groups, key = { "shared-${it.id}" }) { group ->
                    PopKitCard(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = PopKitTheme.spacing.screenPadding),
                        onClick = onOpenGroup?.let { open -> { open(group.id) } },
                    ) {
                        PopKitText(group.name, style = PopKitTheme.typography.titleSmall)
                        PopKitText(group.currency, style = PopKitTheme.typography.bodySmall)
                    }
                }
                if (state.profile.sharedGroupsMore)
                    item {
                        PopKitText(
                            stringResource(R.string.shared_groups_more),
                            Modifier.padding(PopKitTheme.spacing.screenPadding),
                        )
                    }
            }
            if (state.failed)
                item {
                    Column(Modifier.padding(PopKitTheme.spacing.screenPadding)) {
                        if (state.profile == null)
                            PopKitIllustration(
                                painterResource(R.drawable.mascot_retry),
                                null,
                                Modifier.fillMaxWidth(),
                                size = PopKitTheme.dimensions.illustrationCompact,
                            )
                        PopKitText(
                            stringResource(R.string.profile_access_failed),
                            color = PopKitTheme.colors.error,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                        PopKitButton(
                            stringResource(R.string.invite_retry),
                            onRefresh,
                            enabled = !state.busy,
                            style = PopKitButtonStyle.Text,
                        )
                    }
                }
        }
    }
}
