package com.sandesh.spliteasy.feature.analytics

import com.sandesh.spliteasy.data.remote.dto.CategoryDayDTO
import com.sandesh.spliteasy.data.remote.dto.DailySpendingDTO
import com.sandesh.spliteasy.feature.ledger.normalizeCategoryDetail
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendingAnalyticsTest {
    @Test
    fun otherDetailsAreCaseInsensitiveAndTrendKeepsDatesAndCategoriesSeparate() {
        assertEquals("medical care", normalizeCategoryDetail("  MEDICAL   Care "))
        assertEquals("", normalizeCategoryDetail("   "))
        val days =
            listOf(
                CategoryDayDTO("2026-12-01", "Other", "Medical Care", "2"),
                CategoryDayDTO("2026-12-01", "other", "medical care", "3"),
                CategoryDayDTO("2026-12-08", "food", "", "100"),
                CategoryDayDTO("2026-12-09", "other", "books", "200"),
                CategoryDayDTO("2027-01-01", "other", "medical care", "300"),
            )
        val filtered = categoryTrendDays(days, "OTHER", "MEDICAL CARE")
        val from = LocalDate.of(2026, 12, 1)
        val weeks = weeklySpending(from, from.plusDays(14), filtered)
        assertEquals(listOf(BigDecimal("5"), BigDecimal.ZERO), weeks.map { it.second })
        assertEquals(4, categoryTrendDays(days, "other", null).size)
    }

    @Test
    fun weeklyBucketsIncludeEmptyWeeksAndPreserveLargeExactAmounts() {
        val from = LocalDate.of(2026, 12, 1)
        val rows =
            weeklySpending(
                from,
                from.plusDays(30),
                listOf(
                    DailySpendingDTO("2026-12-01", "9223372036854775808"),
                    DailySpendingDTO("2026-12-07", "2"),
                    DailySpendingDTO("2026-12-08", "3"),
                    DailySpendingDTO("2026-12-30", "4"),
                    DailySpendingDTO("2026-12-31", "999"),
                ),
            )
        assertEquals(5, rows.size)
        assertEquals(BigDecimal("9223372036854775810"), rows[0].second)
        assertEquals(BigDecimal("3"), rows[1].second)
        assertEquals(BigDecimal.ZERO, rows[2].second)
        assertEquals(BigDecimal("4"), rows[4].second)
        assertEquals(
            BigDecimal("9223372036854775817"),
            rows.fold(BigDecimal.ZERO) { sum, it -> sum + it.second },
        )
    }

    @Test
    fun analyticsRangeIncludesBothDatesAndAllowsAtMost366Days() {
        val from = LocalDate.of(2024, 1, 1)
        assertTrue(validAnalyticsRange(from, from))
        assertTrue(validAnalyticsRange(from, from.plusDays(365)))
        assertFalse(validAnalyticsRange(from, from.plusDays(366)))
        assertFalse(validAnalyticsRange(from, from.minusDays(1)))
        assertFalse(validAnalyticsRange(LocalDate.of(9999, 12, 31), LocalDate.of(9999, 12, 31)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun reversedDateRangesAreRejected() {
        val date = LocalDate.of(2026, 12, 1)
        weeklySpending(date, date, emptyList())
    }
}
