package com.sandesh.spliteasy.feature.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SETheme

private const val AvatarHeightFraction = 0.76f
private const val ArtworkOpacity = 0.22f

@Composable
internal fun ProfileHero(height: Dp, avatar: @Composable (Modifier) -> Unit) {
    val shape = SETheme.shapes.large
    val colors = SETheme.colors
    Box(
        modifier = Modifier.fillMaxWidth().height(height)
            .clip(shape)
            .background(colors.primaryContainer)
            .border(SEDimensions.border, colors.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        HeroArtwork(Modifier.matchParentSize())
        avatar(Modifier.fillMaxHeight(AvatarHeightFraction).aspectRatio(1f).clip(CircleShape))
    }
}

@Composable
private fun HeroArtwork(modifier: Modifier) {
    val accent = SETheme.colors.primary.copy(alpha = ArtworkOpacity)
    val stroke = SEDimensions.border
    Canvas(modifier) {
        val ringRadius = size.height * 0.42f
        drawCircle(
            accent, ringRadius,
            center = Offset(size.width * 0.08f, size.height * 0.78f),
            style = Stroke(stroke.toPx()),
        )
        drawCircle(
            accent, ringRadius * 0.75f,
            center = Offset(size.width * 0.93f, size.height * 0.18f),
            style = Stroke(stroke.toPx()),
        )
        drawCircle(accent, size.height * 0.035f, Offset(size.width * 0.19f, size.height * 0.23f))
        drawCircle(accent, size.height * 0.045f, Offset(size.width * 0.84f, size.height * 0.71f))
    }
}

/** The profile's static artwork. The same hero slot can render a Rive avatar. */
@Composable
internal fun ProfileAvatarPlaceholder(modifier: Modifier) {
    val colors = SETheme.colors
    val foreground = colors.primary
    Canvas(
        modifier
            .background(colors.surfaceContainerLowest)
            .border(SEDimensions.border, colors.outlineVariant, CircleShape),
    ) {
        drawCircle(foreground, size.width * 0.15f, Offset(size.width * 0.5f, size.height * 0.34f))
        drawRoundRect(
            color = foreground,
            topLeft = Offset(size.width * 0.17f, size.height * 0.56f),
            size = Size(size.width * 0.66f, size.height * 0.56f),
            cornerRadius = CornerRadius(size.width * 0.25f),
        )
    }
}
