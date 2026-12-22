package com.aleister09.challenge.feature.transactions.presentation

import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Transaction

sealed interface TransactionsIntent {
    /** The user asks for the list again after an error. */
    data object Retry : TransactionsIntent

    data object Logout : TransactionsIntent
}

data class TransactionsState(
    /** Empty until the session is read. */
    val userName: String = "",
    val content: TransactionsContent = TransactionsContent.Loading,
)

/** Only one of these is on the screen at a time, so an error never shares it with a list. */
sealed interface TransactionsContent {
    data object Loading : TransactionsContent

    data object Empty : TransactionsContent

    /** Newest first, and never empty. */
    data class Loaded(val transactions: List<Transaction>) : TransactionsContent

    data class Failed(val error: TransactionsError) : TransactionsContent
}

sealed interface TransactionsEffect {
    /** The session is over, so there is nothing left to show here. */
    data object NavigateToLogin : TransactionsEffect
}
