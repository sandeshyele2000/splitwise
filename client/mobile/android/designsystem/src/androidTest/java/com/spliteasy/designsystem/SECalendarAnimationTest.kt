package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.spliteasy.designsystem.components.SEMonthCalendar
import com.spliteasy.designsystem.theme.SELightColors
import com.spliteasy.designsystem.theme.SETheme
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SECalendarAnimationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun compactHighlightTravelsBetweenFixedDateTargets() {
        var selected by mutableStateOf(LocalDate.of(2026, 12, 10))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            SETheme(darkTheme = false) {
                SEMonthCalendar(
                    YearMonth.of(2026, 12),
                    selected,
                    emptySet(),
                    { selected = it },
                    Modifier.testTag("grid"),
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val start = highlightBounds().first
        compose.runOnIdle { selected = LocalDate.of(2026, 12, 12) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(80)
        val middle = highlightBounds().first
        compose.mainClock.advanceTimeBy(300)
        val end = highlightBounds()
        assertTrue(
            "The highlight must render between the dates during its animation",
            middle > minOf(start, end.first) && middle < maxOf(start, end.first),
        )
        val target =
            compose.onNodeWithText("12").assertIsSelected().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "The visible box should be smaller than the touch target",
            end.last - end.first + 1 < target.width,
        )
    }

    private fun highlightBounds(): IntRange {
        val pixels = compose.onNodeWithTag("grid").captureToImage().toPixelMap()
        val color = SELightColors.primary.toArgb()
        var left = pixels.width
        var right = -1
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            if (pixels[x, y].toArgb() == color) {
                left = minOf(left, x)
                right = maxOf(right, x)
            }
        }
        assertTrue("The selected date highlight should be visible", right >= left)
        return left..right
    }
}
