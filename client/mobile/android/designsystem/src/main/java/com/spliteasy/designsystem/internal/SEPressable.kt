package com.spliteasy.designsystem.internal

import android.os.SystemClock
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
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
    content: @Composable () -> Unit,
) {
    val dimensions = SEDimensions
    val motion = SEMotion
    val interactions = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }
    val focused by interactions.collectIsFocusedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val focusColor = SETheme.colors.primary

    LaunchedEffect(interactions, enabled, motion) {
        pressed = false
        if (!enabled) return@LaunchedEffect
        var pressedAt = 0L
        interactions.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressedAt = SystemClock.uptimeMillis()
                    pressed = true
                }
                is PressInteraction.Release -> {
                    // Press and release can arrive in one frame: keep a visible down state.
                    val elapsed = SystemClock.uptimeMillis() - pressedAt
                    delay((motion.minimumPressMillis - elapsed).coerceAtLeast(0))
                    pressed = false
                }
                is PressInteraction.Cancel -> pressed = false
            }
        }
    }

    val displacement by animateDpAsState(
        targetValue = if (pressed && enabled) depth else 0.dp,
        animationSpec = if (pressed) snap() else tween(motion.releaseMillis, easing = motion.easing),
        label = "SE press depth",
    )

    Box(
        modifier = modifier
            .drawBehind {
                drawOutline(shape.createOutline(size, layoutDirection, this), edge)
                val faceSize = Size(size.width, (size.height - depth.toPx()).coerceAtLeast(0f))
                translate(top = displacement.toPx()) {
                    val outline = shape.createOutline(faceSize, layoutDirection, this)
                    drawOutline(outline, face)
                    drawOutline(
                        outline,
                        if (enabled && (focused || hovered)) focusColor else border,
                        style = Stroke(
                            if (enabled && focused) dimensions.focusBorder.toPx()
                            else dimensions.border.toPx(),
                        ),
                    )
                }
            }
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(bottom = depth)
            .graphicsLayer { translationY = displacement.toPx() },
        contentAlignment = contentAlignment,
    ) {
        content()
    }
}
