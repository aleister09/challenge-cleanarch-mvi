package com.aleister09.challenge.feature.transactions.domain

import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.model.TransactionId
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import java.time.Instant

/** A valid transaction, for tests that only care about some of its fields. */
internal fun testTransaction(id: String = "transaction-1", ownerId: UserId = UserId("user-a")) = Transaction(
    id = TransactionId(id),
    ownerId = ownerId,
    description = "Coffee",
    amount = Money(4_550),
    type = TransactionType.EXPENSE,
    date = Instant.parse("2026-01-15T10:00:00Z"),
)
