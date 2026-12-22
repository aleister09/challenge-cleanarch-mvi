package com.aleister09.challenge.feature.transactions.domain.model

import com.google.common.truth.Truth.assertThat
import java.math.BigDecimal
import org.junit.Test

class MoneyTest {
    @Test
    fun `converts cents to units without losing precision`() {
        assertThat(Money(123_456).toBigDecimal()).isEqualTo(BigDecimal("1234.56"))
    }

    @Test
    fun `keeps two decimals for whole and small amounts`() {
        assertThat(Money(10_000).toBigDecimal()).isEqualTo(BigDecimal("100.00"))
        assertThat(Money(5).toBigDecimal()).isEqualTo(BigDecimal("0.05"))
    }

    @Test
    fun `keeps every cent of an amount that a Double would round`() {
        assertThat(Money(9_007_199_254_740_993).toBigDecimal()).isEqualTo(BigDecimal("90071992547409.93"))
    }

    @Test
    fun `does not reveal the amount as text`() {
        assertThat(Money(123_456).toString()).isEqualTo("Money(***)")
    }
}
