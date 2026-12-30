package com.spliteasy.designsystem.components.avatar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.semantics
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme

/** A compact identity row; names remain visible and spoken alongside decorative artwork. */
@Composable
fun SEAvatarLabel(
    name: String,
    avatar: SEAvatarConfig = SEAvatarConfig(),
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = SETheme.dimensions.touchTarget).semantics(
            mergeDescendants = true
        ) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
    ) {
        SEAvatar(
            avatar,
            Modifier.size(SETheme.dimensions.memberAvatar),
            null,
            shape = RectangleShape,
            framing = SEAvatarFraming.Full,
            showBackground = false,
        )
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.extraSmall),
        ) {
            supportingText?.let {
                SEText(
                    it,
                    style = SETheme.typography.bodySmall,
                    color = SETheme.colors.onSurfaceVariant,
                )
            }
            SEText(name, style = SETheme.typography.titleSmall)
        }
        Box(Modifier.widthIn(max = SETheme.dimensions.memberTrailingMaxWidth)) { trailing() }
    }
}
