package com.aleister09.challenge.feature.transactions.domain

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.repository.TransactionsRepository

/** Returns [result] as it is, even when it is wrong, so that tests can check what the domain does with it. */
class FakeTransactionsRepository : TransactionsRepository {
    var result: Outcome<List<Transaction>, TransactionsError> = Outcome.Success(emptyList())

    /** Runs while the transactions load. A test can change the session here. */
    var whileLoading: suspend () -> Unit = {}

    override suspend fun getTransactions(): Outcome<List<Transaction>, TransactionsError> {
        val response = result
        whileLoading()
        return response
    }
}
