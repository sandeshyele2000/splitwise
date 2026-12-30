package com.sandesh.spliteasy.feature.ledger

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.components.SEModal
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ExpensePhotoDialog(load: suspend () -> ByteArray, onDismiss: () -> Unit) {
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        try {
            val bytes = load()
            bitmap =
                withContext(Dispatchers.Default) {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val options = BitmapFactory.Options().apply { inSampleSize = 1 }
                    while (
                        bounds.outWidth / options.inSampleSize > 2048 ||
                            bounds.outHeight / options.inSampleSize > 2048
                    ) {
                        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
                    }
                    checkNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
                        .asImageBitmap()
                }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
    }
    SEModal(
        title = stringResource(R.string.expense_photo),
        onDismissRequest = onDismiss,
        actions = { LedgerButton(R.string.expense_photo_close, onDismiss, true) },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val photo = bitmap
            if (photo != null)
                Image(photo, stringResource(R.string.expense_photo), Modifier.fillMaxWidth())
            else if (failed) SEText(stringResource(R.string.expense_photo_failed))
            else SEProgressIndicator()
        }
    }
}
