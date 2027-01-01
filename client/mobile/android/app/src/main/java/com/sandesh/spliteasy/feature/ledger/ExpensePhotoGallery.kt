package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.sandesh.spliteasy.R
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
internal fun ExpensePhotoGallery(
    photos: List<String>,
    loadPhoto: suspend (String) -> ByteArray,
    onOpen: (String) -> Unit,
    onRemove: ((String) -> Unit)? = null,
    enabled: Boolean = true,
) {
    val description = stringResource(R.string.expense_photos)
    LazyRow(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.medium),
    ) {
        itemsIndexed(photos, key = { _, id -> id }) { index, id ->
            ExpensePhotoPreview(
                id,
                stringResource(R.string.expense_view_photo, index + 1),
                load = { loadPhoto(id) },
                onOpen = { onOpen(id) },
                modifier = Modifier.width(PopKitTheme.dimensions.expensePhotoCardWidth),
                onRemove = onRemove?.let { remove -> { remove(id) } },
                removeDescription = stringResource(R.string.expense_remove_photo, index + 1),
                enabled = enabled,
            )
        }
    }
}
