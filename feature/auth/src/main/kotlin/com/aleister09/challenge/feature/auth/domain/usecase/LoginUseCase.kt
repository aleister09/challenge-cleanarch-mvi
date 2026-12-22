package com.aleister09.challenge.feature.auth.domain.usecase

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.aleister09.challenge.feature.auth.domain.model.LoginAttempts
import com.aleister09.challenge.feature.auth.domain.repository.AuthRepository
import com.aleister09.challenge.feature.auth.domain.repository.LoginAttemptsRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** Signs a user in, and blocks the username for [LOCKOUT] after [MAX_FAILURES] failed attempts in a row. */
class LoginUseCase
@Inject
constructor(
    private val authRepository: AuthRepository,
    private val attemptsRepository: LoginAttemptsRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(username: String, password: String): Outcome<Session, LoginError> {
        if (username.isBlank() || password.isBlank()) return Outcome.Failure(LoginError.MissingCredentials)

        // One spelling per user, so that changing the case does not give extra attempts.
        val normalizedUsername = username.trim().lowercase()
        val now = clock.instant()
        val previous = attemptsRepository.get(normalizedUsername)
        previous.lockedUntil?.let { until ->
            if (now < until) return Outcome.Failure(LoginError.LockedOut(until))
        }

        // The attempt counts before the check, so that closing the app halfway does not make it free.
        val current = previous.withNewFailure(now)
        attemptsRepository.save(normalizedUsername, current)

        val result = authRepository.login(normalizedUsername, password)
        return when (result) {
            is Outcome.Success -> {
                attemptsRepository.clear(normalizedUsername)
                result
            }

            is Outcome.Failure if result.error == LoginError.InvalidCredentials -> {
                current.lockedUntil?.let { Outcome.Failure(LoginError.LockedOut(it)) } ?: result
            }

            is Outcome.Failure -> {
                // The password was never checked, so the attempt does not count.
                attemptsRepository.save(normalizedUsername, previous)
                result
            }
        }
    }

    /** An expired lockout starts the count again. */
    private fun LoginAttempts.withNewFailure(now: Instant): LoginAttempts {
        val newFailures = if (lockedUntil == null) failures + 1 else 1
        return LoginAttempts(
            failures = newFailures,
            lockedUntil = if (newFailures >= MAX_FAILURES) now + LOCKOUT else null,
        )
    }

    companion object {
        const val MAX_FAILURES = 5
        val LOCKOUT: Duration = Duration.ofMinutes(5)
    }
}
