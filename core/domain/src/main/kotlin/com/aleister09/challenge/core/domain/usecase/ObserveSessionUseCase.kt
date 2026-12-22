package com.aleister09.challenge.core.domain.usecase

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.repository.SessionRepository
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext

/** Emits the active session, or null when nobody is signed in. An expired session is closed and never emitted. */
class ObserveSessionUseCase
@Inject
constructor(
    private val sessionRepository: SessionRepository,
    private val clock: Clock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<Session?> = sessionRepository.session
        .transformLatest { session ->
            if (session != null) {
                if (session.isActiveAt(clock.instant())) emit(session)
                waitUntilExpired(session)
                // Closing the session emits a new value, which cancels this block before logout ends.
                withContext(NonCancellable) { sessionRepository.logout() }
            }
            emit(null)
        }
        .distinctUntilChanged()

    /** Checks the clock again after each wait, because a wait can end before the clock reaches the expiry. */
    private suspend fun waitUntilExpired(session: Session) {
        var now = clock.instant()
        while (session.isActiveAt(now)) {
            delay(Duration.between(now, session.expiresAt).toMillis().coerceAtLeast(1))
            now = clock.instant()
        }
    }
}
