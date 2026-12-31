package com.spliteasy.designsystem

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.spliteasy.designsystem.components.SELineChart
import com.spliteasy.designsystem.components.SELineChartItem
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Rule
import org.junit.Test

class SELineChartTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun trendExposesExactValuesAndDateEndpoints() {
        compose.setContent {
            SETheme {
                SELineChart(
                    listOf(
                        SELineChartItem("Dec 1", .5f, "200"),
                        SELineChartItem("Dec 8", 1f, "400"),
                    ),
                    "400",
                    "0",
                )
            }
        }
        compose.onNodeWithContentDescription("Dec 1: 200; Dec 8: 400").assertExists()
        compose.onNodeWithText("Dec 1").assertExists()
        compose.onNodeWithText("Dec 8").assertExists()
        compose.onNodeWithText("0").assertExists()
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonFiniteFractionsAreRejected() {
        SELineChartItem("Invalid", Float.NaN, "0")
    }
}
