package com.aleister09.challenge.feature.transactions

import com.aleister09.challenge.core.data.PhoneDataLayer
import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.testing.MutableClock
import com.aleister09.challenge.feature.transactions.data.BankTransactionsRepository
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.usecase.GetTransactionsUseCase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Proves that a transaction of user A never reaches user B on the same phone.
 *
 * It joins the real pieces, from the use case to the JSON files. The tests of each piece check its
 * own rules; these check that the pieces keep the promise together.
 */
class UserIsolationTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock()

    @Test
    fun `gives each user their own 500 transactions, one after the other`() = runTest {
        val phone = phone()

        phone.signIn(ANA)
        val transactionsOfAna = phone.getTransactions().orFail()
        phone.sessionRepository.logout()
        phone.signIn(LUIS)
        val transactionsOfLuis = phone.getTransactions().orFail()

        assertThat(transactionsOfAna).hasSize(500)
        assertThat(transactionsOfLuis).hasSize(500)
        assertThat(transactionsOfAna.map { it.ownerId.value }.toSet()).containsExactly(ANA.id)
        assertThat(transactionsOfLuis.map { it.ownerId.value }.toSet()).containsExactly(LUIS.id)
        assertThat(transactionsOfLuis.map { it.id }).containsNoneIn(transactionsOfAna.map { it.id })
    }

    @Test
    fun `discards the transactions of A when B signs in while they load`() = runTest {
        val phone = phone()
        phone.signIn(ANA)
        val slowBank = SlowBank(phone.bankApi)
        val lateLoad = async { phone.getTransactions(slowBank) }
        slowBank.hasAnswer.await()

        phone.sessionRepository.logout()
        phone.signIn(LUIS)
        slowBank.deliver.complete(Unit)

        assertThat(lateLoad.await()).isEqualTo(NO_SESSION)
        assertThat(phone.getTransactions().orFail().map { it.ownerId.value }.toSet()).containsExactly(LUIS.id)
    }

    @Test
    fun `discards the transactions of A when A signs out while they load`() = runTest {
        val phone = phone()
        phone.signIn(ANA)
        val slowBank = SlowBank(phone.bankApi)
        val lateLoad = async { phone.getTransactions(slowBank) }
        slowBank.hasAnswer.await()

        phone.sessionRepository.logout()
        slowBank.deliver.complete(Unit)

        assertThat(lateLoad.await()).isEqualTo(NO_SESSION)
    }

    @Test
    fun `shows nothing to B when the bank sends the transactions of A by mistake`() = runTest {
        val phone = phone()
        phone.signIn(ANA)
        val answerForAna = phone.bankApi.getTransactions(checkNotNull(phone.sessionStorage.getToken()))
        phone.sessionRepository.logout()
        phone.signIn(LUIS)

        val confusedBank = object : BankApi by phone.bankApi {
            override suspend fun getTransactions(token: String) = answerForAna
        }

        assertThat(phone.getTransactions(confusedBank))
            .isEqualTo(Outcome.Failure(TransactionsError.OwnerMismatch))
    }

    @Test
    fun `makes the token of A useless after logout`() = runTest {
        val phone = phone()
        phone.signIn(ANA)
        val tokenOfAna = checkNotNull(phone.sessionStorage.getToken())

        phone.sessionRepository.logout()
        phone.signIn(LUIS)

        assertThat(phone.bankApi.getTransactions(tokenOfAna)).isEqualTo(Outcome.Failure(BankError.Unauthorized))
    }

    @Test
    fun `restores only the session of B after a restart`() = runTest {
        val phone = phone()
        phone.signIn(ANA)
        phone.sessionRepository.logout()
        phone.signIn(LUIS)

        val transactions = phone.restart().getTransactions().orFail()

        assertThat(transactions.map { it.ownerId.value }.toSet()).containsExactly(LUIS.id)
    }

    @Test
    fun `gives nothing after a logout and a restart`() = runTest {
        val phone = phone()
        phone.signIn(ANA)
        phone.sessionRepository.logout()

        val restarted = phone.restart()
        assertThat(restarted.sessionRepository.session.first()).isNull()
        assertThat(restarted.getTransactions()).isEqualTo(NO_SESSION)
    }

    @Test
    fun `gives nothing when the session of A has expired`() = runTest {
        val phone = phone()
        phone.signIn(ANA)

        clock.advanceBy(Session.INACTIVITY_TIMEOUT)

        assertThat(phone.getTransactions()).isEqualTo(NO_SESSION)
        assertThat(phone.restart().getTransactions()).isEqualTo(NO_SESSION)
    }

    private fun TestScope.phone() = PhoneDataLayer(folder.root, clock, StandardTestDispatcher(testScheduler))

    private suspend fun PhoneDataLayer.signIn(user: DemoUser) {
        val response = bankApi.login(user.username, user.password).orFail()
        sessionStorage.open(response, clock.instant() + Session.INACTIVITY_TIMEOUT)
    }

    /** Loads the transactions like the app does. A test can put another [bank] in the middle. */
    private suspend fun PhoneDataLayer.getTransactions(
        bank: BankApi = bankApi,
    ): Outcome<List<Transaction>, TransactionsError> {
        val repository = BankTransactionsRepository(bank, sessionStorage, dispatcher)
        return GetTransactionsUseCase(repository, sessionRepository, clock)()
    }

    private fun <T> Outcome<T, *>.orFail(): T = when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> throw AssertionError("Unexpected failure: $error")
    }

    /** Has the answer ready, but delivers it only when the test says so. */
    private class SlowBank(private val bank: BankApi) : BankApi by bank {
        val hasAnswer = CompletableDeferred<Unit>()
        val deliver = CompletableDeferred<Unit>()

        override suspend fun getTransactions(token: String): Outcome<List<TransactionDto>, BankError> {
            val answer = bank.getTransactions(token)
            hasAnswer.complete(Unit)
            deliver.await()
            return answer
        }
    }

    private class DemoUser(val id: String, val username: String, val password: String)

    private companion object {
        val NO_SESSION = Outcome.Failure(TransactionsError.NoSession)
        val ANA = DemoUser("user-1", "ana", "Ana-Demo-2026")
        val LUIS = DemoUser("user-2", "luis", "Luis-Demo-2026")
    }
}
