package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

enum class SETooltipPlacement {
    Auto,
    Above,
    Below,
}

/** The popup points to its parent layout. Use [SEFTUJ] to anchor it to arbitrary content. */
@Composable
fun <T> SETooltip(
    visible: Boolean,
    items: List<T>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onFinish: () -> Unit = onDismissRequest,
    placement: SETooltipPlacement = SETooltipPlacement.Auto,
    dismissOnOutsideClick: Boolean = true,
    showPageCount: Boolean = true,
    swipeEnabled: Boolean = true,
    maxWidth: Dp = SEDimensions.tooltipMaxWidth,
    maxHeight: Dp = SEDimensions.tooltipMaxHeight,
    shape: Shape = SETheme.shapes.large,
    containerColor: Color = SETheme.colors.surfaceContainerLowest,
    borderColor: Color = SETheme.colors.outlineVariant,
    itemContent: @Composable (T) -> Unit,
) {
    if (!visible || items.isEmpty()) return
    val density = LocalDensity.current
    val margin = with(density) { SESpacing.screenPadding.roundToPx() }
    var pointer by remember { mutableStateOf<TooltipPointer?>(null) }
    val position =
        remember(placement, margin) {
            TooltipPositionProvider(placement, margin) { pointer = it }
        }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismissRequest,
        properties =
            PopupProperties(focusable = true, dismissOnClickOutside = dismissOnOutsideClick),
    ) {
        TooltipSurface(
            modifier.widthIn(max = maxWidth).heightIn(max = maxHeight),
            pointer = { pointer },
            shape = shape,
            containerColor = containerColor,
            borderColor = borderColor,
        ) {
            SECarousel(
                items = items,
                showPageCount = showPageCount,
                swipeEnabled = swipeEnabled,
                onFinish = onFinish,
            ) { item ->
                Column(Modifier.verticalScroll(rememberScrollState())) { itemContent(item) }
            }
        }
    }
}

@Composable
private fun TooltipSurface(
    modifier: Modifier,
    pointer: () -> TooltipPointer?,
    shape: Shape,
    containerColor: Color,
    borderColor: Color,
    content: @Composable () -> Unit,
) {
    val arrow = SESpacing.small
    val cornerInset = SESpacing.extraLarge
    val stroke = SEDimensions.border
    Column(
        modifier
            .drawWithCache {
                val outline = tooltipOutline(shape, pointer(), arrow.toPx(), cornerInset.toPx())
                val strokeWidth = stroke.toPx()
                onDrawBehind {
                    drawPath(outline, containerColor)
                    if (strokeWidth > 0f) {
                        clipPath(outline) {
                            drawPath(outline, borderColor, style = Stroke(strokeWidth * 2f))
                        }
                    }
                }
            }
            .padding(vertical = arrow)
            .padding(SESpacing.large)
    ) {
        content()
    }
}

private fun CacheDrawScope.tooltipOutline(
    shape: Shape,
    pointer: TooltipPointer?,
    arrow: Float,
    cornerInset: Float,
): Path {
    val arrowHeight = arrow.coerceAtMost(size.height / 2f)
    val body =
        Path().apply {
            val bodySize = Size(size.width, size.height - arrowHeight * 2f)
            addOutline(shape.createOutline(bodySize, layoutDirection, this@tooltipOutline))
            translate(Offset(0f, arrowHeight))
        }
    if (pointer == null || arrowHeight == 0f) return body

    val half = arrow.coerceAtMost(size.width / 2f)
    val inset = cornerInset.coerceIn(half, size.width / 2f)
    val center = pointer.centerX.toFloat().coerceIn(inset, size.width - inset)
    val tip = if (pointer.above) size.height else 0f
    // Overlap the body before taking the union so the pointer's base has no border.
    val base = if (pointer.above) size.height - arrowHeight * 2f else arrowHeight * 2f
    val edge = if (pointer.above) size.height - arrowHeight else arrowHeight
    val triangle =
        Path().apply {
            moveTo(center, tip)
            lineTo(center - half, edge)
            lineTo(center - half, base)
            lineTo(center + half, base)
            lineTo(center + half, edge)
            close()
        }
    return Path.combine(PathOperation.Union, body, triangle)
}

internal data class TooltipPointer(val above: Boolean, val centerX: Int)

internal class TooltipPositionProvider(
    private val placement: SETooltipPlacement,
    private val margin: Int,
    private val onPointer: (TooltipPointer) -> Unit,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val aboveSpace = anchorBounds.top - margin
        val belowSpace = windowSize.height - anchorBounds.bottom - margin
        val height = popupContentSize.height
        val above =
            when (placement) {
                SETooltipPlacement.Above -> aboveSpace >= height || aboveSpace >= belowSpace
                SETooltipPlacement.Below -> belowSpace < height && aboveSpace > belowSpace
                SETooltipPlacement.Auto -> belowSpace < height && aboveSpace > belowSpace
            }
        val width = popupContentSize.width
        val minX = margin.coerceAtMost(((windowSize.width - width) / 2).coerceAtLeast(0))
        val x =
            (anchorBounds.center.x - width / 2).coerceIn(
                minX,
                (windowSize.width - width - minX).coerceAtLeast(minX),
            )
        val minY = margin.coerceAtMost(((windowSize.height - height) / 2).coerceAtLeast(0))
        val idealY = if (above) anchorBounds.top - height else anchorBounds.bottom
        val y = idealY.coerceIn(minY, (windowSize.height - height - minY).coerceAtLeast(minY))
        onPointer(TooltipPointer(above, anchorBounds.center.x - x))
        return IntOffset(x, y)
    }
}
