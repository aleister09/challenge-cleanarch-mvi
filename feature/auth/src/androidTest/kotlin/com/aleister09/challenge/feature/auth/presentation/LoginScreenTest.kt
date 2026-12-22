package com.aleister09.challenge.feature.auth.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.feature.auth.domain.error.LoginError
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Draws the screen with each state. The ViewModel has its own tests. */
@RunWith(AndroidJUnit4::class)
class LoginScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val submitted = mutableListOf<Pair<String, String>>()

    @Test
    fun submitsWhatTheUserTyped() {
        showLogin()
        typeCredentials()

        composeRule.onNodeWithText("Entrar").performClick()

        composeRule.runOnIdle { assertThat(submitted).containsExactly(USERNAME to PASSWORD) }
    }

    @Test
    fun submitsFromTheKeyboard() {
        showLogin()
        typeCredentials()

        composeRule.onNodeWithText("Contraseña").performImeAction()

        composeRule.runOnIdle { assertThat(submitted).containsExactly(USERNAME to PASSWORD) }
    }

    @Test
    fun showsThePasswordOnlyWhenAsked() {
        showLogin()
        typeCredentials()
        assertThat(visiblePassword()).isEqualTo("•".repeat(PASSWORD.length))

        composeRule.onNodeWithContentDescription("Mostrar contraseña").performClick()
        assertThat(visiblePassword()).isEqualTo(PASSWORD)

        composeRule.onNodeWithContentDescription("Ocultar contraseña").performClick()
        assertThat(visiblePassword()).isEqualTo("•".repeat(PASSWORD.length))
    }

    @Test
    fun forgetsThePasswordWhenAndroidRestoresTheScreen() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Login(LoginState()) }
        typeCredentials()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Entrar").performClick()
        composeRule.runOnIdle { assertThat(submitted).containsExactly(USERNAME to "") }
    }

    @Test
    fun marksOnlyTheEmptyField() {
        showLogin(LoginState(error = LoginError.MissingCredentials))
        composeRule.onNodeWithText("Usuario").performTextInput(USERNAME)

        composeRule.onNodeWithText("Escribe tu usuario").assertDoesNotExist()
        composeRule.onNodeWithText("Escribe tu contraseña", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun explainsThatTheCredentialsAreWrong() {
        showLogin(LoginState(error = LoginError.InvalidCredentials))

        composeRule.onNodeWithText("El usuario o la contraseña no son correctos.").assertIsDisplayed()
    }

    @Test
    fun letsAnotherUserInDuringALockout() {
        showLogin(LoginState(error = LoginError.LockedOut(until = Instant.parse("2026-01-15T16:05:00Z"))))

        composeRule.onNodeWithText("Demasiados intentos fallidos.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Entrar").assertIsEnabled()
    }

    @Test
    fun blocksTheFormWhileItLoads() {
        showLogin(LoginState(isLoading = true))

        composeRule.onNodeWithText("Usuario").assertIsNotEnabled()
        composeRule.onNodeWithText("Contraseña").assertIsNotEnabled()
        composeRule.onNode(
            hasClickAction() and hasAnyDescendant(hasContentDescription("Cargando")),
        ).assertIsNotEnabled()
    }

    private fun showLogin(state: LoginState = LoginState()) = composeRule.setContent { Login(state) }

    @Composable
    private fun Login(state: LoginState) {
        ChallengeTheme {
            LoginContent(
                state = state,
                onIntent = { intent ->
                    when (intent) {
                        is LoginIntent.Submit -> submitted += intent.username to intent.password
                    }
                },
            )
        }
    }

    private fun typeCredentials() {
        composeRule.onNodeWithText("Usuario").performTextInput(USERNAME)
        composeRule.onNodeWithText("Contraseña").performTextInput(PASSWORD)
    }

    /** What the field draws. Its semantics always hold the real password, so they cannot tell whether it is hidden. */
    private fun visiblePassword(): String {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText("Contraseña")
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout -> getLayout(layouts) }
        return layouts.single().layoutInput.text.text
    }

    private companion object {
        const val USERNAME = "ana"
        const val PASSWORD = "secret-1"
    }
}
