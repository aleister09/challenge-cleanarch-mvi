package com.aleister09.challenge.navigation

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MainDispatcherRule
import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import kotlin.time.toKotlinDuration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NavigationViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val viewModel = NavigationViewModel(ObserveSessionUseCase(sessionRepository, clock))

    @Test
    fun `starts with the splash`() {
        assertThat(viewModel.backStack).containsExactly(Route.Splash)
    }

    @Test
    fun `login leaves nothing behind`() {
        viewModel.openLogin()

        assertThat(viewModel.backStack).containsExactly(Route.Login)
    }

    @Test
    fun `the transactions leave nothing behind`() {
        viewModel.openLogin()
        openSession("user-a")
        viewModel.openTransactions()

        assertThat(viewModel.backStack).containsExactly(Route.Transactions)
    }

    @Test
    fun `closing the session goes to login without the transactions behind`() {
        openSession("user-a")
        viewModel.openTransactions()

        closeSession()

        assertThat(viewModel.backStack).containsExactly(Route.Login)
    }

    @Test
    fun `an expired session goes to login`() = runTest {
        openSession("user-a")
        viewModel.openTransactions()

        wait(Session.INACTIVITY_TIMEOUT - Duration.ofSeconds(1))
        assertThat(viewModel.backStack).containsExactly(Route.Transactions)

        wait(Duration.ofSeconds(1))
        assertThat(viewModel.backStack).containsExactly(Route.Login)
    }

    @Test
    fun `the transactions do not stay open without a session`() {
        viewModel.openTransactions()

        assertThat(viewModel.backStack).containsExactly(Route.Login)
    }

    @Test
    fun `the next user stays until their own session closes`() {
        openSession("user-a")
        viewModel.openTransactions()
        closeSession()

        openSession("user-b")
        viewModel.openTransactions()
        assertThat(viewModel.backStack).containsExactly(Route.Transactions)

        closeSession()
        assertThat(viewModel.backStack).containsExactly(Route.Login)
    }

    private fun openSession(id: String) {
        sessionRepository.session.value = Session(
            user = User(UserId(id), name = id),
            expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT,
        )
    }

    private fun closeSession() {
        sessionRepository.session.value = null
    }

    /** Moves the clock and the coroutine delays together. */
    private fun TestScope.wait(duration: Duration) {
        clock.advanceBy(duration)
        advanceTimeBy(duration.toKotlinDuration())
        runCurrent()
    }
}
