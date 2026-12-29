package com.spliteasy.designsystem.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spliteasy.designsystem.R

/** Dates are represented as UTC midnight milliseconds, matching Material's date picker. */
@Composable
fun SEDatePickerDialog(
    selectedDateMillis: Long?,
    onConfirm: (Long) -> Unit,
    onDismissRequest: () -> Unit,
    yearRange: IntRange = 1900..2100,
) {
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = selectedDateMillis,
            yearRange = yearRange,
        )
    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            SEButton(
                stringResource(R.string.se_confirm),
                onClick = { state.selectedDateMillis?.let(onConfirm) },
                enabled = state.selectedDateMillis != null,
                style = SEButtonStyle.Text,
            )
        },
        dismissButton = {
            SEButton(
                stringResource(R.string.se_cancel),
                onDismissRequest,
                style = SEButtonStyle.Text,
            )
        },
    ) {
        DatePicker(state = state)
    }
}
