package com.aleister09.challenge.session

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.domain.usecase.ExtendSessionUseCase
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MainDispatcherRule
import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import org.junit.Rule
import org.junit.Test

class UserActivityViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val viewModel = UserActivityViewModel(ExtendSessionUseCase(sessionRepository, clock), clock)

    @Test
    fun `activity starts the five minutes again`() {
        openSession()
        clock.advanceBy(Duration.ofMinutes(4))

        viewModel.onUserActivity()

        assertThat(expiry()).isEqualTo(clock.instant() + Session.INACTIVITY_TIMEOUT)
    }

    @Test
    fun `activity right after an extension does not write the session again`() {
        openSession()
        viewModel.onUserActivity()
        val expiry = expiry()

        clock.advanceBy(UserActivityViewModel.EXTENSION_INTERVAL - Duration.ofMillis(1))
        viewModel.onUserActivity()
        assertThat(expiry()).isEqualTo(expiry)

        clock.advanceBy(Duration.ofMillis(1))
        viewModel.onUserActivity()
        assertThat(expiry()).isEqualTo(clock.instant() + Session.INACTIVITY_TIMEOUT)
    }

    @Test
    fun `coming back after the expiry closes the session`() {
        openSession()
        viewModel.onUserActivity()
        clock.advanceBy(Session.INACTIVITY_TIMEOUT)

        viewModel.onUserActivity()

        assertThat(sessionRepository.session.value).isNull()
    }

    @Test
    fun `a clock that moves back does not stop the extensions`() {
        openSession()
        viewModel.onUserActivity()
        clock.advanceBy(Duration.ofHours(-1))

        viewModel.onUserActivity()

        assertThat(expiry()).isEqualTo(clock.instant() + Session.INACTIVITY_TIMEOUT)
    }

    @Test
    fun `activity without a session opens nothing`() {
        viewModel.onUserActivity()

        assertThat(sessionRepository.session.value).isNull()
    }

    private fun expiry() = sessionRepository.session.value?.expiresAt

    private fun openSession() {
        sessionRepository.session.value = Session(
            user = User(UserId("user-a"), name = "Ana"),
            expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT,
        )
    }
}
