package com.sandesh.spliteasy.core.money

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatterTest {
    @Test
    fun formatsMinorUnitsWithoutFloatingPointRounding() {
        assertEquals("\$123.45", formatMoney(12345, "USD", Locale.US))
        assertEquals("\$0.00", formatMoney(0, "USD", Locale.US))
        assertEquals("\$92,233,720,368,547,758.07", formatMoney(Long.MAX_VALUE, "USD", Locale.US))
    }

    @Test
    fun yenHasNoFractionalMinorUnits() {
        assertEquals("¥12,345", formatMoney(12345, "JPY", Locale.US))
    }
}
