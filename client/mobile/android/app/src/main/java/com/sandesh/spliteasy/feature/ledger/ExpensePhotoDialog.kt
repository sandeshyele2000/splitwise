package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import io.github.sandeshyele2000.popkit.components.PopKitModal

@Composable
internal fun ExpensePhotoDialog(id: String, load: suspend () -> ByteArray, onDismiss: () -> Unit) {
    PopKitModal(
        title = stringResource(R.string.expense_photo),
        onDismissRequest = onDismiss,
        actions = { LedgerButton(R.string.expense_photo_close, onDismiss, true) },
    ) {
        ExpensePhoto(id, load, Modifier.fillMaxWidth())
    }
}
