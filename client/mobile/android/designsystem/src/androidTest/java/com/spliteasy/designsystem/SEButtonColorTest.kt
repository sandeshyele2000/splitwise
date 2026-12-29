package com.spliteasy.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.theme.SEDarkColors
import com.spliteasy.designsystem.theme.SELightColors
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SEButtonColorTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun colorsFollowThemeAndPreserveDangerAndLoadingStates() {
        var dark by mutableStateOf(false)
        compose.setContent {
            SETheme(darkTheme = dark) {
                Column {
                    SEButton(
                        "Blue",
                        {},
                        color = SEButtonColor.Secondary,
                        modifier = Modifier.testTag("blue"),
                    )
                    SEButton(
                        "Yellow",
                        {},
                        color = SEButtonColor.Tertiary,
                        modifier = Modifier.testTag("yellow"),
                    )
                    SEButton(
                        "Delete",
                        {},
                        style = SEButtonStyle.Danger,
                        color = SEButtonColor.Secondary,
                        modifier = Modifier.testTag("danger"),
                    )
                    SEButton(
                        "Loading",
                        {},
                        loading = true,
                        color = SEButtonColor.Tertiary,
                        modifier = Modifier.testTag("loading"),
                    )
                }
            }
        }
        assertFace("blue", SELightColors.secondary)
        assertFace("yellow", SELightColors.tertiaryContainer)
        assertFace("danger", SELightColors.error)
        assertFace("loading", SELightColors.surfaceContainerHighest)
        compose.onNodeWithTag("loading").assertIsNotEnabled()

        compose.runOnIdle { dark = true }
        assertFace("blue", SEDarkColors.secondary)
        assertFace("yellow", SEDarkColors.tertiaryContainer)
        assertFace("danger", SEDarkColors.error)
        assertFace("loading", SEDarkColors.surfaceContainerHighest)
    }

    @Test
    fun routineLabelsAreNeutralAndDestructiveLabelsUseErrorColors() {
        var dark by mutableStateOf(false)
        compose.setContent {
            SETheme(darkTheme = dark) {
                Column(Modifier.background(SETheme.colors.surfaceContainerLowest)) {
                    SEButton(
                        "Manage",
                        {},
                        style = SEButtonStyle.Text,
                        modifier = Modifier.testTag("routine"),
                    )
                    SEButton(
                        "Choose",
                        {},
                        style = SEButtonStyle.Secondary,
                        modifier = Modifier.testTag("choice"),
                    )
                    SEButton(
                        "Explore",
                        {},
                        style = SEButtonStyle.Secondary,
                        color = SEButtonColor.Secondary,
                        modifier = Modifier.testTag("explore"),
                    )
                    SEButton(
                        "Delete",
                        {},
                        style = SEButtonStyle.Text,
                        color = SEButtonColor.Danger,
                        modifier = Modifier.testTag("delete"),
                    )
                }
            }
        }
        assertContainsColor("routine", SELightColors.onSurface)
        assertContainsColor("choice", SELightColors.onSurface)
        assertBorder("explore", SELightColors.secondary)
        assertContainsColor("delete", SELightColors.error)
        compose.runOnIdle { dark = true }
        assertContainsColor("routine", SEDarkColors.onSurface)
        assertContainsColor("choice", SEDarkColors.onSurface)
        assertBorder("explore", SEDarkColors.secondary)
        assertContainsColor("delete", SEDarkColors.error)
    }

    @Test
    fun defaultActionsAreBlueAndGreenRequiresExplicitChoice() {
        var dark by mutableStateOf(false)
        compose.setContent {
            SETheme(darkTheme = dark) {
                Column {
                    SEButton("Save", {}, modifier = Modifier.testTag("default"))
                    SEButton(
                        "Neutral",
                        {},
                        color = SEButtonColor.Neutral,
                        modifier = Modifier.testTag("neutral-fill"),
                    )
                    SEButton(
                        "Sign in",
                        {},
                        color = SEButtonColor.Primary,
                        modifier = Modifier.testTag("auth"),
                    )
                }
            }
        }
        for (isDark in listOf(false, true)) {
            compose.runOnIdle { dark = isDark }
            val colors = if (isDark) SEDarkColors else SELightColors
            assertFace("default", colors.secondary)
            assertFace("neutral-fill", colors.surfaceContainerHigh)
            assertContainsColor("neutral-fill", colors.onSurface)
            assertFace("auth", colors.primary)
        }
    }

    private fun assertBorder(tag: String, expected: Color) {
        val image = compose.onNodeWithTag(tag).captureToImage()
        val pixels = image.toPixelMap()
        assertEquals(expected.toArgb(), pixels[image.width / 2, 0].toArgb())
    }

    private fun assertContainsColor(tag: String, expected: Color) {
        val image = compose.onNodeWithTag(tag).captureToImage()
        val pixels = IntArray(image.width * image.height)
        image.readPixels(pixels)
        assertTrue(
            "$tag should contain the semantic foreground color",
            pixels.contains(expected.toArgb()),
        )
    }

    private fun assertFace(tag: String, expected: Color) {
        val image = compose.onNodeWithTag(tag).captureToImage()
        val pixels = image.toPixelMap()
        assertEquals(expected.toArgb(), pixels[image.width / 2, image.height / 4].toArgb())
    }
}
