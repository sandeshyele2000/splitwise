package com.spliteasy.designsystem.components

import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
    val indicatorColor = SETheme.colors.secondary
    val indicatorWidth = SETheme.dimensions.border
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = SETheme.colors.secondary,
        edgePadding = SETheme.spacing.none,
        indicator = {},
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
                modifier =
                    Modifier.drawBehind {
                        if (isSelected)
                            drawRect(
                                indicatorColor,
                                Offset(0f, size.height - indicatorWidth.toPx()),
                                Size(size.width, indicatorWidth.toPx()),
                            )
                    },
                selectedContentColor = SETheme.colors.secondary,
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

data class SEIconTabItem<T>(
    val key: T,
    val label: String,
    val painter: Painter,
    val enabled: Boolean = true,
)

/** Icon-only category tabs retain spoken labels, selected state and keyboard support. */
@Composable
fun <T> SEIconTabs(
    items: List<SEIconTabItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (items.isEmpty()) return
    val indicatorColor = SETheme.colors.secondary
    val indicatorWidth = SETheme.dimensions.border
    val index = items.indexOfFirst { it.key == selected }
    require(index >= 0)
    val feedback = rememberSEHapticFeedback()
    PrimaryScrollableTabRow(
        selectedTabIndex = index,
        modifier = modifier,
        containerColor = SETheme.colors.surfaceContainerLowest,
        contentColor = SETheme.colors.secondary,
        edgePadding = SETheme.spacing.none,
        minTabWidth = SETheme.dimensions.iconTabWidth,
        indicator = {},
        divider = { SEDivider() },
    ) {
        items.forEach { item ->
            val active = item.key == selected
            Tab(
                selected = active,
                enabled = enabled && item.enabled,
                onClick = {
                    if (!active) {
                        feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(item.key)
                    }
                },
                selectedContentColor = SETheme.colors.secondary,
                unselectedContentColor = SETheme.colors.onSurfaceVariant,
                modifier =
                    Modifier.drawBehind {
                            if (active)
                                drawRect(
                                    indicatorColor,
                                    Offset(0f, size.height - indicatorWidth.toPx()),
                                    Size(size.width, indicatorWidth.toPx()),
                                )
                        }
                        .semantics { contentDescription = item.label },
                icon = { SEIcon(item.painter, null) },
            )
        }
    }
}
