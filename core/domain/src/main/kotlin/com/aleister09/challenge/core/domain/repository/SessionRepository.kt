package com.aleister09.challenge.core.domain.repository

import com.aleister09.challenge.core.domain.model.Session
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** The open session. It lives in core because every feature depends on who is signed in. */
interface SessionRepository {
    /** The stored session, or null when nobody is signed in. It can be expired: use cases check the time. */
    val session: Flow<Session?>

    /** Moves the expiry of the open session to [expiresAt]. Does nothing when nobody is signed in. */
    suspend fun extendSession(expiresAt: Instant)

    /** Closes the session and deletes everything stored for it. */
    suspend fun logout()
}
