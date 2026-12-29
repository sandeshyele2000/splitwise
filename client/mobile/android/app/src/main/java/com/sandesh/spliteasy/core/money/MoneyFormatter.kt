package com.sandesh.spliteasy.core.money

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

fun formatMoney(
    minorUnits: Long,
    currencyCode: String,
    locale: Locale = Locale.getDefault(),
): String = formatMoney(BigDecimal.valueOf(minorUnits), currencyCode, locale)

fun formatMoney(
    minorUnits: BigDecimal,
    currencyCode: String,
    locale: Locale = Locale.getDefault(),
): String {
    val currency = Currency.getInstance(currencyCode)
    val digits = currency.defaultFractionDigits
    return NumberFormat.getCurrencyInstance(locale)
        .apply {
            this.currency = currency
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        .format(minorUnits.movePointLeft(digits))
}
