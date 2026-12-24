package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** First-use wrapper. The caller owns visibility and whether completion survives app restarts. */
@Composable
fun <T> SEFTUJ(
    visible: Boolean,
    instructions: List<T>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    placement: SETooltipPlacement = SETooltipPlacement.Auto,
    onFinish: () -> Unit = onDismissRequest,
    dismissOnOutsideClick: Boolean = true,
    tooltipModifier: Modifier = Modifier,
    showPageCount: Boolean = true,
    swipeEnabled: Boolean = true,
    instructionContent: @Composable (T) -> Unit,
    content: @Composable () -> Unit,
) {
    Box(modifier) {
        content()
        SETooltip(
            visible = visible,
            items = instructions,
            modifier = tooltipModifier,
            placement = placement,
            onDismissRequest = onDismissRequest,
            onFinish = onFinish,
            dismissOnOutsideClick = dismissOnOutsideClick,
            showPageCount = showPageCount,
            swipeEnabled = swipeEnabled,
            itemContent = instructionContent,
        )
    }
}
