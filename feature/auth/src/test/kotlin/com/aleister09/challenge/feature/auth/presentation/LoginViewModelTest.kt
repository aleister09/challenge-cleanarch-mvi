package com.aleister09.challenge.feature.auth.presentation

import app.cash.turbine.test
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MainDispatcherRule
import com.aleister09.challenge.core.testing.MutableClock
import com.aleister09.challenge.feature.auth.domain.FakeAuthRepository
import com.aleister09.challenge.feature.auth.domain.FakeLoginAttemptsRepository
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.aleister09.challenge.feature.auth.domain.usecase.LoginUseCase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val authRepository = FakeAuthRepository(sessionRepository, clock).apply {
        addAccount(USERNAME, PASSWORD, USER)
    }
    private val viewModel = LoginViewModel(LoginUseCase(authRepository, FakeLoginAttemptsRepository(), clock))

    @Test
    fun `starts without progress or error`() {
        assertThat(viewModel.state.value).isEqualTo(LoginState(isLoading = false, error = null))
    }

    @Test
    fun `valid credentials open the session and navigate once`() = runTest {
        viewModel.effects.test {
            submit(PASSWORD)

            assertThat(awaitItem()).isEqualTo(LoginEffect.NavigateToTransactions)
            expectNoEvents()
        }
        assertThat(sessionRepository.session.value?.user).isEqualTo(USER)
    }

    @Test
    fun `a wrong password goes from progress to error without navigating`() = runTest {
        val bankAnswers = CompletableDeferred<Unit>()
        authRepository.beforeLogin = { bankAnswers.await() }

        viewModel.state.test {
            assertThat(awaitItem()).isEqualTo(LoginState())

            submit(WRONG_PASSWORD)
            assertThat(awaitItem()).isEqualTo(LoginState(isLoading = true))

            bankAnswers.complete(Unit)
            assertThat(awaitItem()).isEqualTo(LoginState(error = LoginError.InvalidCredentials))
        }
        viewModel.effects.test { expectNoEvents() }
    }

    @Test
    fun `a new attempt removes the previous error`() = runTest {
        submit(WRONG_PASSWORD)
        authRepository.beforeLogin = { CompletableDeferred<Unit>().await() }

        submit(PASSWORD)

        assertThat(viewModel.state.value).isEqualTo(LoginState(isLoading = true))
    }

    @Test
    fun `a second submit during a login is ignored`() = runTest {
        var logins = 0
        authRepository.beforeLogin = {
            logins++
            CompletableDeferred<Unit>().await()
        }

        submit(PASSWORD)
        submit(PASSWORD)

        assertThat(logins).isEqualTo(1)
    }

    @Test
    fun `a submit after a success is ignored`() = runTest {
        var logins = 0
        authRepository.beforeLogin = { logins++ }

        submit(PASSWORD)
        submit(PASSWORD)

        assertThat(logins).isEqualTo(1)
    }

    @Test
    fun `the fifth failure shows when the lockout ends`() = runTest {
        repeat(LoginUseCase.MAX_FAILURES) { submit(WRONG_PASSWORD) }

        assertThat(viewModel.state.value)
            .isEqualTo(LoginState(error = LoginError.LockedOut(until = clock.instant() + LoginUseCase.LOCKOUT)))
    }

    @Test
    fun `the text of an intent does not show the credentials`() {
        val text = LoginIntent.Submit(USERNAME, PASSWORD).toString()

        assertThat(text).doesNotContain(USERNAME)
        assertThat(text).doesNotContain(PASSWORD)
    }

    private fun submit(password: String) = viewModel.onIntent(LoginIntent.Submit(USERNAME, password))

    private companion object {
        const val USERNAME = "ana"
        const val PASSWORD = "correct-password"
        const val WRONG_PASSWORD = "wrong-password"
        val USER = User(UserId("user-a"), name = "Ana")
    }
}
