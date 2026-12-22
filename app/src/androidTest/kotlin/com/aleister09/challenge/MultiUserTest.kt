package com.aleister09.challenge

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.json.JSONArray
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

/** Uses the whole app like two people who share a phone. No piece of it is replaced, not even the encryption. */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class MultiUserTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    /** Runs before the activity opens, so that each test starts like a new installation. */
    @get:Rule(order = 1)
    val emptyStorage = object : ExternalResource() {
        override fun before() = deleteStorage()

        override fun after() = deleteStorage()

        private fun deleteStorage() {
            context.noBackupFilesDir.listFiles().orEmpty().forEach { it.deleteRecursively() }
        }
    }

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun showsNothingOfTheFirstUserToTheSecond() {
        signIn(ANA)
        assertListBelongsTo(ANA, notTo = LUIS)

        signOut()
        composeRule.onNodeWithText(ANA.greeting).assertDoesNotExist()
        signIn(LUIS)

        assertListBelongsTo(LUIS, notTo = ANA)
        composeRule.onNodeWithText(ANA.greeting).assertDoesNotExist()
    }

    @Test
    fun keepsTheSameUserWhenTheActivityIsRecreated() {
        signIn(LUIS)

        composeRule.activityRule.scenario.recreate()

        waitFor(LUIS.greeting)
        assertListBelongsTo(LUIS, notTo = ANA)
    }

    @Test
    fun locksOutOnlyTheUserWhoFailed() {
        typeCredentials(ANA.username, "wrong")
        repeat(5) { submit() }
        composeRule.onNodeWithText(LOCKED_OUT, substring = true).assertIsDisplayed()

        // Not even the right password works now.
        typeCredentials(ANA.username, ANA.password)
        submit()
        composeRule.onNodeWithText(LOCKED_OUT, substring = true).assertIsDisplayed()

        signIn(LUIS)
        assertListBelongsTo(LUIS, notTo = ANA)
    }

    private fun signIn(user: DemoUser) {
        typeCredentials(user.username, user.password)
        composeRule.onNodeWithText(LOGIN).performScrollTo().performClick()
        waitFor(user.greeting)
        composeRule.waitUntilExactlyOneExists(hasScrollToKeyAction(), TIMEOUT_MILLIS)
    }

    private fun signOut() {
        composeRule.onNodeWithText("Salir").performClick()
        waitFor(LOGIN)
    }

    private fun typeCredentials(username: String, password: String) {
        waitFor(LOGIN)
        composeRule.onNodeWithText("Usuario").performScrollTo().performTextReplacement(username)
        composeRule.onNodeWithText("Contraseña").performScrollTo().performTextReplacement(password)
    }

    /** Sends the form and waits for an error. The button has no text while the password is checked. */
    private fun submit() {
        composeRule.onNodeWithText(LOGIN).performScrollTo().performClick()
        waitFor(LOGIN)
    }

    private fun waitFor(text: String) = composeRule.waitUntilExactlyOneExists(hasText(text), TIMEOUT_MILLIS)

    /** Asks the list for each transaction by its id, so it also checks the rows that are not on the screen. */
    private fun assertListBelongsTo(owner: DemoUser, notTo: DemoUser) {
        val indexOf = composeRule.onNode(hasScrollToKeyAction())
            .fetchSemanticsNode().config[SemanticsProperties.IndexForKey]
        val own = transactionIdsOf(owner)

        assertThat(own).hasSize(500)
        assertThat(own.filter { indexOf(it) == NOT_IN_LIST }).isEmpty()
        assertThat(transactionIdsOf(notTo).filter { indexOf(it) != NOT_IN_LIST }).isEmpty()
    }

    private fun transactionIdsOf(user: DemoUser): List<String> {
        val json = context.assets.open("bank/transactions/${user.id}.json").bufferedReader().use { it.readText() }
        val transactions = JSONArray(json)
        return List(transactions.length()) { transactions.getJSONObject(it).getString("id") }
    }

    private class DemoUser(val id: String, val username: String, val password: String, name: String) {
        val greeting = "Hola, $name"
    }

    private companion object {
        val ANA = DemoUser("user-1", "ana", "Ana-Demo-2026", "Ana López")
        val LUIS = DemoUser("user-2", "luis", "Luis-Demo-2026", "Luis Torres")
        const val LOGIN = "Entrar"
        const val LOCKED_OUT = "Demasiados intentos fallidos."
        const val NOT_IN_LIST = -1

        /** Checking a password is slow on purpose, and even slower on an emulator. */
        const val TIMEOUT_MILLIS = 30_000L
    }
}
