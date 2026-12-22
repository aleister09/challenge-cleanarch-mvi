package com.aleister09.challenge.feature.transactions.data

import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.data.bank.model.TransactionTypeDto
import com.aleister09.challenge.core.domain.model.UserId
import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.model.TransactionId
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import java.time.Instant

/** Throws when the date cannot be read or the amount is not positive. */
internal fun TransactionDto.toDomain() = Transaction(
    id = TransactionId(id),
    ownerId = UserId(ownerId),
    description = description,
    amount = Money(amountCents),
    type = when (type) {
        TransactionTypeDto.INCOME -> TransactionType.INCOME
        TransactionTypeDto.EXPENSE -> TransactionType.EXPENSE
    },
    date = Instant.parse(date),
)
