package com.aleister09.challenge.core.domain.model

import java.time.Instant

/** The signed-in user. The access token stays in the data layer, so screens can never read it. */
data class Session(val user: User, val expiresAt: Instant)
