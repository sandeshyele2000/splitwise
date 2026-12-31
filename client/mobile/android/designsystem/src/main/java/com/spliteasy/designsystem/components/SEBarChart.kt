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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
    color: Color = Color.Unspecified,
    colors: List<Color> = SETheme.chartColors,
) {
    require(colors.isNotEmpty())
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SESpacing.large)) {
        items.forEachIndexed { index, item ->
            val fill = if (color == Color.Unspecified) colors[index % colors.size] else color
            val appearance = SETheme.appearance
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
                        .height(SETheme.dimensions.chartBarHeight)
                        .clip(SETheme.shapes.extraSmall)
                        .background(SETheme.colors.surfaceContainerHighest)
                ) {
                    Box(
                        Modifier.fillMaxWidth(item.fraction)
                            .height(SETheme.dimensions.chartBarHeight)
                            .clip(SETheme.shapes.extraSmall)
                            .background(fill)
                            .drawWithCache {
                                val insetY = size.height * appearance.chartShineInsetFraction
                                val insetX = minOf(insetY * 2f, size.width / 4f)
                                val shineWidth = (size.width - insetX * 2f).coerceAtLeast(0f)
                                val shineHeight = size.height * appearance.chartShineFraction
                                val radius = minOf(shineWidth, shineHeight) / 2f
                                val shine = lerp(fill, Color.White, appearance.chartShineAlpha)
                                onDrawWithContent {
                                    drawContent()
                                    if (shineWidth > 0f && shineHeight > 0f) {
                                        drawRoundRect(
                                            color = shine,
                                            topLeft = Offset(insetX, insetY),
                                            size = Size(shineWidth, shineHeight),
                                            cornerRadius = CornerRadius(radius, radius),
                                        )
                                    }
                                }
                            }
                    )
                }
            }
        }
    }
}
