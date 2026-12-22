package com.aleister09.challenge.feature.transactions.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.model.TransactionId
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Draws the screen with each state. The ViewModel has its own tests. */
@RunWith(AndroidJUnit4::class)
class TransactionsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val intents = mutableListOf<TransactionsIntent>()

    @Test
    fun showsWhatEachTransactionIs() {
        showTransactions(
            transaction(1, "Payroll", cents = 1_800_000, type = TransactionType.INCOME),
            transaction(2, "Coffee", cents = 4_550, type = TransactionType.EXPENSE),
        )

        composeRule.onNodeWithText("Hola, Ana").assertIsDisplayed()
        composeRule.onNodeWithText("Enero de 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Payroll").assertIsDisplayed()
        composeRule.onNodeWithText("+$18,000.00").assertIsDisplayed()
        composeRule.onNodeWithText("Coffee").assertIsDisplayed()
        composeRule.onNodeWithText("-$45.50").assertIsDisplayed()
    }

    @Test
    fun tellsScreenReadersWhetherMoneyComesInOrGoesOut() {
        showTransactions(
            transaction(1, "Payroll", cents = 1_800_000, type = TransactionType.INCOME),
            transaction(2, "Coffee", cents = 4_550, type = TransactionType.EXPENSE),
        )

        composeRule.onNodeWithContentDescription("Ingreso de $18,000.00").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Gasto de $45.50").assertIsDisplayed()
    }

    @Test
    fun scrollsToTheLastOf500Transactions() {
        val transactions = List(500) { index ->
            transaction(index, "Purchase $index", date = NEWEST - Duration.ofDays(index.toLong()))
        }
        showTransactions(*transactions.toTypedArray())
        composeRule.onNodeWithText("Purchase 499").assertDoesNotExist()

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Purchase 499"))

        composeRule.onNodeWithText("Purchase 499").assertIsDisplayed()
        // The month stays at the top, even though its first transaction is no longer visible.
        composeRule.onNodeWithText("Septiembre de 2024").assertIsDisplayed()
        composeRule.onNodeWithText("Enero de 2026").assertDoesNotExist()
    }

    @Test
    fun showsProgressWhileItLoads() {
        show(TransactionsContent.Loading)

        composeRule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
    }

    @Test
    fun explainsThatThereAreNoTransactions() {
        show(TransactionsContent.Empty)

        composeRule.onNodeWithText("Aún no tienes transacciones").assertIsDisplayed()
    }

    @Test
    fun retriesAfterAnError() {
        show(TransactionsContent.Failed(TransactionsError.Unavailable))
        composeRule.onNodeWithText("No pudimos cargar tus transacciones").assertIsDisplayed()

        composeRule.onNodeWithText("Reintentar").performClick()

        composeRule.runOnIdle { assertThat(intents).containsExactly(TransactionsIntent.Retry) }
    }

    @Test
    fun explainsThatItDiscardedTheDataOfAnotherUser() {
        show(TransactionsContent.Failed(TransactionsError.OwnerMismatch))

        composeRule.onNodeWithText("No podemos mostrar tus transacciones").assertIsDisplayed()
    }

    @Test
    fun logsOut() {
        showTransactions(transaction(1, "Coffee"))

        composeRule.onNodeWithText("Salir").performClick()

        composeRule.runOnIdle { assertThat(intents).containsExactly(TransactionsIntent.Logout) }
    }

    private fun showTransactions(vararg transactions: Transaction) =
        show(TransactionsContent.Loaded(transactions.toList()))

    private fun show(content: TransactionsContent) = composeRule.setContent {
        ChallengeTheme {
            TransactionsContent(state = TransactionsState(userName = "Ana", content = content), onIntent = intents::add)
        }
    }

    private fun transaction(
        id: Int,
        description: String,
        cents: Long = 4_550,
        type: TransactionType = TransactionType.EXPENSE,
        date: Instant = NEWEST,
    ) = Transaction(TransactionId("$id"), UserId("user-a"), description, Money(cents), type, date)

    private companion object {
        /** In the middle of the month and of the day, so that it is January in every time zone. */
        val NEWEST: Instant = Instant.parse("2026-01-15T12:00:00Z")
    }
}
