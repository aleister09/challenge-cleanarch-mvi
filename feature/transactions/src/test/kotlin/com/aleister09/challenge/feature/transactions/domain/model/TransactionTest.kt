package com.aleister09.challenge.feature.transactions.domain.model

import com.aleister09.challenge.core.domain.model.UserId
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Assert.assertThrows
import org.junit.Test

class TransactionTest {
    @Test
    fun `accepts an amount of one cent`() {
        assertThat(transaction(cents = 1).amount).isEqualTo(Money(1))
    }

    @Test
    fun `rejects an amount of zero`() {
        assertThrows(IllegalArgumentException::class.java) { transaction(cents = 0) }
    }

    @Test
    fun `rejects a negative amount`() {
        assertThrows(IllegalArgumentException::class.java) { transaction(cents = -1) }
    }

    @Test
    fun `does not reveal its contents as text`() {
        assertThat(transaction(cents = 123_456).toString()).isEqualTo("Transaction(***)")
    }

    private fun transaction(cents: Long) = Transaction(
        id = TransactionId("transaction-1"),
        ownerId = UserId("user-a"),
        description = "Coffee",
        amount = Money(cents),
        type = TransactionType.EXPENSE,
        date = Instant.parse("2026-01-15T10:00:00Z"),
    )
}
