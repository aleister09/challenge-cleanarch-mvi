package com.aleister09.challenge.core.domain.usecase

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ExtendSessionUseCaseTest {
    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val extendSession = ExtendSessionUseCase(sessionRepository, clock)
    private val session =
        Session(User(UserId("user-a"), "Ana"), expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT)

    @Test
    fun `starts the inactivity time again`() = runTest {
        sessionRepository.session.value = session
        clock.advanceBy(Duration.ofMinutes(4))

        extendSession()

        val expected = session.copy(expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT)
        assertThat(sessionRepository.session.value).isEqualTo(expected)
    }

    @Test
    fun `closes an expired session instead of extending it`() = runTest {
        sessionRepository.session.value = session
        clock.advanceBy(Session.INACTIVITY_TIMEOUT)

        extendSession()

        assertThat(sessionRepository.session.value).isNull()
    }

    @Test
    fun `does nothing when nobody is signed in`() = runTest {
        extendSession()

        assertThat(sessionRepository.session.value).isNull()
    }
}
