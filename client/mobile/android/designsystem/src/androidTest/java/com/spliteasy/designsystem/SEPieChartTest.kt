package com.spliteasy.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.spliteasy.designsystem.components.SEPieChart
import com.spliteasy.designsystem.components.SEPieChartItem
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Rule
import org.junit.Test

class SEPieChartTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun legendPreservesExactValuesAtLargeTextInDarkTheme() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SETheme(darkTheme = true) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        SEPieChart(
                            listOf(
                                SEPieChartItem("Food", .75f, "$3.00 · 75%"),
                                SEPieChartItem("Transport", .25f, "$1.00 · 25%"),
                            )
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Transport").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("$1.00 · 25%").assertIsDisplayed()
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidFractionsAreRejected() {
        SEPieChartItem("Invalid", Float.NaN, "Unknown")
    }
}
