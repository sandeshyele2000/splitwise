package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
                Modifier.size(SETheme.dimensions.avatarGroup)
                    .background(SETheme.colors.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                SEText(
                    "+$remaining",
                    style = SETheme.typography.labelSmall,
                    color = SETheme.colors.onSecondaryContainer,
                )
            }
        }
    }
}
