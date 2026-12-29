package com.spliteasy.designsystem

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.SEMonthCalendar
import com.spliteasy.designsystem.theme.SETheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEMonthCalendarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun darkCalendarKeepsDayTargetsAtLargeText() {
        var selected: LocalDate? = null
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SETheme(darkTheme = true) {
                    SEMonthCalendar(YearMonth.of(2026, 12), null, emptySet(), { selected = it })
                }
            }
        }
        compose
            .onNodeWithText("19")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        compose.runOnIdle { assertEquals(LocalDate.of(2026, 12, 19), selected) }
    }

    @Test
    fun leapDayIsSelectableAndMonthChangesDropInvalidDates() {
        var month by mutableStateOf(YearMonth.of(2028, 2))
        var selected by mutableStateOf<LocalDate?>(null)
        compose.setContent {
            SETheme {
                SEMonthCalendar(
                    month,
                    selected,
                    setOf(LocalDate.of(2028, 2, 29)),
                    { selected = it },
                )
            }
        }
        compose.onNodeWithText("29").performClick()
        compose.runOnIdle {
            assertEquals(LocalDate.of(2028, 2, 29), selected)
            month = YearMonth.of(2027, 2)
        }
        compose.onNodeWithText("29").assertDoesNotExist()
        compose.onNodeWithText("28").performClick()
        compose.runOnIdle { assertEquals(LocalDate.of(2027, 2, 28), selected) }
    }
}
