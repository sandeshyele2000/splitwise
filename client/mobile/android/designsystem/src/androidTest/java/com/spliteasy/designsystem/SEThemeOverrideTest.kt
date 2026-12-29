package com.spliteasy.designsystem

import android.annotation.TargetApi
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.theme.SEDimensionTokens
import com.spliteasy.designsystem.theme.SESpacingTokens
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class SEThemeOverrideTest {
    @get:Rule val compose = createComposeRule()

    @Test
    @TargetApi(26)
    fun solidButtonEdgeIsDarkerInBothThemesAndWithCustomColors() {
        assumeTrue(Build.VERSION.SDK_INT >= 26)
        var dark by mutableStateOf(false)
        var style by mutableStateOf(SEButtonStyle.Primary)
        compose.setContent {
            val colors =
                if (dark) darkColorScheme(secondary = Color(0xFFFFAADD))
                else lightColorScheme(secondary = Color(0xFF178C72))
            SETheme(darkTheme = dark, colors = colors) {
                SEButton("Contrast", {}, style = style, modifier = Modifier.testTag("button"))
            }
        }
        for (isDark in listOf(false, true)) {
            for (variant in listOf(SEButtonStyle.Primary, SEButtonStyle.Danger)) {
                compose.runOnIdle {
                    dark = isDark
                    style = variant
                }
                val pixels = compose.onNodeWithTag("button").captureToImage().toPixelMap()
                // Sample above the label: the center pixel may belong to dark text.
                val face = pixels[pixels.width / 2, pixels.height / 8]
                val edge = pixels[pixels.width / 2, pixels.height - 2]
                assertTrue(
                    "$variant must have a darker edge (dark=$isDark): " +
                        "face=$face edge=$edge size=${pixels.width}x${pixels.height}",
                    edge.luminance() < face.luminance(),
                )
            }
        }
    }

    @Test
    fun tokenOverridesUpdateExistingComponentsAndSurviveNestedTheme() {
        var customized by mutableStateOf(false)
        compose.setContent {
            SETheme(
                spacing = SESpacingTokens(extraLarge = if (customized) 40.dp else 24.dp),
                dimensions = SEDimensionTokens(buttonHeight = if (customized) 72.dp else 52.dp),
            ) {
                SETheme(hapticsEnabled = false) {
                    SEButton("Resize", {}, modifier = Modifier.testTag("button"))
                }
            }
        }
        val before = compose.onNodeWithTag("button").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { customized = true }
        val after = compose.onNodeWithTag("button").fetchSemanticsNode().boundsInRoot
        assertTrue("Horizontal spacing must follow the new theme", after.width > before.width)
        assertTrue("Control height must follow the new theme", after.height > before.height)
    }
}
