package com.aleister09.challenge.core.data.bank.model

import kotlinx.serialization.Serializable

/** A transaction as the bank sends it. [date] is an ISO 8601 instant in UTC. */
@Serializable
data class TransactionDto(
    val id: String,
    val ownerId: String,
    val description: String,
    val amountCents: Long,
    val type: TransactionTypeDto,
    val date: String,
) {
    /** Hides the contents, so that they cannot end up in a log by accident. */
    override fun toString(): String = "TransactionDto(***)"
}

@Serializable
enum class TransactionTypeDto { INCOME, EXPENSE }
