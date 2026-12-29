package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SETheme

/** First three identities, followed by a count of all remaining members. */
@Composable
fun SEAvatarGroup(
    avatars: List<SEAvatarConfig>,
    description: String,
    modifier: Modifier = Modifier,
    totalCount: Int = avatars.size,
) {
    require(totalCount >= avatars.size)
    val visible = avatars.take(3)
    val remaining = totalCount - visible.size
    Row(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(-SETheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visible.forEach { config ->
            SEAvatar(
                config,
                Modifier.size(SETheme.dimensions.avatarGroup),
                contentDescription = null,
                framing = SEAvatarFraming.Head,
                showBackground = false,
            )
        }
        if (remaining > 0) {
            Box(
                Modifier.defaultMinSize(
                        minWidth = SETheme.dimensions.avatarGroup,
                        minHeight = SETheme.dimensions.avatarGroup,
                    )
                    .background(SETheme.colors.secondaryContainer, CircleShape)
                    .padding(horizontal = SETheme.spacing.extraSmall),
                contentAlignment = Alignment.Center,
            ) {
                SEText(
                    stringResource(R.string.se_avatar_group_remaining, remaining),
                    style = SETheme.typography.labelSmall,
                    color = SETheme.colors.onSecondaryContainer,
                )
            }
        }
    }
}
