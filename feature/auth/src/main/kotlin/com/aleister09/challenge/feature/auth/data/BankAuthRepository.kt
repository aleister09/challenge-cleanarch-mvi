package com.aleister09.challenge.feature.auth.data

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.session.SessionStorage
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.aleister09.challenge.feature.auth.domain.repository.AuthRepository
import java.time.Clock
import javax.inject.Inject

/** Signs in with the bank and stores the session that it returns. */
internal class BankAuthRepository
@Inject
constructor(
    private val bankApi: BankApi,
    private val sessionStorage: SessionStorage,
    private val clock: Clock,
) : AuthRepository {
    override suspend fun login(username: String, password: String): Outcome<Session, LoginError> =
        when (val result = bankApi.login(username, password)) {
            is Outcome.Success -> {
                val expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT
                Outcome.Success(sessionStorage.open(result.value, expiresAt))
            }

            is Outcome.Failure -> Outcome.Failure(result.error.toLoginError())
        }

    private fun BankError.toLoginError(): LoginError = when (this) {
        BankError.InvalidCredentials -> LoginError.InvalidCredentials

        // A login sends no token, so a rejected one means that the server is not working as expected.
        BankError.Unauthorized, BankError.Unavailable -> LoginError.Unavailable
    }
}
