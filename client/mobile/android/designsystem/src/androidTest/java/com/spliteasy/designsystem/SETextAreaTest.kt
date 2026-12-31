package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.spliteasy.designsystem.components.SETextArea
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Rule
import org.junit.Test

class SETextAreaTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun multilineCounterCountsEmojiOnceAndRetainsOverLimitText() {
        compose.setContent {
            var value by remember { mutableStateOf("") }
            SETheme { SETextArea(value, { value = it }, "Notes", maxCharacters = 4) }
        }
        compose.onNodeWithText("0/4 chars").assertExists()
        compose.onNodeWithContentDescription("Notes").performTextInput("Hi\n😀")
        compose.onNodeWithText("4/4 chars").assertExists()
        compose.onNodeWithContentDescription("Notes").performTextInput("!")
        compose.onNodeWithText("5/4 chars").assertExists()
    }

    @Test
    fun disabledAreaStillShowsItsCharacterCount() {
        compose.setContent {
            SETheme(darkTheme = true) {
                SETextArea("Notes", {}, "Notes", maxCharacters = 5000, enabled = false)
            }
        }
        compose.onNodeWithContentDescription("Notes").assertIsNotEnabled()
        compose.onNodeWithText("5/5000 chars").assertExists()
    }
}
