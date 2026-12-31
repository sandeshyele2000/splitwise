package com.spliteasy.designsystem.components.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SETheme

/** Rectangular artwork stage shared by the editor and profile. The host sets its height. */
@Composable
fun SEAvatarStage(
    config: SEAvatarConfig,
    modifier: Modifier = Modifier.height(SETheme.dimensions.avatarPreview),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    framing: SEAvatarFraming = SEAvatarFraming.Full,
    overlay: @Composable BoxScope.() -> Unit = {},
    avatar: @Composable (Modifier) -> Unit = {
        SEAvatar(config, it, null, RectangleShape, framing = framing, showBackground = false)
    },
) {
    val description =
        stringResource(if (onClick == null) R.string.se_avatar_preview else R.string.se_avatar_edit)
    val feedback = rememberSEHapticFeedback()
    val click =
        if (onClick == null) Modifier
        else
            Modifier.clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(R.string.se_avatar_edit),
                onClick = {
                    feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onClick()
                },
            )
    Box(
        modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(SETheme.avatarColors.background.getValue(config.background))
            .then(click)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val scale = SETheme.appearance.avatarStageScale
        avatar(
            Modifier.fillMaxHeight()
                .aspectRatio(
                    if (framing == SEAvatarFraming.Full) SEAvatarArtwork.AspectRatio else 1f
                )
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    transformOrigin = TransformOrigin(.5f, 1f),
                )
        )
        overlay()
    }
}
