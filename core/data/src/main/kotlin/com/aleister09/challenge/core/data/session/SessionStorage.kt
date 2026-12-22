package com.aleister09.challenge.core.data.session

import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.domain.model.Session
import java.time.Instant

/** The part of the session that only repositories use. Everything else reads `SessionRepository`, without the token. */
interface SessionStorage {
    /** Stores the session of a user who has just signed in. It replaces the previous one. */
    suspend fun open(response: LoginResponse, expiresAt: Instant): Session

    /** The token of the open session, or null when nobody is signed in. */
    suspend fun getToken(): String?

    /**
     * Deletes the session of [token], after the bank rejected it.
     *
     * It does nothing when another session is open, so a late answer for A cannot close the session of B.
     */
    suspend fun close(token: String)
}
