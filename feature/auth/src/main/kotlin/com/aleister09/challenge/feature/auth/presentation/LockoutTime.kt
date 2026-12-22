package com.aleister09.challenge.feature.auth.presentation

import java.time.Instant
import java.time.temporal.ChronoUnit

/** The first full minute when login works again. Rounding down would invite the user to try too early. */
internal fun Instant.roundUpToMinute(): Instant {
    val minute = truncatedTo(ChronoUnit.MINUTES)
    return if (minute == this) this else minute.plus(1, ChronoUnit.MINUTES)
}
