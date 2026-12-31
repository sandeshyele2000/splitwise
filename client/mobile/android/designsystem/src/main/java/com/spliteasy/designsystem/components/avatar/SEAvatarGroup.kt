package com.spliteasy.designsystem.components.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme

/** Overlapping identities up to maxVisible, followed by a count of remaining members. */
@Composable
fun SEAvatarGroup(
    avatars: List<SEAvatarConfig>,
    description: String,
    modifier: Modifier = Modifier,
    totalCount: Int = avatars.size,
    framing: SEAvatarFraming = SEAvatarFraming.Full,
    size: SEAvatarSize = SEAvatarSize.Small,
    maxVisible: Int = 3,
) {
    require(totalCount >= avatars.size)
    require(maxVisible > 0)
    val visible = avatars.take(maxVisible)
    val remaining = totalCount - visible.size
    val diameter = size.dimension
    Row(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(-diameter / 4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visible.forEach { config ->
            SEAvatar(
                config,
                Modifier.size(diameter)
                    .background(SETheme.colors.secondaryContainer, CircleShape)
                    .border(
                        SETheme.dimensions.avatarGroupBorder,
                        SETheme.colors.surfaceContainerLowest,
                        CircleShape,
                    ),
                contentDescription = null,
                shape = CircleShape,
                framing = framing,
                showBackground = true,
            )
        }
        if (remaining > 0) {
            Box(
                Modifier.defaultMinSize(
                        minWidth = diameter,
                        minHeight = diameter,
                    )
                    .background(SETheme.colors.secondaryContainer, CircleShape)
                    .border(
                        SETheme.dimensions.avatarGroupBorder,
                        SETheme.colors.surfaceContainerLowest,
                        CircleShape,
                    )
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
