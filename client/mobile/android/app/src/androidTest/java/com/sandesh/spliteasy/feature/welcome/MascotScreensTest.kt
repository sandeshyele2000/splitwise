package com.sandesh.spliteasy.feature.welcome

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MascotScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test fun welcomeActionRemainsReachableOnSmallScreen() = welcome(dark = false, fontScale = 1f)

    @Test fun darkWelcomeRemainsUsableWithLargeText() = welcome(dark = true, fontScale = 2f)

    private fun welcome(dark: Boolean, fontScale: Float) {
        var continued = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                SETheme(darkTheme = dark) {
                    Box(Modifier.size(320.dp, 480.dp)) {
                        WelcomeScreen(onGetStarted = { continued++ })
                    }
                }
            }
        }
        compose
            .onNodeWithText(
                InstrumentationRegistry.getInstrumentation()
                    .targetContext
                    .getString(R.string.get_started)
            )
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        compose.runOnIdle { assertEquals(1, continued) }
    }
}
