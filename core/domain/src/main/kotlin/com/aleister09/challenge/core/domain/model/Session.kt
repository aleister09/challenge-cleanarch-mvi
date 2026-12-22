package com.aleister09.challenge.core.domain.model

import java.time.Duration
import java.time.Instant

/** The signed-in user. The access token stays in the data layer, so screens can never read it. */
data class Session(val user: User, val expiresAt: Instant) {
    fun isActiveAt(now: Instant): Boolean = now < expiresAt

    companion object {
        /** How long a session stays open without activity. */
        val INACTIVITY_TIMEOUT: Duration = Duration.ofMinutes(5)
    }
}
