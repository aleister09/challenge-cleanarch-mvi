package com.aleister09.challenge.feature.transactions.domain.model

import java.math.BigDecimal

/** An amount in cents. Integers keep every cent exact, which `Double` cannot do. */
@JvmInline
value class Money(val cents: Long) {
    /** The exact amount in currency units, ready to be formatted: 123456 cents are 1234.56. */
    fun toBigDecimal(): BigDecimal = BigDecimal.valueOf(cents, CENT_DIGITS)

    /** Hides the amount, so that it cannot end up in a log by accident. */
    override fun toString(): String = "Money(***)"

    private companion object {
        const val CENT_DIGITS = 2
    }
}
