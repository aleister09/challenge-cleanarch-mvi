package com.aleister09.challenge.feature.auth.domain.model

import java.time.Instant

/** The failed logins in a row for one username. [lockedUntil] is null while login is allowed. */
data class LoginAttempts(val failures: Int = 0, val lockedUntil: Instant? = null)
