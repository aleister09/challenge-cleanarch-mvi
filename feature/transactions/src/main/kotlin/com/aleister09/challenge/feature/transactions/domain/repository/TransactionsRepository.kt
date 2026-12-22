package com.aleister09.challenge.feature.transactions.domain.repository

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Transaction

interface TransactionsRepository {
    /**
     * Returns the transactions of the signed-in user, in no particular order.
     *
     * It takes no user id on purpose: the identity comes from the session, so no caller can ask for
     * the transactions of someone else.
     */
    suspend fun getTransactions(): Outcome<List<Transaction>, TransactionsError>
}
