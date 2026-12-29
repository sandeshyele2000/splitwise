package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

data class SEFabAction(val label: String, val onClick: () -> Unit)

/** A single action runs directly. Multiple actions open a sheet with two columns. */
@Composable
fun SEFab(label: String, actions: List<SEFabAction>, modifier: Modifier = Modifier) {
    if (actions.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    SEIconButton(
        painter = painterResource(R.drawable.se_ic_add),
        contentDescription = label,
        onClick = { if (actions.size == 1) actions.single().onClick() else open = true },
        modifier = modifier,
        size = SETheme.dimensions.fab,
        outlined = false,
        containerColor = SETheme.colors.secondary,
        contentColor = SETheme.colors.onSecondary,
        edgeColor = lerp(SETheme.colors.secondary, Color.Black, SETheme.appearance.edgeBlend),
    )
    if (open && actions.size > 1) {
        SEBottomSheet(title = label, onDismissRequest = { open = false }) { _ ->
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SESpacing.medium),
            ) {
                actions.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
                    ) {
                        row.forEach { action ->
                            SEButton(
                                text = action.label,
                                onClick = {
                                    open = false
                                    action.onClick()
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                style = SEButtonStyle.Secondary,
                                color = SEButtonColor.Secondary,
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
