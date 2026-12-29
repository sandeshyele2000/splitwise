package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.spliteasy.designsystem.components.SETabItem
import com.spliteasy.designsystem.components.SETabs
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SETabsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun selectionFollowsHostAndIgnoresCurrentAndDisabledTabs() {
        var changes = 0
        compose.setContent {
            var selected by remember { mutableStateOf("expenses") }
            SETheme {
                SETabs(
                    items =
                        listOf(
                            SETabItem("expenses", "Expenses"),
                            SETabItem("balances", "Balances"),
                            SETabItem("settlements", "Settlements", enabled = false),
                        ),
                    selected = selected,
                    onSelect = {
                        selected = it
                        changes++
                    },
                )
            }
        }
        compose.onNodeWithText("Expenses").assertIsSelected().performClick()
        compose.runOnIdle { assertEquals(0, changes) }
        compose.onNodeWithText("Balances").performClick().assertIsSelected()
        compose.onNodeWithText("Settlements").assertIsNotEnabled().performTouchInput { click() }
        compose.runOnIdle { assertEquals(1, changes) }
        compose.onNodeWithText("Balances").assertIsSelected()
    }

    @Test
    fun overflowTabsRemainReachable() {
        compose.setContent {
            var selected by remember { mutableStateOf(0) }
            SETheme {
                SETabs(
                    items = (0..12).map { SETabItem(it, "Category $it") },
                    selected = selected,
                    onSelect = { selected = it },
                )
            }
        }
        compose.onNodeWithText("Category 12").performScrollTo().performClick().assertIsSelected()
    }
}
