package com.aleister09.challenge.feature.transactions.domain.model

import com.aleister09.challenge.core.domain.model.UserId
import java.time.Instant

@JvmInline
value class TransactionId(val value: String)

enum class TransactionType { INCOME, EXPENSE }

/**
 * A movement in the account of [ownerId].
 *
 * [amount] is always positive; [type] tells whether the money comes in or goes out.
 */
data class Transaction(
    val id: TransactionId,
    val ownerId: UserId,
    val description: String,
    val amount: Money,
    val type: TransactionType,
    val date: Instant,
) {
    init {
        require(amount.cents > 0) { "The amount of a transaction must be positive" }
    }

    /** Hides the contents, so that they cannot end up in a log by accident. */
    override fun toString(): String = "Transaction(***)"
}
