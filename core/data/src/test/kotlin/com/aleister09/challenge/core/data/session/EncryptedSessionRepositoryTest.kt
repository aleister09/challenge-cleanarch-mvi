package com.aleister09.challenge.core.data.session

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EncryptedSessionRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "session") }
    private val cipher = FakeSessionCipher()
    private val bankApi = LogoutOnlyBankApi()

    @Test
    fun `starts without a session`() = runTest {
        val repository = repository()

        assertThat(repository.session.first()).isNull()
        assertThat(repository.getToken()).isNull()
    }

    @Test
    fun `opens the session of the user who signed in`() = runTest {
        val repository = repository()

        val session = repository.open(LOGIN_A, EXPIRES_AT)

        assertThat(session).isEqualTo(SESSION_A)
        assertThat(repository.session.first()).isEqualTo(SESSION_A)
        assertThat(repository.getToken()).isEqualTo("token-a")
    }

    @Test
    fun `restores the session after a restart`() = runTest {
        repository().open(LOGIN_A, EXPIRES_AT)

        val restarted = repository()

        assertThat(restarted.session.first()).isEqualTo(SESSION_A)
        assertThat(restarted.getToken()).isEqualTo("token-a")
    }

    @Test
    fun `restores the last expiry after a restart`() = runTest {
        val repository = repository()
        repository.open(LOGIN_A, EXPIRES_AT)

        repository.extendSession(EXPIRES_AT.plusSeconds(60))

        val extended = SESSION_A.copy(expiresAt = EXPIRES_AT.plusSeconds(60))
        assertThat(repository.session.first()).isEqualTo(extended)
        assertThat(repository().session.first()).isEqualTo(extended)
    }

    @Test
    fun `does not open a session when it extends without one`() = runTest {
        val repository = repository()

        repository.extendSession(EXPIRES_AT)

        assertThat(repository.session.first()).isNull()
        assertThat(file.exists()).isFalse()
    }

    @Test
    fun `deletes everything on logout`() = runTest {
        val repository = repository()
        repository.open(LOGIN_A, EXPIRES_AT)

        repository.logout()

        assertThat(repository.session.first()).isNull()
        assertThat(repository.getToken()).isNull()
        assertThat(folder.root.list()).isEmpty()
        assertThat(cipher.hasKey).isFalse()
        assertThat(repository().session.first()).isNull()
    }

    @Test
    fun `closes the token in the server on logout`() = runTest {
        // The app was restarted, so the token comes from the file.
        repository().open(LOGIN_A, EXPIRES_AT)

        repository().logout()

        assertThat(bankApi.closedTokens).containsExactly("token-a")
    }

    @Test
    fun `closes the token even when the caller of logout is cancelled`() = runTest {
        val repository = repository()
        repository.open(LOGIN_A, EXPIRES_AT)

        val caller = launch { repository.logout() }
        runCurrentUntilLoggingOut(repository)
        caller.cancelAndJoin()

        assertThat(bankApi.closedTokens).containsExactly("token-a")
        assertThat(repository.session.first()).isNull()
    }

    @Test
    fun `closes the session of a rejected token without asking the server`() = runTest {
        val repository = repository()
        repository.open(LOGIN_A, EXPIRES_AT)

        repository.close("token-a")

        assertThat(repository.session.first()).isNull()
        assertThat(folder.root.list()).isEmpty()
        assertThat(bankApi.closedTokens).isEmpty()
    }

    @Test
    fun `keeps the session of B when the token of A is rejected late`() = runTest {
        val repository = repository()
        repository.open(LOGIN_B, EXPIRES_AT)

        repository.close("token-a")

        assertThat(repository.getToken()).isEqualTo("token-b")
        assertThat(repository().getToken()).isEqualTo("token-b")
    }

    @Test
    fun `leaves nothing of A when B signs in`() = runTest {
        val repository = repository()
        repository.open(LOGIN_A, EXPIRES_AT)
        repository.logout()

        repository.open(LOGIN_B, EXPIRES_AT)

        assertThat(repository.session.first()?.user?.id).isEqualTo(UserId("user-b"))
        assertThat(repository.getToken()).isEqualTo("token-b")
        assertThat(repository().getToken()).isEqualTo("token-b")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `tells every observer when the session changes`() = runTest {
        val repository = repository()
        val seen = mutableListOf<Session?>()
        backgroundScope.launch { repository.session.toList(seen) }
        runCurrent()

        repository.open(LOGIN_A, EXPIRES_AT)
        runCurrent()
        repository.logout()
        runCurrent()

        assertThat(seen).containsExactly(null, SESSION_A, null).inOrder()
    }

    @Test
    fun `never writes the token or the name without encryption`() = runTest {
        repository().open(LOGIN_A, EXPIRES_AT)

        val contents = file.readBytes().decodeToString()
        assertThat(contents).doesNotContain("token-a")
        assertThat(contents).doesNotContain("Ana")
    }

    @Test
    fun `deletes a damaged session and asks to sign in again`() = runTest {
        repository().open(LOGIN_A, EXPIRES_AT)
        file.writeText("damaged")

        assertThat(repository().session.first()).isNull()
        assertThat(file.exists()).isFalse()
    }

    @Test
    fun `keeps the session in memory when it cannot be written`() = runTest {
        val repository = repository()
        repository.open(LOGIN_A, EXPIRES_AT)
        cipher.isBroken = true

        repository.open(LOGIN_B, EXPIRES_AT)

        assertThat(repository.getToken()).isEqualTo("token-b")
        // The session of A must not come back after a restart.
        assertThat(file.exists()).isFalse()
    }

    @Test
    fun `does not reveal the token as text`() {
        assertThat(StoredSession("token-a", "user-a", "Ana", 0).toString()).isEqualTo("StoredSession(***)")
    }

    private fun TestScope.repository() =
        EncryptedSessionRepository(SessionFile(file, cipher), bankApi, StandardTestDispatcher(testScheduler))

    /** Stops halfway: the phone is clean and the server has not answered yet. */
    private suspend fun runCurrentUntilLoggingOut(repository: EncryptedSessionRepository) {
        while (!bankApi.isLoggingOut) yield()
        assertThat(repository.getToken()).isNull()
        assertThat(bankApi.closedTokens).isEmpty()
    }

    private class LogoutOnlyBankApi : BankApi {
        val closedTokens = mutableListOf<String>()
        var isLoggingOut = false
            private set

        override suspend fun login(username: String, password: String): Outcome<LoginResponse, BankError> =
            error("Not used")

        override suspend fun getTransactions(token: String): Outcome<List<TransactionDto>, BankError> =
            error("Not used")

        override suspend fun logout(token: String): Outcome<Unit, BankError> {
            isLoggingOut = true
            delay(ANSWER_MILLIS)
            closedTokens += token
            return Outcome.Success(Unit)
        }
    }

    private companion object {
        const val ANSWER_MILLIS = 100L
        val EXPIRES_AT: Instant = Instant.parse("2026-01-15T10:05:00Z")
        val LOGIN_A = LoginResponse("token-a", "user-a", "Ana")
        val LOGIN_B = LoginResponse("token-b", "user-b", "Luis")
        val SESSION_A = Session(User(UserId("user-a"), "Ana"), EXPIRES_AT)
    }
}
