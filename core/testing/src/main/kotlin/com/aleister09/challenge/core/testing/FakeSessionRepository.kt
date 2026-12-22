package com.aleister09.challenge.core.testing

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.repository.SessionRepository
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Keeps the session in memory. A test can set [session] directly. */
class FakeSessionRepository : SessionRepository {
    override val session = MutableStateFlow<Session?>(null)

    override suspend fun extendSession(expiresAt: Instant) {
        session.update { it?.copy(expiresAt = expiresAt) }
    }

    override suspend fun logout() {
        session.value = null
    }
}
