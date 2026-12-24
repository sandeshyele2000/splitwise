package com.spliteasy.designsystem.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

/** Host-owned keys and icons; no dependency on a particular navigation framework. */
data class SENavigationItem<T>(val key: T, val label: String, val icon: Painter, val enabled: Boolean = true)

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
    Column(modifier.fillMaxWidth().background(colors.surfaceContainerLowest).navigationBarsPadding()) {
        SEDivider()
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().padding(SESpacing.small).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(SESpacing.small),
        ) {
            items.forEach { item ->
                val isSelected = selected == item.key
                val active = enabled && item.enabled
                val foreground = when {
                    !active -> colors.onSurface.copy(alpha = appearance.disabledContent)
                    isSelected -> colors.primary
                    else -> colors.onSurfaceVariant
                }
                SEPressable(
                    modifier = Modifier.weight(1f).fillMaxHeight().semantics { this.selected = isSelected },
                    onClick = {
                        if (active && !isSelected) {
                            feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(item.key)
                        }
                    },
                    enabled = active,
                    role = Role.Tab,
                    face = if (isSelected) colors.primaryContainer else Color.Transparent,
                    edge = Color.Transparent,
                    border = if (isSelected) colors.primary else Color.Transparent,
                    shape = SETheme.shapes.medium,
                    depth = SESpacing.none,
                ) {
                    Column(
                        modifier = Modifier.defaultMinSize(minHeight = SEDimensions.touchTarget)
                            .padding(horizontal = SESpacing.small, vertical = SESpacing.small),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall, Alignment.CenterVertically),
                    ) {
                        SEIcon(item.icon, contentDescription = if (showLabels) null else item.label, tint = foreground)
                        if (showLabels) SEText(item.label, color = foreground, style = SETheme.typography.labelMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
    }
}
