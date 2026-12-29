package com.sandesh.spliteasy.feature.account

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

internal fun saveAvatarScreenshot(compose: ComposeContentTestRule, name: String) {
    val output =
        InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
    val file = File(output, name)
    file.parentFile?.mkdirs()
    file.outputStream().use {
        compose
            .onRoot()
            .captureToImage()
            .asAndroidBitmap()
            .compress(Bitmap.CompressFormat.PNG, 100, it)
    }
}
