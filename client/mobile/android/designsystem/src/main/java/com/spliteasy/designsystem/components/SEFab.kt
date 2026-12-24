package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier

data class SEFabAction(val label: String, val onClick: () -> Unit)

/** A single action runs directly. Multiple actions open a choice sheet. */
@Composable
fun SEFab(label: String, actions: List<SEFabAction>, modifier: Modifier = Modifier) {
    if (actions.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    SEButton(
        text = label,
        onClick = { if (actions.size == 1) actions.single().onClick() else open = true },
        modifier = modifier,
    )
    if (open && actions.size > 1) {
        SEBottomSheet(title = label, onDismissRequest = { open = false }) { _ ->
            actions.forEach { action ->
                SEButton(
                    text = action.label,
                    onClick = {
                        open = false
                        action.onClick()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = SEButtonStyle.Secondary,
                    elevated = false,
                )
            }
        }
    }
}
