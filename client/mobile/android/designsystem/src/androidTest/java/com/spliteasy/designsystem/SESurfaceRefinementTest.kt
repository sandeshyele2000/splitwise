package com.spliteasy.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.SEPlanCard
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarStage
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SESurfaceRefinementTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun planActionAndBenefitsRemainReachableAtLargeTextInDarkTheme() {
        var actions = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SETheme(darkTheme = true) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        SEPlanCard(
                            "Family",
                            listOf("Shared access", "One household"),
                            "View plan",
                            { actions++ },
                            offer = "Example offer",
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Example offer").assertExists()
        compose.onNodeWithText("One household").performScrollTo().assertExists()
        compose.onNodeWithText("View plan").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, actions) }
    }

    @Test
    fun avatarStageFillsItsRectangularCornersWithTheChosenBackground() {
        var expected = 0
        compose.setContent {
            SETheme {
                val config = SEAvatarConfig()
                expected = SETheme.avatarColors.background.getValue(config.background).toArgb()
                SEAvatarStage(config, Modifier.size(160.dp).testTag("stage"))
            }
        }
        val pixels = compose.onNodeWithTag("stage").captureToImage().toPixelMap()
        assertEquals(expected, pixels[1, 1].toArgb())
        assertEquals(expected, pixels[pixels.width - 2, 1].toArgb())
    }
}
