package com.spliteasy.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

/** Host-owned keys and icons; no dependency on a particular navigation framework. */
data class SENavigationItem<T>(
    val key: T,
    val label: String,
    val icon: Painter,
    val enabled: Boolean = true,
    val preserveIconColors: Boolean = false,
)

@Composable
fun <T> SEBottomBar(
    items: List<SENavigationItem<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabels: Boolean = true,
) {
    val feedback = rememberSEHapticFeedback()
    val colors = SETheme.colors
    val appearance = SETheme.appearance
    val motion = SETheme.motion
    val gap = SESpacing.small
    val indicatorShape = SETheme.shapes.small
    val selectedIndex = items.indexOfFirst { it.key == selected }
    val indicatorPosition by
        animateFloatAsState(
            targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
            animationSpec = tween(motion.bottomBarSelectionMillis, easing = motion.easing),
            label = "Bottom bar indicator",
        )
    val borderWidth = SEDimensions.border
    Column(
        modifier.fillMaxWidth().background(colors.surfaceContainerLowest).navigationBarsPadding()
    ) {
        SEDivider()
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .selectableGroup()
                    .padding(gap)
                    .height(IntrinsicSize.Min)
                    .drawBehind {
                        if (selectedIndex >= 0) {
                            val itemWidth =
                                ((size.width - gap.toPx() * (items.size - 1)) / items.size)
                                    .coerceAtLeast(0f)
                            val position =
                                if (layoutDirection == LayoutDirection.Rtl)
                                    items.lastIndex - indicatorPosition
                                else indicatorPosition
                            val strokeWidth = borderWidth.toPx()
                            val indicatorSize =
                                (minOf(itemWidth, size.height) - strokeWidth).coerceAtLeast(0f)
                            translate(
                                left =
                                    position * (itemWidth + gap.toPx()) +
                                        (itemWidth - indicatorSize) / 2,
                                top = (size.height - indicatorSize) / 2,
                            ) {
                                drawOutline(
                                    outline =
                                        indicatorShape.createOutline(
                                            Size(indicatorSize, indicatorSize),
                                            layoutDirection,
                                            this,
                                        ),
                                    color = colors.secondaryContainer,
                                )
                            }
                        }
                    },
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            items.forEach { item ->
                key(item.key) {
                    val isSelected = selected == item.key
                    val active = enabled && item.enabled
                    val foreground by
                        animateColorAsState(
                            targetValue =
                                when {
                                    !active ->
                                        colors.onSurface.copy(alpha = appearance.disabledContent)
                                    isSelected -> colors.primary
                                    else -> colors.onSurfaceVariant
                                },
                            animationSpec =
                                tween(motion.bottomBarSelectionMillis, easing = motion.easing),
                            label = "Bottom bar icon color",
                        )
                    SEPressable(
                        modifier =
                            Modifier.weight(1f).fillMaxHeight().semantics {
                                this.selected = isSelected
                            },
                        onClick = {
                            if (active && !isSelected) {
                                feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelect(item.key)
                            }
                        },
                        enabled = active,
                        role = Role.Tab,
                        face = Color.Transparent,
                        edge = Color.Transparent,
                        border = Color.Transparent,
                        shape = SETheme.shapes.medium,
                        depth = SESpacing.none,
                    ) {
                        Column(
                            modifier =
                                Modifier.defaultMinSize(minHeight = SEDimensions.navigationItem)
                                    .padding(
                                        horizontal = SESpacing.small,
                                        vertical = SESpacing.small,
                                    ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement =
                                Arrangement.spacedBy(
                                    SESpacing.extraSmall,
                                    Alignment.CenterVertically,
                                ),
                        ) {
                            SEIcon(
                                item.icon,
                                contentDescription = if (showLabels) null else item.label,
                                tint =
                                    if (item.preserveIconColors && active) Color.Unspecified
                                    else foreground,
                                size = SEDimensions.navigationIcon,
                            )
                            if (showLabels)
                                SEText(
                                    item.label,
                                    color = foreground,
                                    style = SETheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                )
                        }
                    }
                }
            }
        }
    }
}
