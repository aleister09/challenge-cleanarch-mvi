package com.aleister09.challenge.feature.auth.domain.usecase

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MutableClock
import com.aleister09.challenge.feature.auth.domain.FakeAuthRepository
import com.aleister09.challenge.feature.auth.domain.FakeLoginAttemptsRepository
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.aleister09.challenge.feature.auth.domain.model.LoginAttempts
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Test

class LoginUseCaseTest {
    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val authRepository = FakeAuthRepository(sessionRepository, clock).apply {
        addAccount(USERNAME, PASSWORD, USER)
        addAccount(OTHER_USERNAME, PASSWORD, OTHER_USER)
    }
    private val attemptsRepository = FakeLoginAttemptsRepository()
    private val login = LoginUseCase(authRepository, attemptsRepository, clock)

    @Test
    fun `opens a session for the user with valid credentials`() = runTest {
        val result = login(USERNAME, PASSWORD)

        val session = sessionRepository.session.value
        assertThat(session?.user).isEqualTo(USER)
        assertThat(result).isEqualTo(Outcome.Success(session))
    }

    @Test
    fun `ignores case and surrounding spaces in the username`() = runTest {
        login("  Ana ", PASSWORD)

        assertThat(sessionRepository.session.value?.user).isEqualTo(USER)
    }

    @Test
    fun `asks for the missing credentials without counting an attempt`() = runTest {
        assertThat(login(" ", PASSWORD)).isEqualTo(MISSING)
        assertThat(login(USERNAME, "")).isEqualTo(MISSING)

        assertThat(attemptsRepository.get(USERNAME)).isEqualTo(LoginAttempts())
    }

    @Test
    fun `gives the same error for a wrong password and an unknown user`() = runTest {
        assertThat(login(USERNAME, WRONG_PASSWORD)).isEqualTo(INVALID)
        assertThat(login(UNKNOWN_USERNAME, WRONG_PASSWORD)).isEqualTo(INVALID)
    }

    @Test
    fun `locks the username on the fifth failure in a row`() = runTest {
        repeat(4) { assertThat(login(USERNAME, WRONG_PASSWORD)).isEqualTo(INVALID) }

        assertThat(login(USERNAME, WRONG_PASSWORD)).isEqualTo(lockedOut())
    }

    @Test
    fun `locks an unknown username too`() = runTest {
        repeat(4) { login(UNKNOWN_USERNAME, WRONG_PASSWORD) }

        assertThat(login(UNKNOWN_USERNAME, WRONG_PASSWORD)).isEqualTo(lockedOut())
    }

    @Test
    fun `counts different spellings of a username together`() = runTest {
        listOf("ana", "Ana", "ANA", " ana").forEach { login(it, WRONG_PASSWORD) }

        assertThat(login("ana ", WRONG_PASSWORD)).isEqualTo(lockedOut())
    }

    @Test
    fun `rejects the right password during the lockout`() = runTest {
        val lockout = lockedOut()
        lock(USERNAME)
        clock.advanceBy(LoginUseCase.LOCKOUT - Duration.ofSeconds(1))

        assertThat(login(USERNAME, PASSWORD)).isEqualTo(lockout)
        assertThat(sessionRepository.session.value).isNull()
    }

    @Test
    fun `allows login when the lockout ends`() = runTest {
        lock(USERNAME)
        clock.advanceBy(LoginUseCase.LOCKOUT)

        login(USERNAME, PASSWORD)

        assertThat(sessionRepository.session.value?.user).isEqualTo(USER)
    }

    @Test
    fun `starts the count again when the lockout ends`() = runTest {
        lock(USERNAME)
        clock.advanceBy(LoginUseCase.LOCKOUT)

        repeat(4) { assertThat(login(USERNAME, WRONG_PASSWORD)).isEqualTo(INVALID) }
        assertThat(login(USERNAME, WRONG_PASSWORD)).isEqualTo(lockedOut())
    }

    @Test
    fun `starts the count again after a successful login`() = runTest {
        repeat(4) { login(USERNAME, WRONG_PASSWORD) }
        login(USERNAME, PASSWORD)

        assertThat(login(USERNAME, WRONG_PASSWORD)).isEqualTo(INVALID)
    }

    @Test
    fun `does not lock other users`() = runTest {
        lock(USERNAME)

        login(OTHER_USERNAME, PASSWORD)

        assertThat(sessionRepository.session.value?.user).isEqualTo(OTHER_USER)
    }

    @Test
    fun `does not count an attempt when the password cannot be checked`() = runTest {
        login(USERNAME, WRONG_PASSWORD)
        authRepository.isUnavailable = true

        assertThat(login(USERNAME, PASSWORD)).isEqualTo(Outcome.Failure(LoginError.Unavailable))
        assertThat(attemptsRepository.get(USERNAME)).isEqualTo(LoginAttempts(failures = 1))
    }

    @Test
    fun `counts an attempt that is interrupted before it ends`() = runTest {
        authRepository.beforeLogin = { awaitCancellation() }

        val attempt = launch { login(USERNAME, WRONG_PASSWORD) }
        yield()
        attempt.cancel()

        assertThat(attemptsRepository.get(USERNAME)).isEqualTo(LoginAttempts(failures = 1))
    }

    private suspend fun lock(username: String) = repeat(LoginUseCase.MAX_FAILURES) { login(username, WRONG_PASSWORD) }

    private fun lockedOut() = Outcome.Failure(LoginError.LockedOut(clock.instant() + LoginUseCase.LOCKOUT))

    private companion object {
        const val USERNAME = "ana"
        const val OTHER_USERNAME = "luis"
        const val UNKNOWN_USERNAME = "nobody"
        const val PASSWORD = "correct-password"
        const val WRONG_PASSWORD = "wrong-password"
        val USER = User(UserId("user-a"), "Ana")
        val OTHER_USER = User(UserId("user-b"), "Luis")
        val MISSING = Outcome.Failure(LoginError.MissingCredentials)
        val INVALID = Outcome.Failure(LoginError.InvalidCredentials)
    }
}
