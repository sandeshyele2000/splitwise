package com.spliteasy.designsystem.components

import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SETheme

data class SETabItem<T>(
    val key: T,
    val label: String,
    val enabled: Boolean = true,
)

/** Scrollable horizontal tabs with selection owned by the caller and unique item keys. */
@Composable
fun <T> SETabs(
    items: List<SETabItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (items.isEmpty()) return
    val selectedIndex = items.indexOfFirst { it.key == selected }
    require(selectedIndex >= 0) { "The selected tab must belong to items" }
    val feedback = rememberSEHapticFeedback()
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = SETheme.colors.primary,
        edgePadding = 0.dp,
        divider = {},
    ) {
        items.forEach { item ->
            val isSelected = item.key == selected
            Tab(
                selected = isSelected,
                enabled = enabled && item.enabled,
                onClick = {
                    if (!isSelected) {
                        feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(item.key)
                    }
                },
                selectedContentColor = SETheme.colors.primary,
                unselectedContentColor = SETheme.colors.onSurfaceVariant,
                text = {
                    SEText(
                        item.label,
                        style = SETheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
