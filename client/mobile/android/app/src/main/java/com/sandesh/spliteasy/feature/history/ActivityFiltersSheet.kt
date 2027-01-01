package com.sandesh.spliteasy.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ActivityFiltersSheet(
    state: HistoryUiState,
    onDismiss: () -> Unit,
    onApply: (HistoryFilter, LocalDate?, LocalDate?) -> Unit,
) {
    var type by rememberSaveable { mutableStateOf(state.filter) }
    var from by rememberSaveable { mutableStateOf(state.rangeStart?.toString()) }
    var to by rememberSaveable { mutableStateOf(state.rangeEnd?.toString()) }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    val start = from?.let(LocalDate::parse)
    val end = to?.let(LocalDate::parse)
    val valid =
        (start == null && end == null) || (start != null && end != null && !end.isBefore(start))
    val locale = LocalConfiguration.current.locales[0]
    val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    PopKitBottomSheet(stringResource(R.string.activity_filter), onDismiss) { dismiss ->
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.medium),
        ) {
            PopKitSelect(
                stringResource(R.string.activity_filter_type),
                HistoryFilter.entries,
                type,
                { type = it },
                { filter ->
                    stringResource(
                        when (filter) {
                            HistoryFilter.All -> R.string.history_all
                            HistoryFilter.Expenses -> R.string.history_expenses
                            HistoryFilter.Settlements -> R.string.history_settlements
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            PopKitText(
                stringResource(R.string.activity_range_hint),
                color = PopKitTheme.colors.onSurfaceVariant,
            )
            PopKitButton(
                stringResource(
                    R.string.activity_date_button,
                    stringResource(R.string.activity_range_start),
                    start?.format(dates) ?: stringResource(R.string.activity_choose_date),
                ),
                { picker = "start" },
                style = PopKitButtonStyle.Secondary,
                elevated = false,
                modifier = Modifier.fillMaxWidth(),
            )
            PopKitButton(
                stringResource(
                    R.string.activity_date_button,
                    stringResource(R.string.activity_range_end),
                    end?.format(dates) ?: stringResource(R.string.activity_choose_date),
                ),
                { picker = "end" },
                style = PopKitButtonStyle.Secondary,
                elevated = false,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!valid)
                PopKitText(
                    stringResource(R.string.activity_invalid_range),
                    color = PopKitTheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            PopKitButton(
                stringResource(R.string.activity_apply_filters),
                {
                    onApply(type, start, end)
                    dismiss()
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            )
            PopKitButton(
                stringResource(R.string.activity_reset_filters),
                {
                    type = HistoryFilter.All
                    from = null
                    to = null
                },
                style = PopKitButtonStyle.Text,
                elevated = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    picker?.let { field ->
        val selected = (if (field == "start") start else end) ?: state.selectedDate
        PopKitDatePickerDialog(
            selectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            onConfirm = { millis ->
                val date =
                    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                if (field == "start") from = date else to = date
                picker = null
            },
            onDismissRequest = { picker = null },
        )
    }
}
