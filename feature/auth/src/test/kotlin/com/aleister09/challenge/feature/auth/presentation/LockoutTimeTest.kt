package com.aleister09.challenge.feature.auth.presentation

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

class LockoutTimeTest {
    @Test
    fun `a time between two minutes moves to the next one`() {
        assertThat(Instant.parse("2026-01-15T10:05:00.001Z").roundUpToMinute())
            .isEqualTo(Instant.parse("2026-01-15T10:06:00Z"))
    }

    @Test
    fun `a full minute stays the same`() {
        val minute = Instant.parse("2026-01-15T10:05:00Z")

        assertThat(minute.roundUpToMinute()).isEqualTo(minute)
    }
}
