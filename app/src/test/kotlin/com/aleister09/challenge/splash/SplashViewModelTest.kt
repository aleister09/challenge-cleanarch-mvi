package com.aleister09.challenge.splash

import app.cash.turbine.test
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MainDispatcherRule
import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class SplashViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val viewModel = SplashViewModel(ObserveSessionUseCase(sessionRepository, clock))

    @Test
    fun `goes to login when nobody is signed in`() = runTest {
        viewModel.onIntent(SplashIntent.CheckSession)

        viewModel.effects.test { assertThat(awaitItem()).isEqualTo(SplashEffect.NavigateToLogin) }
    }

    @Test
    fun `goes to the transactions with an active session`() = runTest {
        openSession()

        viewModel.onIntent(SplashIntent.CheckSession)

        viewModel.effects.test { assertThat(awaitItem()).isEqualTo(SplashEffect.NavigateToTransactions) }
    }

    @Test
    fun `goes to login and closes the session when it has expired`() = runTest {
        openSession()
        clock.advanceBy(Session.INACTIVITY_TIMEOUT)

        viewModel.onIntent(SplashIntent.CheckSession)

        viewModel.effects.test { assertThat(awaitItem()).isEqualTo(SplashEffect.NavigateToLogin) }
        assertThat(sessionRepository.session.value).isNull()
    }

    @Test
    fun `navigates once even if the screen asks again`() = runTest {
        viewModel.onIntent(SplashIntent.CheckSession)
        viewModel.onIntent(SplashIntent.CheckSession)

        viewModel.effects.test {
            awaitItem()
            expectNoEvents()
        }
    }

    private fun openSession() {
        sessionRepository.session.value = Session(
            user = User(UserId("user-a"), name = "Ana"),
            expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT,
        )
    }
}
