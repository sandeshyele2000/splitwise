package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spliteasy.designsystem.components.SECalendar
import com.spliteasy.designsystem.theme.SETheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SECalendarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun collapseKeepsSelectionAndWeekCanCrossYearBoundary() {
        var date by mutableStateOf(LocalDate.of(2026, 12, 31))
        var expanded by mutableStateOf(true)
        compose.setContent {
            SETheme {
                SECalendar(
                    date,
                    { date = it },
                    expanded,
                    { expanded = it },
                    Modifier.testTag("calendar"),
                )
            }
        }
        val monthHeight = compose.onNodeWithTag("calendar").fetchSemanticsNode().boundsInRoot.height
        compose.onNodeWithContentDescription("Week view").performClick()
        val weekHeight = compose.onNodeWithTag("calendar").fetchSemanticsNode().boundsInRoot.height
        assertTrue(weekHeight < monthHeight)
        compose.runOnIdle { assertEquals(LocalDate.of(2026, 12, 31), date) }
        compose.onNodeWithText("1").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(LocalDate.of(2027, 1, 1), date) }
        compose.onNodeWithContentDescription("Month view").performClick()
        compose.onNodeWithText("1").assertIsSelected()
    }

    @Test
    fun rangeDisablesDatesAndNavigationOutsideItsBounds() {
        var date by mutableStateOf(LocalDate.of(2026, 12, 10))
        compose.setContent {
            SETheme {
                SECalendar(
                    date,
                    { date = it },
                    true,
                    {},
                    minDate = LocalDate.of(2026, 12, 10),
                    maxDate = LocalDate.of(2026, 12, 12),
                )
            }
        }
        compose.onNodeWithText("9").assertIsNotEnabled()
        compose.onNodeWithText("13").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Previous month").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Next month").assertIsNotEnabled()
        compose.onNodeWithText("11").performClick().assertIsSelected()
    }
}
