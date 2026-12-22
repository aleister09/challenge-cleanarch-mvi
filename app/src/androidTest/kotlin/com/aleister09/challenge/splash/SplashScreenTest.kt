package com.aleister09.challenge.splash

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.core.domain.usecase.ObserveSessionUseCase
import com.aleister09.challenge.core.testing.FakeSessionRepository
import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SplashScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clock = MutableClock()
    private val sessionRepository = FakeSessionRepository()
    private val destinations = mutableListOf<String>()

    @Test
    fun showsTheLogo() {
        showSplash()

        composeRule.onNodeWithContentDescription("Challenge").assertIsDisplayed()
    }

    @Test
    fun opensLoginWhenNobodyIsSignedIn() {
        showSplash()

        composeRule.runOnIdle { assertThat(destinations).containsExactly("login") }
    }

    @Test
    fun opensTheTransactionsWithAnActiveSession() {
        openSession()

        showSplash()

        composeRule.runOnIdle { assertThat(destinations).containsExactly("transactions") }
    }

    @Test
    fun opensLoginWhenTheSessionHasExpired() {
        openSession()
        clock.advanceBy(Session.INACTIVITY_TIMEOUT)

        showSplash()

        composeRule.runOnIdle { assertThat(destinations).containsExactly("login") }
    }

    private fun showSplash() {
        val viewModel = SplashViewModel(ObserveSessionUseCase(sessionRepository, clock))
        composeRule.setContent {
            ChallengeTheme {
                SplashScreen(
                    onSignedOut = { destinations += "login" },
                    onSignedIn = { destinations += "transactions" },
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun openSession() {
        sessionRepository.session.value = Session(
            user = User(UserId("user-a"), name = "Ana"),
            expiresAt = clock.instant() + Session.INACTIVITY_TIMEOUT,
        )
    }
}
