package com.aleister09.challenge.core.domain.usecase

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Test

class LogoutUseCaseTest {
    private val sessionRepository = FakeSessionRepository()
    private val logout = LogoutUseCase(sessionRepository)

    @Test
    fun `closes the session`() = runTest {
        sessionRepository.session.value =
            Session(User(UserId("user-a"), "Ana"), expiresAt = Instant.parse("2026-01-15T10:05:00Z"))

        logout()

        assertThat(sessionRepository.session.value).isNull()
    }
}
