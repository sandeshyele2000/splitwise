package com.spliteasy.designsystem.internal

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SEMotion
import com.spliteasy.designsystem.theme.SETheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** A shared raised face. Foundation owns clicks, keyboard activation and cancellation. */
@Composable
internal fun SEPressable(
    onClick: () -> Unit,
    enabled: Boolean,
    face: Color,
    edge: Color,
    border: Color,
    shape: Shape,
    depth: Dp,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    role: Role = Role.Button,
    shine: Boolean = false,
    highlight: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    val dimensions = SEDimensions
    val motion = SEMotion
    val interactions = remember { MutableInteractionSource() }
    var press by remember { mutableStateOf<PressInteraction.Press?>(null) }
    val pressed = press != null
    val shineEnabled = shine && enabled && motion.buttonShineMillis > 0
    val trackPress = enabled && (depth != 0.dp || shineEnabled)
    val focused by interactions.collectIsFocusedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val focusColor = SETheme.colors.primary
    val shineColor = Color.White.copy(alpha = SETheme.appearance.buttonShineAlpha)

    LaunchedEffect(interactions, trackPress, motion.minimumPressMillis) {
        press = null
        if (!trackPress) return@LaunchedEffect
        var pressedAt = 0L
        interactions.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressedAt = SystemClock.uptimeMillis()
                    press = interaction
                }
                is PressInteraction.Release -> {
                    // Press and release can arrive in one frame: keep a visible down state.
                    val elapsed = SystemClock.uptimeMillis() - pressedAt
                    delay((motion.minimumPressMillis - elapsed).coerceAtLeast(0))
                    press = null
                }
                is PressInteraction.Cancel -> press = null
            }
        }
    }

    val sweep =
        if (shineEnabled && pressed) {
            val animation = remember(press) { Animatable(0f) }
            LaunchedEffect(animation, motion.buttonShineMillis) {
                animation.animateTo(1f, tween(motion.buttonShineMillis, easing = LinearEasing))
            }
            animation
        } else null

    val displacement by
        animateDpAsState(
            targetValue = if (pressed && enabled) depth else 0.dp,
            animationSpec =
                if (pressed) snap() else tween(motion.releaseMillis, easing = motion.easing),
            label = "SE press depth",
        )

    Box(
        modifier =
            modifier
                .then(if (depth == 0.dp) Modifier.clip(shape) else Modifier)
                .drawWithCache {
                    val faceSize = Size(size.width, (size.height - depth.toPx()).coerceAtLeast(0f))
                    val outline = shape.createOutline(faceSize, layoutDirection, this)
                    val faceClip = if (shineEnabled) Path().apply { addOutline(outline) } else null
                    val glare =
                        if (shineEnabled && faceSize.minDimension > 0f) createShineGlare(faceSize)
                        else null

                    onDrawBehind {
                        val faceOffset = displacement.toPx()
                        val lipHeight = (depth - displacement).toPx()
                        if (lipHeight > 0f) {
                            // Keep the base behind the lower half of the face throughout the press.
                            clipRect(top = faceOffset + faceSize.height / 2f) {
                                translate(top = faceOffset + lipHeight) {
                                    drawOutline(outline, edge)
                                }
                            }
                        }
                        translate(top = faceOffset) {
                            drawOutline(outline, face)
                            if (highlight != Color.Transparent) {
                                val inset = dimensions.buttonRim.toPx()
                                val innerSize =
                                    Size(
                                        (faceSize.width - inset * 2).coerceAtLeast(0f),
                                        (faceSize.height - inset * 2).coerceAtLeast(0f),
                                    )
                                translate(left = inset, top = inset) {
                                    drawOutline(
                                        shape.createOutline(innerSize, layoutDirection, this),
                                        highlight,
                                        style = Stroke(dimensions.buttonRim.toPx()),
                                    )
                                }
                            }
                            val progress = sweep?.value
                            if (
                                glare != null &&
                                    faceClip != null &&
                                    progress != null &&
                                    progress > 0f &&
                                    progress < 1f
                            ) {
                                val x = (faceSize.width + glare.width) * progress - glare.width
                                clipPath(faceClip) {
                                    translate(left = x) { drawPath(glare.path, shineColor) }
                                }
                            }
                            drawOutline(
                                outline,
                                if (enabled && (focused || hovered)) focusColor else border,
                                style =
                                    Stroke(
                                        if (enabled && focused) dimensions.focusBorder.toPx()
                                        else dimensions.border.toPx()
                                    ),
                            )
                        }
                    }
                }
                .clickable(
                    interactionSource = interactions,
                    indication = null,
                    enabled = enabled,
                    role = role,
                    onClick = onClick,
                )
                .padding(bottom = depth)
                .graphicsLayer { translationY = displacement.toPx() },
        contentAlignment = contentAlignment,
    ) {
        content()
    }
}

private data class ShineGlare(val path: Path, val width: Float)

private fun createShineGlare(faceSize: Size): ShineGlare {
    val stripeWidth = faceSize.minDimension * 0.32f
    val gap = faceSize.minDimension * 0.18f
    val tilt = faceSize.minDimension * 0.50f
    val secondStripe = stripeWidth + gap
    val stripes =
        Path().apply {
            addShineStripe(0f, stripeWidth, tilt, faceSize.height)
            addShineStripe(secondStripe, stripeWidth, tilt, faceSize.height)
        }
    return ShineGlare(stripes, width = secondStripe + stripeWidth + tilt)
}

private fun Path.addShineStripe(left: Float, width: Float, tilt: Float, height: Float) {
    moveTo(left + tilt, 0f)
    lineTo(left + tilt + width, 0f)
    lineTo(left + width, height)
    lineTo(left, height)
    close()
}
