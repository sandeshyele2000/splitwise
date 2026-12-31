package com.spliteasy.designsystem

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarBackground
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.theme.SETheme
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Compare the real Compose render with an independent crop of the approved sheet. */
class SEAvatarReferenceTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun unchangedArtworkRetainsApprovedReferenceGeometry() {
        compose.setContent {
            SETheme(darkTheme = false) {
                SEAvatar(
                    SEAvatarConfig(background = SEAvatarBackground.Sand),
                    Modifier.size(200.dp, 182.dp).testTag("avatar"),
                    framing = SEAvatarFraming.Full,
                    shape = RectangleShape,
                )
            }
        }
        val actual = compose.onNodeWithTag("avatar").captureToImage().asAndroidBitmap()
        val expected =
            InstrumentationRegistry.getInstrumentation()
                .context
                .assets
                .open("avatar-approved-soft-smile.png")
                .use { BitmapFactory.decodeStream(it) }
        val output = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        output?.let {
            val file = File(it, "avatar-native-reference.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { stream ->
                actual.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
        }
        fun similarity(
            x1: Int,
            y1: Int,
            x2: Int,
            y2: Int,
            predicate: (Int, Int, Int) -> Boolean,
        ): Float {
            var intersection = 0
            var union = 0
            for (y in y1 until y2) for (x in x1 until x2) {
                fun matches(bitmap: Bitmap): Boolean {
                    val color = bitmap.getPixel(x * bitmap.width / 200, y * bitmap.height / 182)
                    return predicate((color shr 16) and 255, (color shr 8) and 255, color and 255)
                }
                val a = matches(actual)
                val b = matches(expected)
                if (a && b) intersection++
                if (a || b) union++
            }
            return intersection.toFloat() / union.coerceAtLeast(1)
        }
        // Only the mouth contours were re-authored. Retain the approved eye-width,
        // pupil/notch, hair, nose and torso geometry checks.
        val results =
            mapOf(
                "hair" to
                    similarity(40, 5, 160, 75) { r, g, b ->
                        r < 180 && g < 110 && b < 100 && r > g * 1.3
                    },
                "eyes" to
                    similarity(60, 53, 140, 104) { r, g, b ->
                        r > 230 && g > 225 && b > 215 && abs(r - b) < 25
                    },
                "pupils" to
                    similarity(60, 53, 140, 104) { r, g, b ->
                        r < 115 && g < 115 && b < 125 && abs(r - g) < 20
                    },
                "nose" to
                    similarity(89, 87, 112, 106) { r, g, _ ->
                        r in 146..234 && g < 160 && r - g > 55
                    },
                "waist" to
                    similarity(65, 165, 135, 182) { r, g, b -> r < 65 && g < 155 && b in 121..189 },
                "torso" to
                    similarity(40, 128, 160, 182) { r, g, b -> b > 120 && g > 100 && r < 100 },
            )
        results.forEach { (part, score) ->
            assertTrue(
                "$part must overlap the approved sheet by at least 90%; actual=$score",
                score >= .90f,
            )
        }
        output?.let {
            File(it, "avatar-reference-scores.txt").writeText(results.entries.joinToString("\n"))
        }
    }
}
