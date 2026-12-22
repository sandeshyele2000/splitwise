package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.rememberSEHapticFeedback

@Composable
fun <T> SESelect(
    label: String,
    options: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val feedback = rememberSEHapticFeedback()

    Box(modifier = modifier) {
        SEButton(
            text = stringResource(R.string.se_selected_value, label, optionLabel(selected)),
            onClick = { expanded = true },
            enabled = enabled,
            style = SEButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { SEText(optionLabel(option)) },
                    modifier = Modifier.semantics { this.selected = option == selected },
                    onClick = {
                        if (enabled) {
                            if (option != selected) {
                                feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelected(option)
                            }
                            expanded = false
                        }
                    },
                )
            }
        }
    }
}
