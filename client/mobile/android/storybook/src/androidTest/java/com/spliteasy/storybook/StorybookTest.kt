package com.spliteasy.storybook

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class StorybookTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun searchPreviewAndControlsPersistThroughRotation() {
        compose.onNodeWithContentDescription("Search components").performTextInput("SEButton")
        compose
            .onNode(
                hasText("SEButton") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            )
            .performClick()
        compose.onNodeWithText("Controls").performClick()
        compose.onNodeWithText("Loading").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithText("Make something delightful.", ignoreCase = true).assertIsNotEnabled()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Make something delightful.", ignoreCase = true).assertIsNotEnabled()
    }

    @Test
    fun interactionInPreviewUpdatesControlSheet() {
        compose.onNodeWithContentDescription("Search components").performTextInput("SECheckbox")
        compose
            .onNode(
                hasText("SECheckbox") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            )
            .performClick()
        compose
            .onNodeWithText("Make something delightful.", ignoreCase = true)
            .performClick()
            .assertIsOn()
        compose.onNodeWithText("Controls").performClick()
        compose.onNodeWithText("Checked").performScrollTo().assertIsOn()
    }

    @Test
    fun selectInControlsOpensItsOwnSheetAndReturnsToControls() {
        compose.onNodeWithContentDescription("Search components").performTextInput("SEButton")
        compose
            .onNode(
                hasText("SEButton") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            )
            .performClick()
        compose.onNodeWithText("Controls").performClick()
        compose.onNodeWithContentDescription("Variant").performScrollTo().performClick()
        compose.onNodeWithText("Secondary").performClick()
        compose.onNodeWithText("Secondary", substring = true).assertExists()
        compose.onNodeWithText("Loading").performScrollTo().assertExists()
    }
}
