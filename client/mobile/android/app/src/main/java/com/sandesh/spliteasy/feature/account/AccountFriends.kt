package com.sandesh.spliteasy.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonColor
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCard
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitProgressIndicator
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatar
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
internal fun AccountFriends(
    friends: List<PublicProfileDTO>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onViewAll: (() -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.medium)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PopKitText(
                stringResource(R.string.friends_title),
                Modifier.weight(1f),
                style = PopKitTheme.typography.titleMedium,
            )
            onViewAll?.let { action ->
                PopKitButton(
                    stringResource(R.string.view_all),
                    action,
                    style = PopKitButtonStyle.Text,
                    color = PopKitButtonColor.Tertiary,
                )
            }
        }
        if (failed) {
            if (friends.isEmpty())
                PopKitIllustration(
                    painterResource(R.drawable.mascot_retry),
                    null,
                    Modifier.fillMaxWidth(),
                    size = PopKitTheme.dimensions.illustrationCompact,
                )

            PopKitText(
                stringResource(R.string.account_friends_failed),
                color = PopKitTheme.colors.error,
            )
            PopKitButton(
                stringResource(R.string.invite_retry),
                onRetry,
                enabled = !loading,
                style = PopKitButtonStyle.Text,
            )
        }
        if (loading && friends.isEmpty()) PopKitProgressIndicator()
        else if (!failed && friends.isEmpty()) {
            PopKitCard(Modifier.fillMaxWidth(), shape = PopKitTheme.shapes.medium) {
                PopKitIllustration(
                    painterResource(R.drawable.mascot_empty_history),
                    null,
                    Modifier.fillMaxWidth(),
                    size = PopKitTheme.dimensions.illustrationCompact,
                )

                PopKitText(
                    stringResource(R.string.account_friends_empty_title),
                    style = PopKitTheme.typography.titleMedium,
                )
                PopKitText(
                    stringResource(R.string.account_friends_empty),
                    color = PopKitTheme.colors.onSurfaceVariant,
                )
            }
        }
        if (friends.isNotEmpty())
            LazyRow(
                Modifier.testTag("account-friends"),
                horizontalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.medium),
            ) {
                items(friends.take(10), key = { it.id }) { friend ->
                    PopKitCard(
                        Modifier.width(PopKitTheme.dimensions.friendCardWidth),
                        onClick = { onOpen(friend.id) },
                        enabled = !loading,
                        shape = PopKitTheme.shapes.medium,
                        contentPadding = PaddingValues(PopKitTheme.spacing.medium),
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
                        ) {
                            PopKitAvatar(
                                friend.avatar?.toConfig() ?: PopKitAvatarConfig(),
                                contentDescription = null,
                                modifier = Modifier.size(PopKitTheme.dimensions.compactAvatar),
                            )
                            PopKitText(
                                friend.name,
                                style = PopKitTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        PopKitButton(
            stringResource(R.string.friend_add),
            onAdd,
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading,
            style = PopKitButtonStyle.Secondary,
            elevated = false,
        )
    }
}
