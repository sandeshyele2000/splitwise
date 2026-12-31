package com.sandesh.spliteasy.feature.ledger

import java.util.Locale

internal fun normalizeCategoryDetail(value: String): String =
    value
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .joinToString(" ")
        .lowercase(Locale.ROOT)
