package com.sandesh.spliteasy.feature.home

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun homeHasNoSpendingDashboardOrCalendar() {
        compose.setContent { SETheme { HomeScreen("Morgan", HomeUiState(), {}, {}, {}) } }
        compose.onNodeWithText("Your spending").assertDoesNotExist()
        compose.onNodeWithText("Spending calendar").assertDoesNotExist()
        compose.onNodeWithText("Your milestones").assertDoesNotExist()
    }
}
