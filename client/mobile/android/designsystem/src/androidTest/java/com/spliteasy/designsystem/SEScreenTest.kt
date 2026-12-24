package com.spliteasy.designsystem

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun entryAndRecompositionNeverRefreshButPullDoes() {
        var refreshes = 0
        var title by mutableStateOf("Groups")
        compose.setContent {
            SETheme {
                SEScreen(title, onRefresh = { refreshes++ }) {
                    LazyColumn(Modifier.fillMaxSize().testTag("list")) {
                        items(30) { SEText("Row $it", Modifier.padding(SESpacing.large)) }
                    }
                }
            }
        }
        assertEquals(0, refreshes)
        compose.runOnIdle { title = "History" }
        compose.onNodeWithText("History").assertIsDisplayed()
        assertEquals(0, refreshes)
        compose.onNodeWithContentDescription("Refresh").assertDoesNotExist()
        compose.onNodeWithTag("list").performTouchInput { swipeDown() }
        compose.waitUntil(5_000) { refreshes == 1 }
    }

    @Test
    fun refreshingDisablesPull() {
        var refreshes = 0
        compose.setContent {
            SETheme {
                SEScreen("Groups", isRefreshing = true, onRefresh = { refreshes++ }) {
                    LazyColumn(Modifier.fillMaxSize().testTag("list")) {
                        items(30) { SEText("Row $it", Modifier.padding(SESpacing.large)) }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Refresh").assertDoesNotExist()
        compose.onNodeWithTag("list").performTouchInput { swipeDown() }
        compose.runOnIdle { assertEquals(0, refreshes) }
    }

    @Test
    fun topBarAndBodySlotsRemainAvailableWithoutRefresh() {
        compose.setContent {
            SETheme {
                SEScreen("Ignored", topBar = { SEText("Custom top bar") }) { SEText("Body") }
            }
        }
        compose.onNodeWithText("Custom top bar").assertIsDisplayed()
        compose.onNodeWithText("Body").assertIsDisplayed()
        compose.onNodeWithContentDescription("Refresh").assertDoesNotExist()
    }
}
