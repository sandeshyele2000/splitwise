package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

data class SEBarChartItem(val label: String, val fraction: Float, val valueLabel: String) {
    init {
        require(fraction.isFinite() && fraction in 0f..1f) {
            "Chart fractions must be between zero and one"
        }
    }
}

/** Labels and formatted values remain available to screen readers and at large text sizes. */
@Composable
fun SEBarChart(
    items: List<SEBarChartItem>,
    modifier: Modifier = Modifier,
    color: Color = SETheme.colors.secondary,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SESpacing.large)) {
        items.forEach { item ->
            Column(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(SESpacing.small),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SESpacing.small),
                ) {
                    SEText(
                        item.label,
                        modifier = Modifier.weight(1f),
                        style = SETheme.typography.labelLarge,
                    )
                    SEText(
                        item.valueLabel,
                        modifier = Modifier.weight(2f),
                        style = SETheme.typography.bodySmall,
                        textAlign = TextAlign.End,
                    )
                }
                Box(
                    Modifier.fillMaxWidth()
                        .height(12.dp)
                        .clip(SETheme.shapes.extraSmall)
                        .background(SETheme.colors.surfaceContainerHighest)
                ) {
                    Box(
                        Modifier.fillMaxWidth(item.fraction)
                            .height(12.dp)
                            .clip(SETheme.shapes.extraSmall)
                            .background(color)
                    )
                }
            }
        }
    }
}
