package com.spliteasy.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarAccessory
import com.spliteasy.designsystem.components.avatar.SEAvatarBackground
import com.spliteasy.designsystem.components.avatar.SEAvatarBody
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarExpression
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.components.avatar.SEAvatarHair
import com.spliteasy.designsystem.components.avatar.SEAvatarOutfit
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Native-rendered review catalog; malformed paths fail while composing/drawing. */
class SEAvatarCatalogTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun renderEveryShapeForVisualReview() {
        val base = SEAvatarConfig(background = SEAvatarBackground.Sand)
        var config by mutableStateOf(base)
        var background = 0
        compose.setContent {
            SETheme(darkTheme = false) {
                background =
                    SETheme.avatarColors.background.getValue(SEAvatarBackground.Sand).toArgb()
                SEAvatar(
                    config,
                    Modifier.size(200.dp, 182.dp).testTag("avatar"),
                    framing = SEAvatarFraming.Full,
                    shape = RectangleShape,
                )
            }
        }
        val cases =
            SEAvatarHair.entries.map { "hair-${it.id}" to base.copy(hair = it) } +
                SEAvatarOutfit.selectableEntries.map {
                    "outfit-${it.id}" to base.copy(outfit = it)
                } +
                SEAvatarExpression.entries.map {
                    "expression-${it.id}" to base.copy(expression = it)
                } +
                SEAvatarAccessory.entries.map {
                    "accessory-${it.id}" to base.copy(accessory = it)
                } +
                SEAvatarBody.entries.map { "body-${it.id}" to base.copy(body = it) }
        for ((name, candidate) in cases) {
            compose.runOnIdle { config = candidate }
            val capture = compose.onNodeWithTag("avatar").captureToImage()
            val bitmap = capture.asAndroidBitmap()
            for (x in 0 until bitmap.width) {
                assertEquals("$name is clipped at the top edge", background, bitmap.getPixel(x, 0))
            }
            saveAccessoryCapture(bitmap, "catalog-$name.png")
        }
    }
}
