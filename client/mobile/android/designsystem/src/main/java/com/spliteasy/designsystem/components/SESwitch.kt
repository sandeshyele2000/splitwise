package com.spliteasy.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SEMotion
import com.spliteasy.designsystem.theme.SEOpacity
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun SESwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val colors = SETheme.colors
    val dimensions = SEDimensions
    val motion = SEMotion
    val shape = SETheme.shapes.extraLarge
    val feedback = rememberSEHapticFeedback()
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val thumbOffset by
        animateDpAsState(
            targetValue = if (checked) dimensions.switchTravel else SESpacing.none,
            animationSpec = tween(motion.selectionMillis, easing = motion.easing),
            label = "SE switch thumb position",
        )
    val track by
        animateColorAsState(
            targetValue =
                when {
                    !enabled -> colors.surfaceContainerHighest
                    checked -> colors.primary
                    else -> colors.surfaceContainerHigh
                },
            animationSpec = tween(motion.selectionMillis),
            label = "SE switch track",
        )
    val trackOutline =
        when {
            enabled && focused -> colors.onSurface
            enabled && checked -> colors.primary
            else -> colors.outlineVariant
        }

    Row(
        modifier =
            modifier
                .defaultMinSize(
                    minWidth = dimensions.touchTarget,
                    minHeight = dimensions.touchTarget,
                )
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    interactionSource = interactions,
                    indication = null,
                    onValueChange = { value ->
                        feedback.performHapticFeedback(
                            if (value) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                        )
                        onCheckedChange(value)
                    },
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
    ) {
        if (label != null) {
            SEText(
                text = label,
                modifier = Modifier.weight(1f, fill = false),
                color =
                    if (enabled) colors.onSurface
                    else colors.onSurface.copy(SEOpacity.disabledContent),
            )
        }
        val inset = dimensions.switchInset
        val thumb = dimensions.switchThumb
        val lip = dimensions.switchThumbDepth
        Box(
            modifier =
                Modifier.size(
                        width = thumb + inset * 2 + dimensions.switchTravel,
                        height = thumb + inset * 2 + lip,
                    )
                    .background(track, shape)
                    .border(
                        if (focused && enabled) dimensions.focusBorder else dimensions.border,
                        trackOutline,
                        shape,
                    )
                    .padding(inset)
        ) {
            Box(
                modifier =
                    Modifier.offset(x = thumbOffset).size(width = thumb, height = thumb + lip)
            ) {
                Box(
                    Modifier.align(Alignment.BottomStart)
                        .size(thumb)
                        .background(colors.outline, shape)
                )
                Box(
                    Modifier.size(thumb)
                        .background(
                            when {
                                !enabled -> colors.surfaceContainerLow
                                checked -> colors.onPrimary
                                else -> colors.surfaceContainerLowest
                            },
                            shape,
                        )
                )
            }
        }
    }
}
