package com.sandesh.spliteasy.feature.welcome

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Rule
import org.junit.Test

class MascotScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test fun splashArtworkFitsSmallScreen() = welcome(dark = false, fontScale = 1f)

    @Test fun darkSplashRemainsReadableWithLargeText() = welcome(dark = true, fontScale = 2f)

    private fun welcome(dark: Boolean, fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                SplitEasyTheme(darkTheme = dark) {
                    Box(Modifier.size(320.dp, 480.dp)) {
                        LaunchSplashScreen()
                    }
                }
            }
        }
        compose
            .onNodeWithText(
                InstrumentationRegistry.getInstrumentation()
                    .targetContext
                    .getString(R.string.welcome_title)
            )
            .performScrollTo()
            .assertIsDisplayed()
        compose
            .onNodeWithText(
                InstrumentationRegistry.getInstrumentation()
                    .targetContext
                    .getString(R.string.get_started)
            )
            .assertDoesNotExist()
    }
}
