package com.spliteasy.designsystem.components

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SETheme

/** The key is owned by the consumer: enum, NavKey, or any other stable value. */
data class SENavigationItem<T>(val key: T, val label: String, val icon: Painter)

@Composable
fun <T> SEBottomBar(
    items: List<SENavigationItem<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val feedback = rememberSEHapticFeedback()
    NavigationBar(modifier = modifier, containerColor = SETheme.colors.surfaceContainerLowest) {
        items.forEach { item ->
            NavigationBarItem(
                selected = selected == item.key,
                enabled = enabled,
                onClick = {
                    if (enabled && selected != item.key) {
                        feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(item.key)
                    }
                },
                icon = { SEIcon(item.icon, contentDescription = null) },
                label = { SEText(item.label, style = SETheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = SETheme.colors.primaryContainer,
                    selectedIconColor = SETheme.colors.primary,
                    selectedTextColor = SETheme.colors.primary,
                ),
            )
        }
    }
}
