package com.spliteasy.designsystem

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.spliteasy.designsystem.components.SEQrCode
import com.spliteasy.designsystem.theme.SETheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEQrCodeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lightQrScansToOriginalInvite() = verify(false)

    @Test fun darkQrScansToOriginalInvite() = verify(true)

    private fun verify(dark: Boolean) {
        val value = "https://example.com/invite/group/" + "a".repeat(43)
        compose.setContent { SETheme(darkTheme = dark) { SEQrCode(value, "Invitation QR") } }
        val bitmap =
            compose.onNodeWithContentDescription("Invitation QR").captureToImage().asAndroidBitmap()
        InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let { output ->
            val file = File(output, if (dark) "qr-dark.png" else "qr-light.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        assertEquals(value, MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source))).text)
    }
}
