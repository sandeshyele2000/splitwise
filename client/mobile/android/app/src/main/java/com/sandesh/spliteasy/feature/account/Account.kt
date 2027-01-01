package com.sandesh.spliteasy.feature.account

import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatar
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarFraming
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarStage
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.time.Instant
import java.time.format.DateTimeParseException

@Composable
fun AccountScreen(
    user: UserDTO,
    isSigningOut: Boolean,
    isRefreshing: Boolean,
    profileRefreshFailed: Boolean,
    logoutFailed: Boolean,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onEditAvatar: (() -> Unit)? = null,
    isLoadingProfile: Boolean = false,
    friends: List<PublicProfileDTO> = emptyList(),
    friendsLoading: Boolean = false,
    friendsFailed: Boolean = false,
    onRetryFriends: () -> Unit = {},
    onOpenFriend: (Long) -> Unit = {},
    onAddFriend: () -> Unit = {},
    onViewFriends: (() -> Unit)? = null,
    avatar: @Composable (Modifier) -> Unit = {
        PopKitAvatar(
            user.avatar?.toConfig() ?: PopKitAvatarConfig(),
            it,
            null,
            RectangleShape,
            showBackground = false,
            framing = PopKitAvatarFraming.Full,
        )
    },
) {
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val canEditAvatar =
        !isSigningOut && !isRefreshing && !isLoadingProfile && user.avatar?.supported != false
    PopKitScreen(
        title = stringResource(R.string.account_title),
        topBar = {},
        modifier = modifier,
        onRefresh = onRefresh,
        isRefreshing = isRefreshing,
        refreshEnabled = !isSigningOut,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val heroHeight =
                minOf(
                    PopKitTheme.dimensions.profileHeader,
                    maxHeight * PopKitTheme.appearance.avatarProfileHeightFraction,
                )
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                PopKitAvatarStage(
                    user.avatar?.toConfig() ?: PopKitAvatarConfig(),
                    modifier = Modifier.fillMaxWidth().height(heroHeight),
                    onClick = onEditAvatar,
                    enabled = canEditAvatar,
                    avatar = avatar,
                    framing = PopKitAvatarFraming.Full,
                    overlay = {
                        Row(
                            Modifier.align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(PopKitSpacing.small),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            onEditAvatar?.let { edit ->
                                PopKitButton(
                                    stringResource(R.string.profile_edit_avatar),
                                    edit,
                                    style = PopKitButtonStyle.Secondary,
                                    color = PopKitButtonColor.Tertiary,
                                    elevated = false,
                                    enabled = canEditAvatar,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            PopKitIconButton(
                                painterResource(R.drawable.ic_settings),
                                stringResource(R.string.profile_settings),
                                { settingsOpen = true },
                                enabled = !isSigningOut,
                                elevated = false,
                                outlined = false,
                                contentColor = PopKitTheme.avatarColors.ink,
                            )
                        }
                    },
                )
                Column(
                    Modifier.fillMaxWidth().padding(PopKitSpacing.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(PopKitSpacing.sectionGap),
                ) {
                    ProfileIdentity(user)
                    if (user.avatar?.supported == false) {
                        PopKitText(
                            stringResource(R.string.avatar_update_required),
                            style = PopKitTheme.typography.bodySmall,
                        )
                    }
                    if (profileRefreshFailed) {
                        PopKitText(
                            stringResource(R.string.profile_refresh_failed),
                            color = PopKitTheme.colors.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                    AccountFriends(
                        friends,
                        friendsLoading,
                        friendsFailed,
                        onRetryFriends,
                        onOpenFriend,
                        onAddFriend,
                        onViewFriends,
                    )
                }
            }
        }
    }
    if (settingsOpen) {
        PopKitBottomSheet(stringResource(R.string.profile_settings), { settingsOpen = false }) {
            Column(
                Modifier.heightIn(max = PopKitTheme.dimensions.profileSheetMaxHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PopKitSpacing.large),
            ) {
                PopKitText(user.name, style = PopKitTheme.typography.titleLarge)
                PopKitText(user.email, style = PopKitTheme.typography.bodyMedium)
                AccountSignOut(isSigningOut, logoutFailed, onSignOut)
            }
        }
    }
}

@Composable
private fun ProfileIdentity(user: UserDTO) {
    val joinedAt =
        try {
            Instant.parse(user.createdAt).toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.extraSmall)) {
        PopKitText(user.name, style = PopKitTheme.typography.titleMedium)
        PopKitText(
            user.email,
            style = PopKitTheme.typography.bodyMedium,
            color = PopKitTheme.colors.onSurfaceVariant,
        )
        if (joinedAt != null) {
            val monthAndYear =
                DateUtils.formatDateTime(
                    LocalContext.current,
                    joinedAt,
                    DateUtils.FORMAT_SHOW_DATE or
                        DateUtils.FORMAT_NO_MONTH_DAY or
                        DateUtils.FORMAT_SHOW_YEAR or
                        DateUtils.FORMAT_UTC,
                )
            PopKitText(
                stringResource(R.string.profile_member_since, monthAndYear),
                style = PopKitTheme.typography.bodyMedium,
                color = PopKitTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountSignOut(isSigningOut: Boolean, logoutFailed: Boolean, onSignOut: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small)) {
        if (logoutFailed) {
            PopKitText(
                stringResource(R.string.sign_out_failed),
                color = PopKitTheme.colors.error,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        PopKitButton(
            text = stringResource(if (isSigningOut) R.string.signing_out else R.string.sign_out),
            onClick = onSignOut,
            loading = isSigningOut,
            style = PopKitButtonStyle.Danger,
            elevated = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
