package com.spliteasy.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.spliteasy.designsystem.components.SEBarChart
import com.spliteasy.designsystem.components.SEBarChartItem
import com.spliteasy.designsystem.theme.SEAppearanceTokens
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SEBarChartPaletteTest {
    @get:Rule val compose = createComposeRule()
    private val items = listOf("A", "B", "C").map { SEBarChartItem(it, .8f, "80%") }

    @Test
    fun defaultBarsUseTheSharedColorfulPalette() {
        var expected = emptyList<Color>()
        compose.setContent {
            SETheme(appearance = SEAppearanceTokens(chartShineAlpha = 0f)) {
                expected = SETheme.chartColors.take(3)
                SEBarChart(items)
            }
        }
        assertEquals(3, expected.distinct().size)
        items.forEachIndexed { index, item ->
            val pixels = compose.onNodeWithText(item.label).captureToImage().toPixelMap()
            assertEquals(
                expected[index].toArgb(),
                pixels[pixels.width / 4, pixels.height - 2].toArgb(),
            )
        }
    }

    @Test
    fun explicitSingleColorOverrideStillWorks() {
        var expected = Color.Unspecified
        compose.setContent {
            SETheme(appearance = SEAppearanceTokens(chartShineAlpha = 0f)) {
                expected = SETheme.colors.secondary
                SEBarChart(items, color = expected)
            }
        }
        items.forEach { item ->
            val pixels = compose.onNodeWithText(item.label).captureToImage().toPixelMap()
            assertEquals(expected.toArgb(), pixels[pixels.width / 4, pixels.height - 2].toArgb())
        }
    }

    @Test
    fun highlightIsInsetAndTheRestOfTheBarKeepsItsBaseColor() {
        var barHeight = 0
        var base = Color.Unspecified
        compose.setContent {
            SETheme {
                barHeight =
                    with(LocalDensity.current) { SETheme.dimensions.chartBarHeight.roundToPx() }
                base = SETheme.chartColors.first()
                SEBarChart(items.take(1))
            }
        }
        val pixels = compose.onNodeWithText("A").captureToImage().toPixelMap()
        val x = pixels.width / 4
        val top = pixels.height - barHeight
        val highlight = pixels[x, top + (barHeight * .35f).toInt()]
        assertTrue(highlight.luminance() > base.luminance())
        assertEquals(base.toArgb(), pixels[x, top + 1].toArgb())
        assertEquals(base.toArgb(), pixels[x, pixels.height - 2].toArgb())
    }
}
