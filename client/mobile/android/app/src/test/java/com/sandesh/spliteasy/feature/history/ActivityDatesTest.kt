package com.sandesh.spliteasy.feature.history

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityDatesTest {
    @Test
    fun localDaysRespectTimezoneAndDaylightSaving() {
        val india = activityDayBounds(LocalDate.of(2026, 12, 24), ZoneId.of("Asia/Kolkata"))
        assertEquals("2026-12-23T18:30:00Z" to "2026-12-24T18:30:00Z", india)
        for ((date, hours) in listOf("2026-03-08" to 23L, "2026-11-01" to 25L)) {
            val (from, to) = activityDayBounds(LocalDate.parse(date), ZoneId.of("America/New_York"))
            assertEquals(hours, Duration.between(Instant.parse(from), Instant.parse(to)).toHours())
        }
    }
}
