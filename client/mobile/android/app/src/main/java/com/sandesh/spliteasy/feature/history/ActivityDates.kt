package com.sandesh.spliteasy.feature.history

import java.time.LocalDate
import java.time.ZoneId

/** Inclusive start, exclusive end. A local day can have 23 or 25 hours. */
internal fun activityDayBounds(date: LocalDate, zone: ZoneId): Pair<String, String> =
    date.atStartOfDay(zone).toInstant().toString() to
        date.plusDays(1).atStartOfDay(zone).toInstant().toString()
