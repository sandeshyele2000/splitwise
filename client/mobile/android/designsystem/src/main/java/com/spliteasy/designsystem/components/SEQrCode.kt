package com.spliteasy.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.spliteasy.designsystem.theme.SETheme
import kotlin.math.floor

/** QR display with ZXing's quiet zone. Hosts provide copy/share alternatives. */
@Composable
fun SEQrCode(value: String, description: String, modifier: Modifier = Modifier) {
    require(value.isNotEmpty() && value.length <= 2048)
    val matrix = remember(value) { QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 0, 0) }
    val ink = SETheme.feedback.qrInk
    Canvas(
        modifier.size(SETheme.dimensions.qrCode).background(SETheme.feedback.qrPaper).semantics {
            contentDescription = description
        }
    ) {
        val cell = floor(size.minDimension / matrix.width)
        val left = floor((size.width - cell * matrix.width) / 2)
        val top = floor((size.height - cell * matrix.height) / 2)
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y])
                drawRect(ink, Offset(left + x * cell, top + y * cell), Size(cell, cell))
        }
    }
}
