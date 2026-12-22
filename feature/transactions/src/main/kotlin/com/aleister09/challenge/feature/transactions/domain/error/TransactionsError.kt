package com.aleister09.challenge.feature.transactions.domain.error

sealed interface TransactionsError {
    /** There is no open session, or it has expired. */
    data object NoSession : TransactionsError

    /** The response had a transaction of another user, so all of it was discarded. */
    data object OwnerMismatch : TransactionsError

    /** The transactions could not be read, for example because the data is damaged. */
    data object Unavailable : TransactionsError
}
