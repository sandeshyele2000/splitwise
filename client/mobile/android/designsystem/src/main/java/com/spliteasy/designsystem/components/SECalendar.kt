package com.spliteasy.designsystem.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields

/** Controlled month/week calendar. Selection, expansion and data remain owned by the consumer. */
@Composable
fun SECalendar(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    activeDays: Set<LocalDate> = emptySet(),
) {
    require(minDate == null || maxDate == null || !maxDate.isBefore(minDate))
    val toggleRotation by
        animateFloatAsState(
            if (expanded) 0f else 180f,
            tween(SETheme.motion.selectionMillis, easing = SETheme.motion.easing),
            label = "calendar expansion chevron",
        )
    val locale = LocalConfiguration.current.locales[0]
    val firstWeekday = WeekFields.of(locale).firstDayOfWeek
    fun weekStart(date: LocalDate) =
        date.minusDays(((date.dayOfWeek.value - firstWeekday.value + 7) % 7).toLong())
    fun selectablePeriod(date: LocalDate): Boolean {
        val first = if (expanded) YearMonth.from(date).atDay(1) else weekStart(date)
        val last = if (expanded) YearMonth.from(date).atEndOfMonth() else first.plusDays(6)
        return (minDate == null || !last.isBefore(minDate)) &&
            (maxDate == null || !first.isAfter(maxDate))
    }
    fun select(date: LocalDate) =
        onDateSelected(
            when {
                minDate != null && date.isBefore(minDate) -> minDate
                maxDate != null && date.isAfter(maxDate) -> maxDate
                else -> date
            }
        )
    val previous = if (expanded) selectedDate.minusMonths(1) else selectedDate.minusWeeks(1)
    val next = if (expanded) selectedDate.plusMonths(1) else selectedDate.plusWeeks(1)
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = SESpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SEIconButton(
                painterResource(R.drawable.se_ic_calendar_previous),
                stringResource(
                    if (expanded) R.string.se_calendar_previous_month
                    else R.string.se_calendar_previous_week
                ),
                { select(previous) },
                enabled = selectablePeriod(previous),
                elevated = false,
                outlined = false,
            )
            SEText(
                selectedDate.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                Modifier.weight(1f),
                style = SETheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            SEIconButton(
                painterResource(R.drawable.se_ic_calendar_next),
                stringResource(
                    if (expanded) R.string.se_calendar_next_month
                    else R.string.se_calendar_next_week
                ),
                { select(next) },
                enabled = selectablePeriod(next),
                elevated = false,
                outlined = false,
            )
        }
        Column(
            Modifier.fillMaxWidth().animateContentSize(tween(SETheme.motion.navigationSlideMillis))
        ) {
            if (expanded) {
                SEMonthCalendar(
                    YearMonth.from(selectedDate),
                    selectedDate,
                    activeDays,
                    onDateSelected,
                    Modifier.fillMaxWidth(),
                    minDate,
                    maxDate,
                )
            } else {
                val start = weekStart(selectedDate)
                SECalendarGrid(
                    List(7) { start.plusDays(it.toLong()) },
                    selectedDate,
                    activeDays,
                    onDateSelected,
                    Modifier.fillMaxWidth(),
                    minDate,
                    maxDate,
                )
            }
        }
        SEIconButton(
            painter = painterResource(R.drawable.se_ic_calendar_chevron_up),
            contentDescription =
                stringResource(
                    if (expanded) R.string.se_calendar_week_view
                    else R.string.se_calendar_month_view
                ),
            onClick = { onExpandedChange(!expanded) },
            modifier = Modifier.align(Alignment.CenterHorizontally).rotate(toggleRotation),
            elevated = false,
            outlined = false,
        )
    }
}
