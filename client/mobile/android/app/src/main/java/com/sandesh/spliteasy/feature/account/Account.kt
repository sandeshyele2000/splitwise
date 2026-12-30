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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarStage
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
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
    onViewGroups: (() -> Unit)? = null,
    onViewActivity: (() -> Unit)? = null,
    onViewFriends: (() -> Unit)? = null,
    isLoadingProfile: Boolean = false,
    avatar: @Composable (Modifier) -> Unit = {
        SEAvatar(user.avatar?.toConfig() ?: SEAvatarConfig(), it, null, RectangleShape)
    },
) {
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    SEScreen(
        title = stringResource(R.string.account_title),
        topBar = {},
        modifier = modifier,
        onRefresh = onRefresh,
        isRefreshing = isRefreshing,
        refreshEnabled = !isSigningOut,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val heroHeight =
                minOf(maxWidth, maxHeight * SETheme.appearance.avatarProfileHeightFraction)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                SEAvatarStage(
                    user.avatar?.toConfig() ?: SEAvatarConfig(),
                    modifier = Modifier.fillMaxWidth().height(heroHeight),
                    onClick = onEditAvatar,
                    enabled =
                        !isSigningOut &&
                            !isRefreshing &&
                            !isLoadingProfile &&
                            user.avatar?.supported != false,
                    avatar = avatar,
                    overlay = {
                        SEIconButton(
                            painterResource(R.drawable.ic_settings),
                            stringResource(R.string.profile_settings),
                            { settingsOpen = true },
                            modifier = Modifier.align(Alignment.TopEnd).padding(SESpacing.small),
                            enabled = !isSigningOut,
                            elevated = false,
                            outlined = false,
                            contentColor = SETheme.avatarColors.ink,
                        )
                    },
                )
                Column(
                    Modifier.fillMaxWidth().padding(SESpacing.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(SESpacing.sectionGap),
                ) {
                    ProfileIdentity(user)
                    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall)) {
                        SEText(
                            stringResource(R.string.email_label),
                            style = SETheme.typography.labelLarge,
                            color = SETheme.colors.onSurfaceVariant,
                        )
                        SEText(user.email, style = SETheme.typography.bodyMedium)
                    }
                    if (user.avatar?.supported == false) {
                        SEText(
                            stringResource(R.string.avatar_update_required),
                            style = SETheme.typography.bodySmall,
                        )
                    }
                    if (profileRefreshFailed) {
                        SEText(
                            stringResource(R.string.profile_refresh_failed),
                            color = SETheme.colors.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                    onViewFriends?.let { open ->
                        SEButton(
                            stringResource(R.string.friends_title),
                            open,
                            Modifier.fillMaxWidth(),
                            style = SEButtonStyle.Secondary,
                            elevated = false,
                        )
                    }
                    if (onViewGroups != null || onViewActivity != null) {
                        SEText(
                            stringResource(R.string.profile_shortcuts),
                            style = SETheme.typography.titleMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(SESpacing.small)) {
                            if (onViewGroups != null)
                                SEButton(
                                    stringResource(R.string.groups_title),
                                    onViewGroups,
                                    Modifier.weight(1f),
                                    style = SEButtonStyle.Secondary,
                                    color = SEButtonColor.Secondary,
                                    elevated = false,
                                    enabled = !isSigningOut,
                                )
                            if (onViewActivity != null)
                                SEButton(
                                    stringResource(R.string.history_title),
                                    onViewActivity,
                                    Modifier.weight(1f),
                                    style = SEButtonStyle.Secondary,
                                    color = SEButtonColor.Secondary,
                                    elevated = false,
                                    enabled = !isSigningOut,
                                )
                        }
                    }
                }
            }
        }
    }
    if (settingsOpen) {
        SEBottomSheet(stringResource(R.string.profile_settings), { settingsOpen = false }) {
            Column(
                Modifier.heightIn(max = SETheme.dimensions.profileSheetMaxHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SESpacing.large),
            ) {
                SEText(user.name, style = SETheme.typography.titleLarge)
                SEText(user.email, style = SETheme.typography.bodyMedium)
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
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall)) {
        SEText(
            user.name,
            modifier = Modifier.semantics { heading() },
            style = SETheme.typography.headlineMedium,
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
            SEText(
                stringResource(R.string.profile_member_since, monthAndYear),
                style = SETheme.typography.bodyMedium,
                color = SETheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountSignOut(isSigningOut: Boolean, logoutFailed: Boolean, onSignOut: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
        if (logoutFailed) {
            SEText(
                stringResource(R.string.sign_out_failed),
                color = SETheme.colors.error,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        SEButton(
            text = stringResource(if (isSigningOut) R.string.signing_out else R.string.sign_out),
            onClick = onSignOut,
            loading = isSigningOut,
            style = SEButtonStyle.Danger,
            elevated = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
