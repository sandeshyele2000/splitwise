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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEAvatarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun choicesUpdateTheDraftAndSurviveRecreation() {
        var latest = SEAvatarConfig()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            var config by rememberSaveable(stateSaver = SEAvatarConfig.Saver) { mutableStateOf(SEAvatarConfig()) }
            SETheme { SEAvatarBuilder(config, { config = it; latest = it }, Modifier.fillMaxSize()) }
        }
        compose.onNodeWithText("Tan").performClick().assertIsSelected()
        compose.onNodeWithText("Hair").performClick()
        compose.onNodeWithText("Hair color").performClick()
        compose.onNodeWithContentDescription("Hex color").performTextReplacement("#7B3FC4")
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithTag("se_avatar_options").performScrollToNode(hasText("Curls"))
        compose.onNodeWithText("Curls").performScrollTo().performClick().assertIsSelected()
        compose.runOnIdle {
            assertEquals(SEAvatarSkin.Tan, latest.skin)
            assertEquals("#7B3FC4", latest.hairColorHex)
            assertEquals(SEAvatarHair.Curls, latest.hair)
        }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("se_avatar_options").performScrollToNode(hasText("Curls"))
        compose.onNodeWithText("Curls").performScrollTo().assertIsSelected()
        compose.onNodeWithText("Face").performClick()
        compose.onNodeWithText("Tan").assertIsSelected()
    }

    @Test fun disabledBuilderKeepsCurrentSelection() {
        compose.setContent {
            SETheme { SEAvatarBuilder(SEAvatarConfig(), { error("Disabled builder changed") }, enabled = false) }
        }
        compose.onNodeWithText("Tan").assertIsNotEnabled()
        compose.onNodeWithText("Golden").assertIsSelected()
        compose.onNodeWithText("Hair").assertIsNotEnabled()
    }

    @Test fun darkLargeTextChoicesRemainReachable() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                var config by rememberSaveable(stateSaver = SEAvatarConfig.Saver) { mutableStateOf(SEAvatarConfig()) }
                SETheme(darkTheme = true) { SEAvatarBuilder(config, { config = it }, Modifier.fillMaxSize()) }
            }
        }
        compose.onNodeWithText("Background").performScrollTo().performClick()
        compose.onNodeWithText("Lilac").performScrollTo().performClick().assertIsSelected()
    }
    @Test fun expandedChoicesAndFullWidthPreview() {
        var latest = SEAvatarConfig()
        compose.setContent {
            var config by rememberSaveable(stateSaver = SEAvatarConfig.Saver) { mutableStateOf(SEAvatarConfig()) }
            SETheme { SEAvatarBuilder(config, { config = it; latest = it }, Modifier.fillMaxSize().testTag("builder")) }
        }
        val builder = compose.onNodeWithTag("builder").fetchSemanticsNode().boundsInRoot
        val preview = compose.onNodeWithTag("se_avatar_preview").fetchSemanticsNode().boundsInRoot
        assertEquals(builder.width, preview.width, 1f)
        compose.onNodeWithText("Nose").performScrollTo().performClick()
        compose.onNodeWithTag("se_avatar_options").performScrollToNode(hasText("Pointed"))
        compose.onNodeWithText("Pointed").performClick().assertIsSelected()
        compose.onNodeWithText("Eyes").performScrollTo().performClick()
        compose.onNodeWithTag("se_avatar_options").performScrollToNode(hasText("Wink"))
        compose.onNodeWithText("Wink").performClick().assertIsSelected()
        compose.onNodeWithText("Hair").performScrollTo().performClick()
        compose.onNodeWithTag("se_avatar_options").performScrollToNode(hasText("Braids"))
        compose.onNodeWithText("Braids").performClick().assertIsSelected()
        compose.onNodeWithText("Outfit").performScrollTo().performClick()
        compose.onNodeWithTag("se_avatar_options").performScrollToNode(hasText("Sari"))
        compose.onNodeWithText("Sari").performClick().assertIsSelected()
        compose.runOnIdle {
            assertEquals(SEAvatarNose.Pointed, latest.nose)
            assertEquals(SEAvatarEyes.Wink, latest.eyes)
            assertEquals(SEAvatarHair.Braids, latest.hair)
            assertEquals(SEAvatarOutfit.Sari, latest.outfit)
        }
    }

}
