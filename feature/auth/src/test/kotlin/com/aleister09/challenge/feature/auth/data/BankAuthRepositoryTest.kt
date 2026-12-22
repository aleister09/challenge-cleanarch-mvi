package com.aleister09.challenge.feature.auth.data

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.data.session.SessionStorage
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.testing.MutableClock
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BankAuthRepositoryTest {
    private val clock = MutableClock()
    private val bankApi = FakeLoginApi()
    private val sessionStorage = FakeSessionStorage()
    private val repository = BankAuthRepository(bankApi, sessionStorage, clock)

    @Test
    fun `opens a session that expires after the inactivity time`() = runTest {
        val result = repository.login("ana", "Pass-A")

        val expected = Session(User(UserId("user-a"), "Ana"), clock.instant() + Session.INACTIVITY_TIMEOUT)
        assertThat(result).isEqualTo(Outcome.Success(expected))
        assertThat(sessionStorage.getToken()).isEqualTo("token-a")
    }

    @Test
    fun `turns each bank error into a login error, without opening a session`() = runTest {
        val expected = mapOf(
            BankError.InvalidCredentials to LoginError.InvalidCredentials,
            BankError.Unauthorized to LoginError.Unavailable,
            BankError.Unavailable to LoginError.Unavailable,
        )

        expected.forEach { (bankError, loginError) ->
            bankApi.error = bankError
            assertThat(repository.login("ana", "Pass-A")).isEqualTo(Outcome.Failure(loginError))
        }
        assertThat(sessionStorage.getToken()).isNull()
    }

    private class FakeLoginApi : BankApi {
        var error: BankError? = null

        override suspend fun login(username: String, password: String): Outcome<LoginResponse, BankError> =
            error?.let { Outcome.Failure(it) } ?: Outcome.Success(LoginResponse("token-a", "user-a", "Ana"))

        override suspend fun logout(token: String): Outcome<Unit, BankError> = error("Not used")

        override suspend fun getTransactions(token: String): Outcome<List<TransactionDto>, BankError> =
            error("Not used")
    }

    private class FakeSessionStorage : SessionStorage {
        private var token: String? = null

        override suspend fun open(response: LoginResponse, expiresAt: Instant): Session {
            token = response.token
            return Session(User(UserId(response.userId), response.userName), expiresAt)
        }

        override suspend fun getToken(): String? = token

        override suspend fun close(token: String) = error("Not used")
    }
}
