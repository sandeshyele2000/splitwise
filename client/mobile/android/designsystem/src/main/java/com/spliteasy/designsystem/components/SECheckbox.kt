package com.spliteasy.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SEMotion
import com.spliteasy.designsystem.theme.SEOpacity
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun SECheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val checkStroke = SEDimensions.checkStroke
    val feedback = rememberSEHapticFeedback()
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val colors = SETheme.colors
    val fill by
        animateColorAsState(
            targetValue =
                when {
                    !enabled -> colors.surfaceContainerHighest
                    checked -> colors.primary
                    else -> colors.surfaceContainerLowest
                },
            animationSpec = tween(SEMotion.selectionMillis),
            label = "SE checkbox fill",
        )
    val checkProgress by
        animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec = tween(SEMotion.selectionMillis, easing = SEMotion.easing),
            label = "SE check mark",
        )
    val checkColor =
        if (enabled) colors.onPrimary else colors.onSurface.copy(SEOpacity.disabledContent)

    Row(
        modifier =
            modifier
                .defaultMinSize(
                    minWidth = SEDimensions.touchTarget,
                    minHeight = SEDimensions.touchTarget,
                )
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    interactionSource = interactions,
                    indication = null,
                    onValueChange = { value ->
                        if (enabled) {
                            feedback.performHapticFeedback(
                                if (value) HapticFeedbackType.ToggleOn
                                else HapticFeedbackType.ToggleOff
                            )
                            onCheckedChange(value)
                        }
                    },
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
    ) {
        Box(
            modifier =
                Modifier.size(SEDimensions.checkbox)
                    .background(fill, SETheme.shapes.extraSmall)
                    .border(
                        if (focused && enabled) SEDimensions.focusBorder else SEDimensions.border,
                        if (enabled && (checked || focused)) colors.primary
                        else colors.outlineVariant,
                        SETheme.shapes.extraSmall,
                    )
                    .padding(SESpacing.extraSmall)
        ) {
            Canvas(
                modifier =
                    Modifier.matchParentSize().graphicsLayer {
                        scaleX = checkProgress
                        scaleY = checkProgress
                        alpha = checkProgress
                    }
            ) {
                // Normalized icon geometry; size and stroke are design-system tokens.
                val check =
                    Path().apply {
                        moveTo(size.width * 0.08f, size.height * 0.52f)
                        lineTo(size.width * 0.38f, size.height * 0.82f)
                        lineTo(size.width * 0.94f, size.height * 0.16f)
                    }
                drawPath(
                    path = check,
                    color = checkColor,
                    style =
                        Stroke(checkStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
        leadingContent?.invoke()
        if (label != null) {
            SEText(
                text = label,
                color =
                    if (enabled) colors.onSurface
                    else colors.onSurface.copy(SEOpacity.disabledContent),
            )
        }
    }
}
