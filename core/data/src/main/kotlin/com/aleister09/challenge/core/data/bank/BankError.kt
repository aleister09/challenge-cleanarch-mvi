package com.aleister09.challenge.core.data.bank

sealed interface BankError {
    /** The user does not exist or the password is wrong. The server does not say which. */
    data object InvalidCredentials : BankError

    /** The token is unknown, has expired or was closed. */
    data object Unauthorized : BankError

    /** The server could not answer, for example because its data is damaged. */
    data object Unavailable : BankError
}
