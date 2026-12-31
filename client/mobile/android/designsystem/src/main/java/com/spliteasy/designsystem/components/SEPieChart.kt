package com.spliteasy.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.theme.SETheme

data class SEPieChartItem(val label: String, val fraction: Float, val valueLabel: String) {
    init {
        require(fraction.isFinite() && fraction in 0f..1f)
    }
}

/** Exact values live in the legend; fractions are used only to draw the chart. */
@Composable
fun SEPieChart(
    items: List<SEPieChartItem>,
    modifier: Modifier = Modifier,
    colors: List<Color> = SETheme.chartColors,
    leadingContent: (@Composable (SEPieChartItem) -> Unit)? = null,
) {
    require(colors.isNotEmpty())
    val total = items.sumOf { it.fraction.toDouble() }
    val emptyColor = SETheme.colors.surfaceContainerHighest
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large)) {
        Canvas(
            Modifier.size(SETheme.dimensions.chartDiameter)
                .align(Alignment.CenterHorizontally)
                .clearAndSetSemantics {}
        ) {
            if (total <= 0) drawCircle(emptyColor)
            else {
                var start = -90f
                items.forEachIndexed { index, item ->
                    val sweep = (item.fraction / total * 360).toFloat()
                    if (sweep > 0)
                        drawArc(colors[index % colors.size], start, sweep, useCenter = true)
                    start += sweep
                }
            }
        }
        items.forEachIndexed { index, item ->
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.small),
            ) {
                Box(
                    Modifier.size(SETheme.dimensions.chartSwatch)
                        .background(colors[index % colors.size])
                )
                leadingContent?.invoke(item)
                SEText(item.label, Modifier.weight(1f), style = SETheme.typography.labelLarge)
                SEText(
                    item.valueLabel,
                    Modifier.weight(1f),
                    style = SETheme.typography.bodySmall,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}
