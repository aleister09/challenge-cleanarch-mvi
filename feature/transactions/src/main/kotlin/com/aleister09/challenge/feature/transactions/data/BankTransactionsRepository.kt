package com.aleister09.challenge.feature.transactions.data

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.data.di.IoDispatcher
import com.aleister09.challenge.core.data.session.SessionStorage
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.repository.TransactionsRepository
import java.time.format.DateTimeParseException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Asks the bank for the transactions of the open session.
 *
 * It keeps no copy of them, so nothing of one user is left in memory for the next one.
 */
internal class BankTransactionsRepository
@Inject
constructor(
    private val bankApi: BankApi,
    private val sessionStorage: SessionStorage,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
) : TransactionsRepository {
    override suspend fun getTransactions(): Outcome<List<Transaction>, TransactionsError> {
        val token = sessionStorage.getToken() ?: return Outcome.Failure(TransactionsError.NoSession)

        return when (val result = bankApi.getTransactions(token)) {
            is Outcome.Success -> result.value.toDomain()

            is Outcome.Failure if result.error == BankError.Unauthorized -> {
                // The bank no longer accepts this session, so the app must not show it as open.
                sessionStorage.close(token)
                Outcome.Failure(TransactionsError.NoSession)
            }

            is Outcome.Failure -> Outcome.Failure(TransactionsError.Unavailable)
        }
    }

    /** One record that cannot be read makes the whole list unavailable: a list with gaps would be misleading. */
    private suspend fun List<TransactionDto>.toDomain(): Outcome<List<Transaction>, TransactionsError> =
        withContext(dispatcher) {
            try {
                Outcome.Success(map { it.toDomain() })
            } catch (_: DateTimeParseException) {
                Outcome.Failure(TransactionsError.Unavailable)
            } catch (_: IllegalArgumentException) {
                // The amount is not positive.
                Outcome.Failure(TransactionsError.Unavailable)
            }
        }
}
