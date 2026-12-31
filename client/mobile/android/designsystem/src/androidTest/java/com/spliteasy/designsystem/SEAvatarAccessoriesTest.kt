package com.spliteasy.designsystem

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarAccessory
import com.spliteasy.designsystem.components.avatar.SEAvatarBackground
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.components.avatar.SEAvatarSkin
import com.spliteasy.designsystem.theme.SETheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEAvatarAccessoriesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun existingFramesHaveSolidBridgesAndClearLenses() {
        var accessory by mutableStateOf(SEAvatarAccessory.RoundGlasses)
        var ink = 0
        var white = 0
        compose.setContent {
            SETheme(darkTheme = false) {
                ink = SETheme.avatarColors.ink.toArgb()
                white = SETheme.avatarColors.white.toArgb()
                SEAvatar(
                    SEAvatarConfig(accessory = accessory, background = SEAvatarBackground.Sand),
                    Modifier.size(200.dp, 182.dp).testTag("avatar"),
                    framing = SEAvatarFraming.Full,
                    shape = RectangleShape,
                )
            }
        }
        for (choice in listOf(SEAvatarAccessory.RoundGlasses, SEAvatarAccessory.SquareGlasses)) {
            compose.runOnIdle { accessory = choice }
            val capture = compose.onNodeWithTag("avatar").captureToImage()
            val pixels = capture.toPixelMap()
            fun pixel(x: Int, y: Int) =
                pixels[pixels.width * x / 200, pixels.height * y / 182].toArgb()
            // Counters in separate lenses must not cut holes through the bridge.
            assertEquals(ink, pixel(100, 77))
            assertEquals(white, pixel(78, 68))
            saveAccessoryCapture(capture.asAndroidBitmap(), "avatar-${choice.id}-phase1.png")
        }
    }

    @Test
    fun sunglassesCoverEyesAndPreserveTheBridge() {
        var lens = 0
        var frame = 0
        var skin = 0
        compose.setContent {
            SETheme(darkTheme = false) {
                lens = SETheme.avatarColors.sunglassesLens.toArgb()
                frame = SETheme.avatarColors.ink.toArgb()
                skin = SETheme.avatarColors.skin.getValue(SEAvatarSkin.Peach).toArgb()
                SEAvatar(
                    SEAvatarConfig(
                        accessory = SEAvatarAccessory.Sunglasses,
                        background = SEAvatarBackground.Sand,
                    ),
                    Modifier.size(200.dp, 182.dp).testTag("avatar"),
                    framing = SEAvatarFraming.Full,
                    shape = RectangleShape,
                )
            }
        }
        val capture = compose.onNodeWithTag("avatar").captureToImage()
        val pixels = capture.toPixelMap()
        fun pixel(x: Int, y: Int) = pixels[pixels.width * x / 200, pixels.height * y / 182].toArgb()
        assertEquals(lens, pixel(85, 83))
        assertEquals(lens, pixel(115, 83))
        assertEquals(frame, pixel(100, 68))
        assertEquals(skin, pixel(83, 59))
        assertEquals(skin, pixel(117, 59))
        saveAccessoryCapture(capture.asAndroidBitmap(), "avatar-sunglasses-phase2.png")
    }
}

internal fun saveAccessoryCapture(bitmap: Bitmap, name: String) {
    val output =
        InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
    val file = File(output, name)
    file.parentFile?.mkdirs()
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
