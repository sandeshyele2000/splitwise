package com.spliteasy.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/** Locale-aware week start. Narrow viewports scroll rather than shrinking touch targets. */
@Composable
fun SEMonthCalendar(
    month: YearMonth,
    selected: LocalDate?,
    activeDays: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstWeekday = WeekFields.of(locale).firstDayOfWeek
    val offset = (month.atDay(1).dayOfWeek.value - firstWeekday.value + 7) % 7
    val dates =
        List<LocalDate?>(((offset + month.lengthOfMonth() + 6) / 7) * 7) { index ->
            val day = index - offset + 1
            if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
        }
    SECalendarGrid(dates, selected, activeDays, onSelect, modifier, minDate, maxDate)
}

@Composable
internal fun SECalendarGrid(
    days: List<LocalDate?>,
    selected: LocalDate?,
    activeDays: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier,
    minDate: LocalDate?,
    maxDate: LocalDate?,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstWeekday = WeekFields.of(locale).firstDayOfWeek
    val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    val cell = SETheme.dimensions.touchTarget
    val highlight = SETheme.dimensions.calendarSelection
    val inset = (cell - highlight) / 2
    val shape = SETheme.shapes.extraSmall
    val colors = SETheme.colors
    val motion = SETheme.motion
    val feedback = rememberSEHapticFeedback()
    val selectedIndex = selected?.let(days::indexOf) ?: -1
    fun enabled(date: LocalDate) =
        (minDate == null || !date.isBefore(minDate)) && (maxDate == null || !date.isAfter(maxDate))
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(Modifier.horizontalScroll(rememberScrollState()).width(cell * 7)) {
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { index ->
                    val weekday = DayOfWeek.of((firstWeekday.value - 1 + index) % 7 + 1)
                    SEText(
                        weekday.getDisplayName(TextStyle.SHORT, locale),
                        Modifier.weight(1f),
                        style = SETheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Box(Modifier.clipToBounds()) {
                // Backgrounds have no click/selection semantics; the date targets remain fixed.
                days.forEachIndexed { index, date ->
                    if (date != null && date in activeDays) {
                        Box(
                            Modifier.offset(cell * (index % 7) + inset, cell * (index / 7) + inset)
                                .size(highlight)
                                .background(
                                    if (enabled(date)) colors.secondary
                                    else colors.surfaceContainerHighest,
                                    shape,
                                )
                        )
                    }
                }
                if (selectedIndex >= 0 && selected != null && enabled(selected)) {
                    val selectionX by
                        animateDpAsState(
                            cell * (selectedIndex % 7) + inset,
                            tween(motion.calendarSelectionMillis, easing = motion.easing),
                            label = "calendar selection x",
                        )
                    val selectionY by
                        animateDpAsState(
                            cell * (selectedIndex / 7) + inset,
                            tween(motion.calendarSelectionMillis, easing = motion.easing),
                            label = "calendar selection y",
                        )
                    Box(
                        Modifier.offset(selectionX, selectionY)
                            .size(highlight)
                            .background(colors.primary, shape)
                    )
                }
                Column {
                    days.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { date ->
                                if (date == null) Spacer(Modifier.weight(1f))
                                else {
                                    val active = date in activeDays
                                    val isEnabled = enabled(date)
                                    val contentColor by
                                        animateColorAsState(
                                            when {
                                                !isEnabled ->
                                                    colors.onSurface.copy(
                                                        alpha = SETheme.appearance.disabledContent
                                                    )
                                                selected == date -> colors.onPrimary
                                                active -> colors.onSecondary
                                                else -> colors.onSurface
                                            },
                                            tween(
                                                motion.calendarSelectionMillis,
                                                easing = motion.easing,
                                            ),
                                            label = "calendar date foreground",
                                        )
                                    val description =
                                        stringResource(
                                            if (active) R.string.se_calendar_activity
                                            else R.string.se_calendar_date,
                                            date.format(dates),
                                        )
                                    SEPressable(
                                        onClick = {
                                            feedback.performHapticFeedback(
                                                HapticFeedbackType.VirtualKey
                                            )
                                            onSelect(date)
                                        },
                                        enabled = isEnabled,
                                        face = Color.Transparent,
                                        edge = Color.Transparent,
                                        border = Color.Transparent,
                                        shape = shape,
                                        depth = SESpacing.none,
                                        modifier =
                                            Modifier.weight(1f).height(cell).semantics {
                                                contentDescription = description
                                                this.selected = selected == date
                                            },
                                    ) {
                                        SEText(
                                            date.dayOfMonth.toString(),
                                            style = SETheme.typography.labelLarge,
                                            color = contentColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
