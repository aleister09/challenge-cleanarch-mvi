package com.aleister09.challenge.feature.auth.domain

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.aleister09.challenge.feature.auth.domain.repository.AuthRepository
import java.time.Clock
import java.time.Duration

/** Keeps accounts in memory and opens the session in [sessionRepository]. Add accounts with [addAccount]. */
class FakeAuthRepository(private val sessionRepository: FakeSessionRepository, private val clock: Clock) :
    AuthRepository {
    private class Account(val user: User, val password: String)

    private val accounts = mutableMapOf<String, Account>()

    /** When true, every login fails without checking the password. */
    var isUnavailable = false

    /** Runs before each login is checked. A test can suspend here to stop a login halfway. */
    var beforeLogin: suspend () -> Unit = {}

    fun addAccount(username: String, password: String, user: User) {
        accounts[username] = Account(user, password)
    }

    override suspend fun login(username: String, password: String): Outcome<Session, LoginError> {
        beforeLogin()
        if (isUnavailable) return Outcome.Failure(LoginError.Unavailable)

        val account = accounts[username]?.takeIf { it.password == password }
            ?: return Outcome.Failure(LoginError.InvalidCredentials)
        val session = Session(account.user, expiresAt = clock.instant() + SESSION_DURATION)
        sessionRepository.session.value = session
        return Outcome.Success(session)
    }

    private companion object {
        val SESSION_DURATION: Duration = Duration.ofMinutes(5)
    }
}
