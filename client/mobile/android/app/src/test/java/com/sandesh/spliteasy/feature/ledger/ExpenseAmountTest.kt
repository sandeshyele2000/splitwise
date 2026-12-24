package com.sandesh.spliteasy.feature.ledger

import com.sandesh.spliteasy.data.remote.dto.ExpenseParticipant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class ExpenseAmountTest {
    @Test
    fun convertsSupportedCurrenciesWithoutRounding() {
        assertEquals(1234L, parseMinorUnits("12.34", "USD", Locale.US))
        assertEquals(1234L, parseMinorUnits("12,34", "EUR", Locale.GERMANY))
        assertEquals(1234L, parseMinorUnits("1234", "JPY", Locale.JAPAN))
        assertNull(parseMinorUnits("12.01", "JPY", Locale.JAPAN))
        assertNull(parseMinorUnits("12.345", "USD", Locale.US))
        assertNull(parseMinorUnits("10000000000.01", "USD", Locale.US))
    }

    @Test
    fun previewUsesTheBackendsTieBreakAndPreservesTheTotal() {
        val equal = listOf(ExpenseParticipant(9), ExpenseParticipant(2))
        assertEquals(listOf(50L, 51L), splitAmounts(101L, equal))
        val percentage = equal.map { it.copy(basisPoints = 5_000) }
        assertEquals(listOf(50L, 51L), splitAmounts(101L, percentage))
    }
}
