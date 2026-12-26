package com.sandesh.spliteasy.feature.account

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.spliteasy.designsystem.components.SEAvatar
import com.spliteasy.designsystem.components.SEAvatarConfig
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.time.Instant
import java.time.format.DateTimeParseException

private const val ProfileHeroHeightFraction = 0.30f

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
    avatar: @Composable (Modifier) -> Unit = { SEAvatar(user.avatar?.toConfig() ?: SEAvatarConfig(), it, null) },
) {
    SEScreen(
        title = stringResource(R.string.account_title),
        topBar = {},
        modifier = modifier,
        onRefresh = onRefresh,
        isRefreshing = isRefreshing,
        refreshEnabled = !isSigningOut,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            val padding = SESpacing.screenPadding
            val contentWidth = (maxWidth - padding * 2).coerceAtLeast(SESpacing.none)
            val heroHeight = minOf(viewportHeight * ProfileHeroHeightFraction, contentWidth)

            Column(
                modifier = Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(padding),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.padding(bottom = SESpacing.sectionGap),
                    verticalArrangement = Arrangement.spacedBy(SESpacing.large),
                ) {
                    ProfileHero(height = heroHeight, avatar = avatar)
                    if (onEditAvatar != null) {
                        SEButton(stringResource(R.string.avatar_edit), onEditAvatar,
                            style = SEButtonStyle.Text, elevated = false,
                            enabled = !isSigningOut && !isRefreshing && user.avatar?.supported != false,
                            modifier = Modifier.fillMaxWidth())
                    }
                    if (user.avatar?.supported == false) {
                        SEText(stringResource(R.string.avatar_update_required), style = SETheme.typography.bodySmall)
                    }
                    ProfileIdentity(user)
                    SECard(Modifier.fillMaxWidth()) {
                        SEText(
                            stringResource(R.string.email_label),
                            style = SETheme.typography.labelLarge,
                            color = SETheme.colors.onSurfaceVariant,
                        )
                        SEText(user.email, style = SETheme.typography.bodyLarge)
                    }
                    if (profileRefreshFailed) {
                        SEText(stringResource(R.string.profile_refresh_failed), color = SETheme.colors.onSurfaceVariant)
                    }
                }
                AccountSignOut(isSigningOut, logoutFailed, onSignOut)
            }
        }
    }
}

@Composable
private fun ProfileIdentity(user: UserDTO) {
    val joinedAt = try {
        Instant.parse(user.createdAt).toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall)) {
        SEText(
            user.name,
            modifier = Modifier.semantics { heading() },
            style = SETheme.typography.headlineLarge,
        )
        if (joinedAt != null) {
            val monthAndYear = DateUtils.formatDateTime(
                LocalContext.current,
                joinedAt,
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_MONTH_DAY or
                    DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_UTC,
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
            SEText(stringResource(R.string.sign_out_failed), color = SETheme.colors.error)
        }
        SEButton(
            text = stringResource(if (isSigningOut) R.string.signing_out else R.string.sign_out),
            onClick = onSignOut,
            loading = isSigningOut,
            style = SEButtonStyle.Secondary,
            elevated = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
