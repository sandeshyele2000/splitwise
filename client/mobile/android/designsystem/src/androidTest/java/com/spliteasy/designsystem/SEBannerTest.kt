package com.spliteasy.designsystem

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.spliteasy.designsystem.components.LocalSEScreenBanner
import com.spliteasy.designsystem.components.SEBanner
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SEBannerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun bannerAppearsBetweenCustomTopBarAndContent() {
        compose.setContent {
            SETheme {
                CompositionLocalProvider(LocalSEScreenBanner provides { SEBanner("Offline") }) {
                    SEScreen("Screen", topBar = { SEText("Custom top bar") }) {
                        SEText("Content")
                    }
                }
            }
        }
        val banner = compose.onNodeWithText("Offline").assertIsDisplayed().fetchSemanticsNode()
        val top = compose.onNodeWithText("Custom top bar").fetchSemanticsNode()
        val content = compose.onNodeWithText("Content").assertIsDisplayed().fetchSemanticsNode()
        assertTrue(banner.boundsInRoot.top >= top.boundsInRoot.bottom)
        assertTrue(content.boundsInRoot.top >= banner.boundsInRoot.bottom)
    }
}
