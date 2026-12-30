package com.spliteasy.designsystem

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import com.spliteasy.designsystem.components.avatar.SEAvatarAccessory
import com.spliteasy.designsystem.components.avatar.SEAvatarBody
import com.spliteasy.designsystem.components.avatar.SEAvatarBuilder
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarExpression
import com.spliteasy.designsystem.components.avatar.SEAvatarEyeColor
import com.spliteasy.designsystem.components.avatar.SEAvatarHair
import com.spliteasy.designsystem.components.avatar.SEAvatarOutfit
import com.spliteasy.designsystem.components.avatar.SEAvatarSkin
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEAvatarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun choicesUpdateTheDraftAndSurviveRecreation() {
        var latest = SEAvatarConfig()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            var config by
                rememberSaveable(stateSaver = SEAvatarConfig.Saver) {
                    mutableStateOf(SEAvatarConfig())
                }
            SETheme {
                SEAvatarBuilder(
                    config,
                    {
                        config = it
                        latest = it
                    },
                    Modifier.fillMaxSize(),
                )
            }
        }
        compose.onNodeWithContentDescription("Tan").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Hair").performClick()
        compose.onNodeWithText("Hair color").performClick()
        compose.onNodeWithContentDescription("Hex color").performTextReplacement("#7B3FC4")
        compose.onNodeWithContentDescription("Close").performClick()
        compose
            .onNodeWithTag("se_avatar_options")
            .performScrollToNode(hasContentDescription("Curls"))
        compose
            .onNodeWithContentDescription("Curls")
            .performScrollTo()
            .performClick()
            .assertIsSelected()
        compose.runOnIdle {
            assertEquals(SEAvatarSkin.Tan, latest.skin)
            assertEquals("#7B3FC4", latest.hairColorHex)
            assertEquals(SEAvatarHair.Curls, latest.hair)
        }
        restoration.emulateSavedInstanceStateRestore()
        compose
            .onNodeWithTag("se_avatar_options")
            .performScrollToNode(hasContentDescription("Curls"))
        compose.onNodeWithContentDescription("Curls").performScrollTo().assertIsSelected()
        compose.onNodeWithContentDescription("Body").performClick()
        compose.onNodeWithContentDescription("Tan").assertIsSelected()
    }

    @Test
    fun disabledBuilderKeepsCurrentSelection() {
        compose.setContent {
            SETheme {
                SEAvatarBuilder(
                    SEAvatarConfig(),
                    { error("Disabled builder changed") },
                    enabled = false,
                )
            }
        }
        compose.onNodeWithContentDescription("Tan").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Peach").assertIsSelected()
        compose.onNodeWithContentDescription("Hair").assertIsNotEnabled()
    }

    @Test
    fun darkLargeTextChoicesRemainReachable() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                var config by
                    rememberSaveable(stateSaver = SEAvatarConfig.Saver) {
                        mutableStateOf(SEAvatarConfig())
                    }
                SETheme(darkTheme = true) {
                    SEAvatarBuilder(config, { config = it }, Modifier.fillMaxSize())
                }
            }
        }
        compose.onNodeWithContentDescription("Background").performScrollTo().performClick()
        compose
            .onNodeWithContentDescription("Lilac")
            .performScrollTo()
            .performClick()
            .assertIsSelected()
    }

    @Test
    fun expandedChoicesAndFullWidthPreview() {
        var latest = SEAvatarConfig()
        compose.setContent {
            var config by
                rememberSaveable(stateSaver = SEAvatarConfig.Saver) {
                    mutableStateOf(SEAvatarConfig())
                }
            SETheme {
                SEAvatarBuilder(
                    config,
                    {
                        config = it
                        latest = it
                    },
                    Modifier.fillMaxSize().testTag("builder"),
                )
            }
        }
        val builder = compose.onNodeWithTag("builder").fetchSemanticsNode().boundsInRoot
        val preview = compose.onNodeWithTag("se_avatar_preview").fetchSemanticsNode().boundsInRoot
        assertEquals(builder.width, preview.width, 1f)
        compose.onNodeWithText("Face").assertDoesNotExist()
        compose
            .onNodeWithTag("se_avatar_options")
            .performScrollToNode(hasContentDescription("Broad"))
        compose.onNodeWithContentDescription("Broad").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Nose").assertDoesNotExist()
        compose.onNodeWithContentDescription("Expression").performScrollTo().performClick()
        compose
            .onNodeWithTag("se_avatar_options")
            .performScrollToNode(hasContentDescription("Starstruck"))
        compose.onNodeWithContentDescription("Starstruck").performClick().assertIsSelected()
        compose.onNodeWithTag("se_avatar_options").performScrollToIndex(0)
        compose
            .onNodeWithContentDescription("Blue")
            .performScrollTo()
            .performClick()
            .assertIsSelected()
        compose.onNodeWithContentDescription("Hair").performScrollTo().performClick()
        compose
            .onNodeWithTag("se_avatar_options")
            .performScrollToNode(hasContentDescription("Braids"))
        compose.onNodeWithContentDescription("Braids").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Outfit").performScrollTo().performClick()
        compose
            .onNodeWithTag("se_avatar_options")
            .performScrollToNode(hasContentDescription("Kimono"))
        compose.onNodeWithContentDescription("Kimono").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Extras").performScrollTo().performClick()
        compose
            .onNodeWithTag("se_avatar_options")
            .performScrollToNode(hasContentDescription("Sunglasses"))
        compose.onNodeWithContentDescription("Sunglasses").performClick().assertIsSelected()
        compose.runOnIdle {
            assertEquals(SEAvatarExpression.Starstruck, latest.expression)
            assertEquals(SEAvatarAccessory.Sunglasses, latest.accessory)
            assertEquals(SEAvatarEyeColor.Blue, latest.eyeColor)
            assertEquals(SEAvatarBody.Broad, latest.body)
            assertEquals(SEAvatarHair.Braids, latest.hair)
            assertEquals(SEAvatarOutfit.Kimono, latest.outfit)
        }
    }
}
