package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spliteasy.designsystem.components.SEAccordion
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEAccordionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun headerTogglesTheGroupAndChildActionsDoNotCollapseIt() {
        var expanded by mutableStateOf(false)
        var clicks = 0
        compose.setContent {
            SETheme {
                SEAccordion("History", expanded, { expanded = it }) {
                    SEButton("Record", { clicks++ })
                }
            }
        }
        compose.onNodeWithText("RECORD").assertDoesNotExist()
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("RECORD").performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
        compose.onNodeWithText("RECORD").assertExists()
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("RECORD").assertDoesNotExist()
    }

    @Test
    fun disabledHeaderCannotExpand() {
        compose.setContent {
            SETheme { SEAccordion("History", false, {}, enabled = false) { SEText("Details") } }
        }
        compose.onNodeWithText("History").assertIsNotEnabled()
        compose.onNodeWithText("Details").assertDoesNotExist()
    }
}
