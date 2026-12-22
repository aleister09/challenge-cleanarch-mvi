package com.aleister09.challenge.feature.transactions.presentation

import app.cash.turbine.test
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.domain.usecase.LogoutUseCase
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MainDispatcherRule
import com.aleister09.challenge.core.testing.MutableClock
import com.aleister09.challenge.feature.transactions.domain.FakeTransactionsRepository
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.testTransaction
import com.aleister09.challenge.feature.transactions.domain.usecase.GetTransactionsUseCase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class TransactionsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val transactionsRepository = FakeTransactionsRepository()

    @Test
    fun `opening the screen loads the transactions of the user`() = runTest {
        signIn(ANA)
        val bankAnswers = CompletableDeferred<Unit>()
        transactionsRepository.whileLoading = { bankAnswers.await() }
        transactionsRepository.result = Outcome.Success(TRANSACTIONS)

        openScreen().state.test {
            assertThat(awaitItem()).isEqualTo(TransactionsState(userName = "Ana"))

            bankAnswers.complete(Unit)
            assertThat(awaitItem())
                .isEqualTo(TransactionsState(userName = "Ana", content = TransactionsContent.Loaded(TRANSACTIONS)))
        }
    }

    @Test
    fun `a user without transactions sees the empty state`() {
        signIn(ANA)

        assertThat(openScreen().state.value.content).isEqualTo(TransactionsContent.Empty)
    }

    @Test
    fun `a transaction of another user shows an error and none of the list`() {
        signIn(ANA)
        transactionsRepository.result =
            Outcome.Success(TRANSACTIONS + testTransaction(id = "3", ownerId = LUIS.id))

        assertThat(openScreen().state.value.content)
            .isEqualTo(TransactionsContent.Failed(TransactionsError.OwnerMismatch))
    }

    @Test
    fun `retry after an error loads the list again`() = runTest {
        signIn(ANA)
        transactionsRepository.result = Outcome.Failure(TransactionsError.Unavailable)
        val viewModel = openScreen()
        val bankAnswers = CompletableDeferred<Unit>()
        transactionsRepository.whileLoading = { bankAnswers.await() }
        transactionsRepository.result = Outcome.Success(TRANSACTIONS)

        viewModel.state.test {
            assertThat(awaitItem().content).isEqualTo(TransactionsContent.Failed(TransactionsError.Unavailable))

            viewModel.onIntent(TransactionsIntent.Retry)
            assertThat(awaitItem().content).isEqualTo(TransactionsContent.Loading)

            bankAnswers.complete(Unit)
            assertThat(awaitItem().content).isEqualTo(TransactionsContent.Loaded(TRANSACTIONS))
        }
        viewModel.effects.test { expectNoEvents() }
    }

    @Test
    fun `a retry while the list loads is ignored`() {
        signIn(ANA)
        var loads = 0
        transactionsRepository.whileLoading = {
            loads++
            CompletableDeferred<Unit>().await()
        }

        val viewModel = openScreen()
        viewModel.onIntent(TransactionsIntent.Retry)

        assertThat(loads).isEqualTo(1)
    }

    @Test
    fun `a session that closes while the list loads opens login once`() = runTest {
        signIn(ANA)
        transactionsRepository.result = Outcome.Success(TRANSACTIONS)
        transactionsRepository.whileLoading = { sessionRepository.logout() }

        val viewModel = openScreen()

        assertThat(viewModel.state.value.content).isEqualTo(TransactionsContent.Loading)
        viewModel.effects.test {
            assertThat(awaitItem()).isEqualTo(TransactionsEffect.NavigateToLogin)
            expectNoEvents()
        }
    }

    @Test
    fun `logout closes the session and removes the transactions`() {
        signIn(ANA)
        transactionsRepository.result = Outcome.Success(TRANSACTIONS)
        val viewModel = openScreen()

        viewModel.onIntent(TransactionsIntent.Logout)

        assertThat(sessionRepository.session.value).isNull()
        assertThat(viewModel.state.value).isEqualTo(TransactionsState())
    }

    @Test
    fun `a list that arrives after logout is not shown`() {
        signIn(ANA)
        val bankAnswers = CompletableDeferred<Unit>()
        transactionsRepository.whileLoading = { bankAnswers.await() }
        transactionsRepository.result = Outcome.Success(TRANSACTIONS)
        val viewModel = openScreen()

        viewModel.onIntent(TransactionsIntent.Logout)
        bankAnswers.complete(Unit)

        assertThat(viewModel.state.value).isEqualTo(TransactionsState())
    }

    @Test
    fun `the text of the state does not show the transactions`() {
        signIn(ANA)
        transactionsRepository.result = Outcome.Success(TRANSACTIONS)

        val text = openScreen().state.value.toString()

        assertThat(text).contains("Transaction(***)")
        assertThat(text).doesNotContain(TRANSACTIONS.first().description)
    }

    private fun openScreen() = TransactionsViewModel(
        ObserveSessionUseCase(sessionRepository, clock),
        GetTransactionsUseCase(transactionsRepository, sessionRepository, clock),
        LogoutUseCase(sessionRepository),
    )

    private fun signIn(user: User) {
        sessionRepository.session.value = Session(user, expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT)
    }

    private companion object {
        val ANA = User(UserId("user-a"), "Ana")
        val LUIS = User(UserId("user-b"), "Luis")
        val TRANSACTIONS = listOf(testTransaction(id = "1"), testTransaction(id = "2"))
    }
}
