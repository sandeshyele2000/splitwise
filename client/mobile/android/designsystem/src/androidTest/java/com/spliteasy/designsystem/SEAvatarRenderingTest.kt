package com.spliteasy.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarBody
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarEyeColor
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.components.avatar.SEAvatarHair
import com.spliteasy.designsystem.components.avatar.SEAvatarOutfit
import com.spliteasy.designsystem.components.avatar.SEAvatarOutfitColor
import com.spliteasy.designsystem.components.avatar.SEAvatarSkin
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SEAvatarRenderingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun bodyChangesOutfitWidthWhileHeadStaysFixed() {
        var body by mutableStateOf(SEAvatarBody.Regular)
        var outfitColor = 0
        compose.setContent {
            SETheme {
                outfitColor =
                    SETheme.avatarColors.outfit.getValue(SEAvatarOutfitColor.Blue).toArgb()
                SEAvatar(
                    SEAvatarConfig(
                        body = body,
                        hair = SEAvatarHair.None,
                        outfit = SEAvatarOutfit.Crew,
                    ),
                    Modifier.size(200.dp, 182.dp).testTag("avatar"),
                    framing = SEAvatarFraming.Full,
                    shape = RectangleShape,
                )
            }
        }
        fun capture() = compose.onNodeWithTag("avatar").captureToImage().toPixelMap()
        fun torsoWidth(map: PixelMap): Int {
            val y = map.height * 160 / 182
            return (0 until map.width).count { map[it, y].toArgb() == outfitColor }
        }
        val regular = capture()
        compose.runOnIdle { body = SEAvatarBody.Slim }
        val slim = capture()
        compose.runOnIdle { body = SEAvatarBody.Broad }
        val broad = capture()
        assertTrue(torsoWidth(slim) < torsoWidth(regular))
        assertTrue(torsoWidth(regular) < torsoWidth(broad))
        val headY = regular.height * 50 / 182
        for (x in 0 until regular.width) {
            assertEquals(regular[x, headY].toArgb(), slim[x, headY].toArgb())
            assertEquals(regular[x, headY].toArgb(), broad[x, headY].toArgb())
        }
    }

    @Test
    fun closeRoundEyesHaveConnectedWhiteNotchesAndNoBrows() {
        var skin = 0
        var white = 0
        var iris = 0
        compose.setContent {
            SETheme {
                skin = SETheme.avatarColors.skin.getValue(SEAvatarSkin.Peach).toArgb()
                white = SETheme.avatarColors.white.toArgb()
                iris = SETheme.avatarColors.eyes.getValue(SEAvatarEyeColor.Ink).toArgb()
                SEAvatar(
                    SEAvatarConfig(hair = SEAvatarHair.None),
                    Modifier.size(200.dp, 182.dp).testTag("avatar"),
                    framing = SEAvatarFraming.Full,
                    shape = RectangleShape,
                )
            }
        }
        val map = compose.onNodeWithTag("avatar").captureToImage().toPixelMap()
        fun pixel(x: Int, y: Int) = map[map.width * x / 200, map.height * y / 182].toArgb()
        for (y in 50..54) for (x in 75..125) assertEquals(skin, pixel(x, y))
        assertEquals(white, pixel(73, 80))
        assertEquals(skin, pixel(100, 80))
        assertEquals(white, pixel(128, 80))
        // Each notch opens into the sclera on the left of the solid iris.
        for (x in listOf(80, 110)) {
            assertEquals(white, pixel(x, 68))
            assertEquals(white, pixel(x - 4, 68))
            assertEquals(iris, pixel(x + 5, 83))
        }
    }

    @Test
    fun skinChangesUseTheFixedNosePairs() {
        var skin by mutableStateOf(SEAvatarSkin.Peach)
        var expected = 0
        compose.setContent {
            SETheme {
                expected = SETheme.avatarColors.nose.getValue(skin).toArgb()
                SEAvatar(
                    SEAvatarConfig(skin = skin, hair = SEAvatarHair.None),
                    Modifier.size(200.dp, 182.dp).testTag("avatar"),
                    framing = SEAvatarFraming.Full,
                    shape = RectangleShape,
                )
            }
        }
        for (tone in SEAvatarSkin.entries) {
            compose.runOnIdle { skin = tone }
            val map = compose.onNodeWithTag("avatar").captureToImage().toPixelMap()
            assertEquals(expected, map[map.width / 2, map.height * 99 / 182].toArgb())
        }
    }
}
