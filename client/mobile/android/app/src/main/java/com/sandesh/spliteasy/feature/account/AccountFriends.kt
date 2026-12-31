package com.sandesh.spliteasy.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarSize
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun AccountFriends(
    friends: List<PublicProfileDTO>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.medium)) {
        SEText(stringResource(R.string.friends_title), style = SETheme.typography.titleMedium)
        if (failed) {
            if (friends.isEmpty())
                SEIllustration(
                    painterResource(R.drawable.mascot_retry),
                    null,
                    Modifier.fillMaxWidth(),
                    size = SETheme.dimensions.illustrationCompact,
                )

            SEText(stringResource(R.string.account_friends_failed), color = SETheme.colors.error)
            SEButton(
                stringResource(R.string.invite_retry),
                onRetry,
                enabled = !loading,
                style = SEButtonStyle.Text,
            )
        }
        if (loading && friends.isEmpty()) SEProgressIndicator()
        else if (!failed && friends.isEmpty()) {
            SECard(Modifier.fillMaxWidth(), shape = SETheme.shapes.medium) {
                SEIllustration(
                    painterResource(R.drawable.mascot_empty_history),
                    null,
                    Modifier.fillMaxWidth(),
                    size = SETheme.dimensions.illustrationCompact,
                )

                SEText(
                    stringResource(R.string.account_friends_empty_title),
                    style = SETheme.typography.titleMedium,
                )
                SEText(
                    stringResource(R.string.account_friends_empty),
                    color = SETheme.colors.onSurfaceVariant,
                )
            }
        }
        if (friends.isNotEmpty())
            LazyRow(
                Modifier.testTag("account-friends"),
                horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
            ) {
                items(friends.take(10), key = { it.id }) { friend ->
                    SECard(
                        Modifier.width(SETheme.dimensions.friendCardWidth),
                        onClick = { onOpen(friend.id) },
                        enabled = !loading,
                        shape = SETheme.shapes.medium,
                        contentPadding = PaddingValues(SETheme.spacing.medium),
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small),
                        ) {
                            SEAvatar(
                                friend.avatar?.toConfig() ?: SEAvatarConfig(),
                                contentDescription = null,
                                size = SEAvatarSize.Large,
                            )
                            SEText(
                                friend.name,
                                style = SETheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        SEButton(
            stringResource(R.string.friend_add),
            onAdd,
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading,
            style = SEButtonStyle.Secondary,
            elevated = false,
        )
    }
}
