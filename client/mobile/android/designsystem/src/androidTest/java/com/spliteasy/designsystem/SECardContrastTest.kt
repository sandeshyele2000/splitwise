package com.spliteasy.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SEDarkColors
import com.spliteasy.designsystem.theme.SELightColors
import com.spliteasy.designsystem.theme.SETheme
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SECardContrastTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun defaultAndExplicitTextColorsRenderOnBothCardVariantsInBothThemes() {
        compose.setContent {
            Column {
                for (dark in listOf(false, true)) {
                    SETheme(darkTheme = dark) {
                        SECard { SEText("Static $dark") }
                        SECard(onClick = {}) { SEText("Clickable $dark") }
                        SECard { SEText("Explicit $dark", color = SETheme.colors.error) }
                    }
                }
            }
        }
        for (dark in listOf(false, true)) {
            val colors = if (dark) SEDarkColors else SELightColors
            assertInk("Static $dark", colors.onSurface)
            assertInk("Clickable $dark", colors.onSurface)
            assertInk("Explicit $dark", colors.error)
        }
    }

    private fun assertInk(label: String, expected: Color) {
        val pixels = compose.onNodeWithText(label).captureToImage().toPixelMap()
        val matches =
            (0 until pixels.height).any { y ->
                (0 until pixels.width).any { x ->
                    val color = pixels[x, y]
                    abs(color.red - expected.red) < 0.03f &&
                        abs(color.green - expected.green) < 0.03f &&
                        abs(color.blue - expected.blue) < 0.03f
                }
            }
        assertTrue("$label should render with its matching theme foreground", matches)
    }
}
