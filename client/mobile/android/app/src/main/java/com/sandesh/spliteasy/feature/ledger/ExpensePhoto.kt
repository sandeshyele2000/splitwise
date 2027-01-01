package com.sandesh.spliteasy.feature.ledger

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCard
import io.github.sandeshyele2000.popkit.components.PopKitIconButton
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitProgressIndicator
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ExpensePhotoPreview(
    id: String,
    label: String,
    load: suspend () -> ByteArray,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
    removeDescription: String? = null,
    enabled: Boolean = true,
) {
    PopKitCard(
        modifier,
        onClick = onOpen,
        enabled = enabled,
        shape = PopKitTheme.shapes.small,
        contentPadding = PaddingValues(PopKitTheme.spacing.small),
        header = {
            ExpensePhoto(
                id,
                load,
                Modifier.fillMaxWidth().aspectRatio(PopKitTheme.appearance.photoPreviewAspectRatio),
                description = stringResource(R.string.expense_photo),
                preview = true,
            )
        },
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
        ) {
            PopKitText(label, Modifier.weight(1f), style = PopKitTheme.typography.labelMedium)
            onRemove?.let { remove ->
                PopKitIconButton(
                    painterResource(R.drawable.ic_delete),
                    removeDescription ?: stringResource(R.string.expense_remove_photo, 1),
                    remove,
                    enabled = enabled,
                    elevated = false,
                    outlined = false,
                    contentColor = PopKitTheme.colors.error,
                )
            }
        }
    }
}

@Composable
internal fun ExpensePhoto(
    id: String,
    load: suspend () -> ByteArray,
    modifier: Modifier = Modifier,
    description: String = stringResource(R.string.expense_photo),
    preview: Boolean = false,
) {
    var bitmap by remember(id, preview) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(id) { mutableStateOf(false) }
    var attempt by remember(id) { mutableIntStateOf(0) }
    val currentLoad by rememberUpdatedState(load)
    LaunchedEffect(id, attempt, preview) {
        failed = false
        try {
            val bytes = currentLoad()
            bitmap =
                withContext(Dispatchers.Default) {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val options = BitmapFactory.Options().apply { inSampleSize = 1 }
                    val maxDimension = if (preview) MaxPreviewDimension else MaxPhotoDimension
                    while (
                        bounds.outWidth / options.inSampleSize > maxDimension ||
                            bounds.outHeight / options.inSampleSize > maxDimension
                    ) {
                        options.inSampleSize *= 2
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
    Box(modifier, contentAlignment = Alignment.Center) {
        val photo = bitmap
        if (photo != null) {
            Image(
                photo,
                description,
                modifier = if (preview) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                contentScale = if (preview) ContentScale.Crop else ContentScale.Fit,
            )
        } else if (failed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
            ) {
                if (!preview)
                    PopKitIllustration(
                        painterResource(R.drawable.mascot_retry),
                        null,
                        Modifier.fillMaxWidth(),
                        size = PopKitTheme.dimensions.illustrationCompact,
                    )
                PopKitText(stringResource(R.string.expense_photo_failed))
                PopKitButton(
                    stringResource(R.string.invite_retry),
                    { attempt++ },
                    style = PopKitButtonStyle.Text,
                )
            }
        } else PopKitProgressIndicator()
    }
}

private const val MaxPhotoDimension = 2048
private const val MaxPreviewDimension = 1024
