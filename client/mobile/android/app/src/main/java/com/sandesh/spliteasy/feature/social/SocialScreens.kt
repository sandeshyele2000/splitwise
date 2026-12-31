package com.sandesh.spliteasy.feature.social

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.feature.ledger.userLabel
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SECheckbox
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEModal
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.components.avatar.SEAvatarLabel
import com.spliteasy.designsystem.components.avatar.SEAvatarStage
import com.spliteasy.designsystem.theme.SETheme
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
    BackHandler(enabled = group != null && state.busy) {}
    SEScreen(
        title = stringResource(if (group == null) R.string.friends_title else R.string.friends_add),
        onBack = onBack.takeUnless { group != null && state.busy },
        isRefreshing = state.refreshing,
        refreshEnabled = !state.busy,
        onRefresh = onRefresh,
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(SETheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.itemGap),
        ) {
            if (group == null)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small)) {
                        SEButton(
                            stringResource(R.string.invite_friend),
                            onInvite,
                            Modifier.fillMaxWidth(),
                            enabled = !state.busy,
                        )
                        SEButton(
                            stringResource(R.string.invite_paste_title),
                            onPaste,
                            Modifier.fillMaxWidth(),
                            style = SEButtonStyle.Text,
                        )
                    }
                }
            if (state.busy && state.friends.isEmpty())
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SEProgressIndicator()
                    }
                }
            if (state.friendsFailed || (group != null && state.failed))
                item {
                    if (state.friends.isEmpty())
                        SEIllustration(
                            painterResource(R.drawable.mascot_retry),
                            null,
                            Modifier.fillMaxWidth(),
                            size = SETheme.dimensions.illustrationCompact,
                        )
                    SEText(
                        stringResource(
                            if (group != null && state.failed && state.errorCode == 409)
                                R.string.invite_group_full
                            else R.string.invite_failed
                        ),
                        color = SETheme.colors.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    SEButton(
                        stringResource(R.string.invite_retry),
                        onRefresh,
                        enabled = !state.busy,
                        style = SEButtonStyle.Text,
                    )
                }
            if (
                state.friends.isEmpty() &&
                    !state.busy &&
                    !state.friendsFailed &&
                    !(group != null && state.failed)
            )
                item {
                    SEIllustration(
                        painterResource(R.drawable.mascot_empty_history),
                        null,
                        Modifier.fillMaxWidth(),
                        size = SETheme.dimensions.illustrationCompact,
                    )

                    SEText(
                        stringResource(R.string.friends_empty),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            items(state.friends, key = { it.id }) { friend ->
                SECard(
                    Modifier.fillMaxWidth(),
                    onClick = if (group == null) ({ onProfile(friend.id) }) else null,
                ) {
                    if (group == null) FriendIdentity(friend)
                    else {
                        SECheckbox(
                            friend.id in selected,
                            { onToggle(friend.id) },
                            label = userLabel(friend.id, friend.name),
                            enabled = !state.busy && (friend.id in selected || selected.size < 99),
                            leadingContent = {
                                SEAvatar(
                                    friend.avatar?.toConfig() ?: SEAvatarConfig(),
                                    Modifier.size(SETheme.dimensions.memberAvatar),
                                    null,
                                    shape = CircleShape,
                                    framing = SEAvatarFraming.Full,
                                    showBackground = false,
                                )
                            },
                        )
                    }
                }
            }
            if (group != null && selected.isNotEmpty())
                item {
                    SEText(
                        stringResource(R.string.friends_selected_count, selected.size),
                        style = SETheme.typography.bodySmall,
                    )
                }
            if (state.more)
                item {
                    SEButton(
                        stringResource(R.string.friends_more),
                        onMore,
                        enabled = !state.busy,
                        style = SEButtonStyle.Text,
                    )
                }
            if (group != null)
                item {
                    SEButton(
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
    SEAvatarLabel(
        userLabel(profile.id, profile.name),
        profile.avatar?.toConfig() ?: SEAvatarConfig(),
        supportingText = stringResource(R.string.friend_connected),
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
) {
    var confirmingRemoval by rememberSaveable(state.profile?.id) { mutableStateOf(false) }
    BackHandler(enabled = state.removingFriend) {}
    if (confirmingRemoval && state.profile?.isFriend == true) {
        SEModal(
            stringResource(R.string.friend_remove_title),
            { confirmingRemoval = false },
            actions = {
                SEButton(
                    stringResource(R.string.ledger_cancel),
                    { confirmingRemoval = false },
                    style = SEButtonStyle.Text,
                )
                SEButton(
                    stringResource(R.string.friend_remove),
                    {
                        confirmingRemoval = false
                        onRemoveFriend()
                    },
                    color = SEButtonColor.Danger,
                )
            },
        ) {
            SEText(stringResource(R.string.friend_remove_body, state.profile.name))
        }
    }
    SEScreen(
        title = stringResource(R.string.member_profile),
        onBack = onBack.takeUnless { state.removingFriend },
        onRefresh = onRefresh,
        isRefreshing = state.refreshing,
        refreshEnabled = !state.busy && !state.addingFriend && !state.removingFriend,
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large),
        ) {
            if (state.busy && state.profile == null)
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        SEProgressIndicator()
                    }
                }
            state.profile?.let { profile ->
                item {
                    SEAvatarStage(
                        profile.avatar?.toConfig() ?: SEAvatarConfig(),
                        Modifier.fillMaxWidth().height(SETheme.dimensions.avatarPreview),
                        framing = SEAvatarFraming.Full,
                    )
                }
                item {
                    Column(
                        Modifier.padding(horizontal = SETheme.spacing.screenPadding),
                        verticalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
                    ) {
                        SEText(
                            if (profile.id == viewer) stringResource(R.string.group_you)
                            else profile.name,
                            style = SETheme.typography.headlineSmall,
                        )
                        SEText(
                            stringResource(
                                R.string.profile_joined_date,
                                displayInviteDate(profile.createdAt),
                            ),
                            style = SETheme.typography.bodySmall,
                        )
                        if (profile.isFriend) {
                            SEButton(
                                stringResource(R.string.friend_remove),
                                { confirmingRemoval = true },
                                color = SEButtonColor.Danger,
                                style = SEButtonStyle.Secondary,
                                elevated = false,
                                enabled = !state.busy && !state.removingFriend,
                                loading = state.removingFriend,
                            )
                            if (state.removeFriendFailed)
                                SEText(
                                    stringResource(R.string.friend_remove_failed),
                                    color = SETheme.colors.error,
                                )
                            SEText(
                                stringResource(R.string.friend_connected),
                                color = SETheme.colors.secondary,
                            )
                        } else if (profile.id != viewer) {
                            SEButton(
                                stringResource(R.string.friend_add),
                                onAddFriend,
                                enabled = !state.busy && !state.addingFriend,
                                loading = state.addingFriend,
                            )
                            if (state.addFriendFailed)
                                SEText(
                                    stringResource(R.string.friend_add_failed),
                                    color = SETheme.colors.error,
                                )
                        }
                    }
                }
            }
            if (state.failed)
                item {
                    Column(Modifier.padding(SETheme.spacing.screenPadding)) {
                        if (state.profile == null)
                            SEIllustration(
                                painterResource(R.drawable.mascot_retry),
                                null,
                                Modifier.fillMaxWidth(),
                                size = SETheme.dimensions.illustrationCompact,
                            )
                        SEText(
                            stringResource(R.string.profile_access_failed),
                            color = SETheme.colors.error,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                        SEButton(
                            stringResource(R.string.invite_retry),
                            onRefresh,
                            enabled = !state.busy,
                            style = SEButtonStyle.Text,
                        )
                    }
                }
        }
    }
}
