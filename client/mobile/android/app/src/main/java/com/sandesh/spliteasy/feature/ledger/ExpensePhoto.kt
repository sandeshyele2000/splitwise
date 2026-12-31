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
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEIconButton
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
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
    SECard(
        modifier,
        onClick = onOpen,
        enabled = enabled,
        shape = SETheme.shapes.small,
        contentPadding = PaddingValues(SETheme.spacing.small),
        header = {
            ExpensePhoto(
                id,
                load,
                Modifier.fillMaxWidth().aspectRatio(SETheme.appearance.photoPreviewAspectRatio),
                description = stringResource(R.string.expense_photo),
                preview = true,
            )
        },
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.small),
        ) {
            SEText(label, Modifier.weight(1f), style = SETheme.typography.labelMedium)
            onRemove?.let { remove ->
                SEIconButton(
                    painterResource(R.drawable.ic_delete),
                    removeDescription ?: stringResource(R.string.expense_remove_photo, 1),
                    remove,
                    enabled = enabled,
                    elevated = false,
                    outlined = false,
                    contentColor = SETheme.colors.error,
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
                verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small),
            ) {
                if (!preview)
                    SEIllustration(
                        painterResource(R.drawable.mascot_retry),
                        null,
                        Modifier.fillMaxWidth(),
                        size = SETheme.dimensions.illustrationCompact,
                    )
                SEText(stringResource(R.string.expense_photo_failed))
                SEButton(
                    stringResource(R.string.invite_retry),
                    { attempt++ },
                    style = SEButtonStyle.Text,
                )
            }
        } else SEProgressIndicator()
    }
}

private const val MaxPhotoDimension = 2048
private const val MaxPreviewDimension = 1024
