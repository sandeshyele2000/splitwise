package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.spliteasy.designsystem.components.SEColorPicker
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEColorPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun partialOrInvalidHexDoesNotChangeTheColor() {
        var color by mutableStateOf(Color.Red)
        var changes = 0
        compose.setContent {
            SETheme {
                SEColorPicker(
                    color,
                    {
                        color = it
                        changes++
                    },
                )
            }
        }
        compose.onNode(hasSetTextAction()).performTextReplacement("#12")
        compose.runOnIdle { assertEquals(0, changes) }
        compose.onNodeWithText("Enter a color such as #7B3FC4").assertExists()
        compose.onNode(hasSetTextAction()).performTextReplacement("#7B3FC4")
        compose.runOnIdle {
            assertEquals(0xFF7B3FC4.toInt(), color.toArgb())
            assertEquals(1, changes)
        }
        compose.runOnIdle { color = Color.Green }
        compose.onNode(hasSetTextAction()).assertExists()
        compose.onNodeWithText("#00FF00").assertExists()
    }

    @Test
    fun hueRemainsSelectableAtBlackAndGrey() {
        var color by mutableStateOf(Color.Black)
        compose.setContent { SETheme(darkTheme = true) { SEColorPicker(color, { color = it }) } }
        compose.onNodeWithContentDescription("Hue").performSemanticsAction(
            SemanticsActions.SetProgress
        ) {
            it(240f)
        }
        compose.onNodeWithContentDescription("Saturation").performSemanticsAction(
            SemanticsActions.SetProgress
        ) {
            it(1f)
        }
        compose.onNodeWithContentDescription("Brightness").performSemanticsAction(
            SemanticsActions.SetProgress
        ) {
            it(1f)
        }
        compose.runOnIdle { assertEquals(Color.Blue.toArgb(), color.toArgb()) }
    }

    @Test
    fun disabledPickerDisablesTypingAndSliders() {
        compose.setContent {
            SETheme {
                SEColorPicker(Color.Red, { error("Disabled picker changed") }, enabled = false)
            }
        }
        compose.onNodeWithContentDescription("Hex color").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Hue").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Saturation").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Brightness").assertIsNotEnabled()
    }
}
