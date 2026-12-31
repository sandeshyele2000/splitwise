package com.spliteasy.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.theme.SETheme

/** Fractions are relative to a zero baseline; consumers retain exact monetary amounts. */
data class SELineChartItem(val label: String, val fraction: Float, val valueLabel: String) {
    init {
        require(fraction.isFinite() && fraction in 0f..1f)
    }
}

@Composable
fun SELineChart(
    items: List<SELineChartItem>,
    maximumLabel: String,
    minimumLabel: String,
    modifier: Modifier = Modifier,
    color: Color = SETheme.colors.secondary,
) {
    if (items.isEmpty()) return
    val grid = SETheme.colors.outlineVariant
    val stroke = SETheme.dimensions.border
    val radius = SETheme.dimensions.chartPointRadius
    val description = items.joinToString("; ") { "${it.label}: ${it.valueLabel}" }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small)) {
        SEText(maximumLabel, style = SETheme.typography.bodySmall)
        Canvas(
            Modifier.fillMaxWidth()
                .height(SETheme.dimensions.chartTrendHeight)
                .clipToBounds()
                .semantics {
                    contentDescription = description
                }
        ) {
            val inset = radius.toPx() + stroke.toPx()
            val width = (size.width - inset * 2).coerceAtLeast(0f)
            val height = (size.height - inset * 2).coerceAtLeast(0f)
            repeat(3) { index ->
                val y = inset + height * index / 2
                drawLine(
                    grid,
                    Offset(inset, y),
                    Offset(inset + width, y),
                    strokeWidth = stroke.toPx(),
                )
            }
            val points = items.mapIndexed { index, item ->
                Offset(
                    if (items.size == 1) size.width / 2
                    else inset + width * index / (items.size - 1),
                    inset + height * (1f - item.fraction),
                )
            }
            val path =
                Path().apply {
                    points.forEachIndexed { index, point ->
                        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                }
            drawPath(
                path,
                color,
                style = Stroke(stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            points.forEach { drawCircle(color, radius.toPx(), it) }
        }
        SEText(minimumLabel, style = SETheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SEText(items.first().label, Modifier.weight(1f), style = SETheme.typography.bodySmall)
            if (items.size > 1)
                SEText(
                    items.last().label,
                    Modifier.weight(1f),
                    style = SETheme.typography.bodySmall,
                    textAlign = TextAlign.End,
                )
        }
    }
}
