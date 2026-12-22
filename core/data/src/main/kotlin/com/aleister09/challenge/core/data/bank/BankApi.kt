package com.aleister09.challenge.core.data.bank

import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.domain.Outcome

/** The server of the bank. Today it is simulated; a real one only needs another implementation. */
interface BankApi {
    suspend fun login(username: String, password: String): Outcome<LoginResponse, BankError>

    /** Makes [token] useless from now on. Also succeeds when the token was not valid. */
    suspend fun logout(token: String): Outcome<Unit, BankError>

    /**
     * Returns the transactions of the owner of [token].
     *
     * It takes no user id on purpose: the server decides whose data it sends.
     */
    suspend fun getTransactions(token: String): Outcome<List<TransactionDto>, BankError>
}
