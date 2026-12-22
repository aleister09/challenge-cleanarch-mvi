package com.aleister09.challenge.feature.transactions.data

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.data.bank.model.TransactionTypeDto
import com.aleister09.challenge.core.data.session.SessionStorage
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.model.TransactionId
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BankTransactionsRepositoryTest {
    private val sessionStorage = FakeSessionStorage()
    private val bankApi = FakeTransactionsApi()

    @Test
    fun `asks for nothing when nobody is signed in`() = runTest {
        sessionStorage.token = null

        assertThat(repository().getTransactions()).isEqualTo(NO_SESSION)
        assertThat(bankApi.usedTokens).isEmpty()
    }

    @Test
    fun `asks with the token of the open session`() = runTest {
        val repository = repository()
        repository.getTransactions()

        sessionStorage.token = "token-b"
        repository.getTransactions()

        assertThat(bankApi.usedTokens).containsExactly("token-a", "token-b").inOrder()
    }

    @Test
    fun `turns every field into the domain model`() = runTest {
        bankApi.result = Outcome.Success(
            listOf(INCOME, INCOME.copy(id = "tx-2", ownerId = "user-b", type = TransactionTypeDto.EXPENSE)),
        )

        val income = Transaction(
            id = TransactionId("tx-1"),
            ownerId = UserId("user-a"),
            description = "Salary",
            amount = Money(123_456),
            type = TransactionType.INCOME,
            date = Instant.parse("2026-01-15T10:00:00Z"),
        )
        // The owner arrives as the bank sent it. The use case is the one that rejects it.
        val expense = income.copy(
            id = TransactionId("tx-2"),
            ownerId = UserId("user-b"),
            type = TransactionType.EXPENSE,
        )
        assertThat(repository().getTransactions()).isEqualTo(Outcome.Success(listOf(income, expense)))
    }

    @Test
    fun `closes the session when the bank rejects its token`() = runTest {
        bankApi.result = Outcome.Failure(BankError.Unauthorized)

        assertThat(repository().getTransactions()).isEqualTo(NO_SESSION)
        assertThat(sessionStorage.token).isNull()
    }

    @Test
    fun `keeps the session of B when the bank rejects the token of A late`() = runTest {
        bankApi.result = Outcome.Failure(BankError.Unauthorized)
        bankApi.beforeAnswer = { sessionStorage.token = "token-b" }

        assertThat(repository().getTransactions()).isEqualTo(NO_SESSION)
        assertThat(sessionStorage.token).isEqualTo("token-b")
    }

    @Test
    fun `reports other bank errors as unavailable, and keeps the session`() = runTest {
        bankApi.result = Outcome.Failure(BankError.Unavailable)

        assertThat(repository().getTransactions()).isEqualTo(UNAVAILABLE)
        assertThat(sessionStorage.token).isEqualTo("token-a")
    }

    @Test
    fun `discards the whole list when one record cannot be read`() = runTest {
        val damaged = listOf(INCOME.copy(date = "yesterday"), INCOME.copy(amountCents = 0))

        damaged.forEach { record ->
            bankApi.result = Outcome.Success(listOf(INCOME, record))
            assertThat(repository().getTransactions()).isEqualTo(UNAVAILABLE)
        }
    }

    private fun TestScope.repository() =
        BankTransactionsRepository(bankApi, sessionStorage, StandardTestDispatcher(testScheduler))

    private class FakeTransactionsApi : BankApi {
        val usedTokens = mutableListOf<String>()
        var result: Outcome<List<TransactionDto>, BankError> = Outcome.Success(emptyList())
        var beforeAnswer: () -> Unit = {}

        override suspend fun getTransactions(token: String): Outcome<List<TransactionDto>, BankError> {
            usedTokens += token
            beforeAnswer()
            return result
        }

        override suspend fun login(username: String, password: String): Outcome<LoginResponse, BankError> =
            error("Not used")

        override suspend fun logout(token: String): Outcome<Unit, BankError> = error("Not used")
    }

    private class FakeSessionStorage : SessionStorage {
        var token: String? = "token-a"

        override suspend fun open(response: LoginResponse, expiresAt: Instant): Session = error("Not used")

        override suspend fun getToken(): String? = token

        override suspend fun close(token: String) {
            if (this.token == token) this.token = null
        }
    }

    private companion object {
        val NO_SESSION = Outcome.Failure(TransactionsError.NoSession)
        val UNAVAILABLE = Outcome.Failure(TransactionsError.Unavailable)
        val INCOME = TransactionDto(
            id = "tx-1",
            ownerId = "user-a",
            description = "Salary",
            amountCents = 123_456,
            type = TransactionTypeDto.INCOME,
            date = "2026-01-15T10:00:00Z",
        )
    }
}
