package com.aleister09.challenge.feature.transactions.domain.usecase

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.repository.SessionRepository
import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.repository.TransactionsRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Returns the transactions of the signed-in user, newest first.
 *
 * It is the last check before the screen: whatever the repository returns, a transaction of another
 * user never gets past this point.
 */
class GetTransactionsUseCase
@Inject
constructor(
    private val transactionsRepository: TransactionsRepository,
    private val sessionRepository: SessionRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): Outcome<List<Transaction>, TransactionsError> {
        val user = activeUser() ?: return Outcome.Failure(TransactionsError.NoSession)
        val result = transactionsRepository.getTransactions()

        // The user can sign out, or another one can sign in, while the transactions load.
        if (activeUser()?.id != user.id) return Outcome.Failure(TransactionsError.NoSession)

        return when (result) {
            is Outcome.Failure -> result

            is Outcome.Success if result.value.any { it.ownerId != user.id } -> {
                Outcome.Failure(TransactionsError.OwnerMismatch)
            }

            is Outcome.Success -> Outcome.Success(result.value.sortedWith(NEWEST_FIRST))
        }
    }

    private suspend fun activeUser(): User? =
        sessionRepository.session.first()?.takeIf { it.isActiveAt(clock.instant()) }?.user

    private companion object {
        /** The id decides between equal dates, so that the order is always the same. */
        val NEWEST_FIRST = compareByDescending<Transaction> { it.date }.thenBy { it.id.value }
    }
}
