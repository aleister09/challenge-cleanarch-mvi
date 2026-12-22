package com.aleister09.challenge.core.domain.usecase

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.repository.SessionRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Call it when the user does something, so that the inactivity time starts again. */
class ExtendSessionUseCase
@Inject
constructor(
    private val sessionRepository: SessionRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke() {
        val session = sessionRepository.session.first() ?: return
        val now = clock.instant()
        if (session.isActiveAt(now)) {
            sessionRepository.extendSession(now + Session.INACTIVITY_TIMEOUT)
        } else {
            // Activity after the expiry must not bring the session back.
            sessionRepository.logout()
        }
    }
}
