package com.aleister09.challenge.feature.transactions.domain.usecase

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MutableClock
import com.aleister09.challenge.feature.transactions.domain.FakeTransactionsRepository
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.model.TransactionId
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetTransactionsUseCaseTest {
    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val transactionsRepository = FakeTransactionsRepository()
    private val getTransactions = GetTransactionsUseCase(transactionsRepository, sessionRepository, clock)

    @Test
    fun `returns the transactions of the user, newest first`() = runTest {
        signIn(USER_A)
        val oldest = transaction("1", USER_A, date = "2026-01-01T10:00:00Z")
        val newest = transaction("2", USER_A, date = "2026-01-03T10:00:00Z")
        val middle = transaction("3", USER_A, date = "2026-01-02T10:00:00Z")
        transactionsRepository.result = Outcome.Success(listOf(oldest, newest, middle))

        assertThat(getTransactions()).isEqualTo(Outcome.Success(listOf(newest, middle, oldest)))
    }

    @Test
    fun `orders transactions with the same date by id`() = runTest {
        signIn(USER_A)
        val first = transaction("1", USER_A)
        val second = transaction("2", USER_A)
        transactionsRepository.result = Outcome.Success(listOf(second, first))

        assertThat(getTransactions()).isEqualTo(Outcome.Success(listOf(first, second)))
    }

    @Test
    fun `returns an empty list when the user has no transactions`() = runTest {
        signIn(USER_A)

        assertThat(getTransactions()).isEqualTo(Outcome.Success(emptyList<Transaction>()))
    }

    @Test
    fun `fails when nobody is signed in`() = runTest {
        transactionsRepository.result = Outcome.Success(listOf(transaction("1", USER_A)))

        assertThat(getTransactions()).isEqualTo(NO_SESSION)
    }

    @Test
    fun `fails when the session has expired`() = runTest {
        signIn(USER_A)
        transactionsRepository.result = Outcome.Success(listOf(transaction("1", USER_A)))
        clock.advanceBy(Session.INACTIVITY_TIMEOUT)

        assertThat(getTransactions()).isEqualTo(NO_SESSION)
    }

    @Test
    fun `discards the whole response when one transaction belongs to another user`() = runTest {
        signIn(USER_A)
        transactionsRepository.result =
            Outcome.Success(listOf(transaction("1", USER_A), transaction("2", USER_B)))

        assertThat(getTransactions()).isEqualTo(Outcome.Failure(TransactionsError.OwnerMismatch))
    }

    @Test
    fun `discards the transactions of A when B signs in while they load`() = runTest {
        signIn(USER_A)
        transactionsRepository.result = Outcome.Success(listOf(transaction("1", USER_A)))
        transactionsRepository.whileLoading = {
            sessionRepository.logout()
            signIn(USER_B)
        }

        assertThat(getTransactions()).isEqualTo(NO_SESSION)
    }

    @Test
    fun `discards the transactions when the user signs out while they load`() = runTest {
        signIn(USER_A)
        transactionsRepository.result = Outcome.Success(listOf(transaction("1", USER_A)))
        transactionsRepository.whileLoading = { sessionRepository.logout() }

        assertThat(getTransactions()).isEqualTo(NO_SESSION)
    }

    @Test
    fun `returns the error of the repository`() = runTest {
        signIn(USER_A)
        transactionsRepository.result = Outcome.Failure(TransactionsError.Unavailable)

        assertThat(getTransactions()).isEqualTo(Outcome.Failure(TransactionsError.Unavailable))
    }

    private fun signIn(user: User) {
        sessionRepository.session.value = Session(user, expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT)
    }

    private fun transaction(id: String, owner: User, date: String = "2026-01-01T10:00:00Z") = Transaction(
        id = TransactionId(id),
        ownerId = owner.id,
        description = "Coffee",
        amount = Money(4_550),
        type = TransactionType.EXPENSE,
        date = Instant.parse(date),
    )

    private companion object {
        val USER_A = User(UserId("user-a"), "Ana")
        val USER_B = User(UserId("user-b"), "Luis")
        val NO_SESSION = Outcome.Failure(TransactionsError.NoSession)
    }
}
