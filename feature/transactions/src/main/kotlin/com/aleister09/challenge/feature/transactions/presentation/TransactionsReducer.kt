package com.aleister09.challenge.feature.transactions.presentation

import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Transaction

/** What happens in the list, from the point of view of the screen. */
internal sealed interface TransactionsResult {
    data class UserFound(val name: String) : TransactionsResult

    data object Started : TransactionsResult

    data class Succeeded(val transactions: List<Transaction>) : TransactionsResult

    data class Failed(val error: TransactionsError) : TransactionsResult

    data object LoggedOut : TransactionsResult
}

internal fun reduceTransactions(state: TransactionsState, result: TransactionsResult): TransactionsState =
    when (result) {
        is TransactionsResult.UserFound -> state.copy(userName = result.name)

        TransactionsResult.Started -> state.copy(content = TransactionsContent.Loading)

        is TransactionsResult.Succeeded -> state.copy(content = result.transactions.toContent())

        is TransactionsResult.Failed -> state.copy(content = result.error.toContent())

        // Nothing of the user stays, not even while the screen moves to login.
        TransactionsResult.LoggedOut -> TransactionsState()
    }

private fun List<Transaction>.toContent(): TransactionsContent =
    if (isEmpty()) TransactionsContent.Empty else TransactionsContent.Loaded(this)

private fun TransactionsError.toContent(): TransactionsContent = when (this) {
    // Still loading until login opens. An error here would offer a retry that cannot work.
    TransactionsError.NoSession -> TransactionsContent.Loading

    TransactionsError.OwnerMismatch, TransactionsError.Unavailable -> TransactionsContent.Failed(this)
}
