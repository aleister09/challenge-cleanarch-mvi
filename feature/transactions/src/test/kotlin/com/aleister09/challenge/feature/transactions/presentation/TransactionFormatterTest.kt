package com.aleister09.challenge.feature.transactions.presentation

import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import com.aleister09.challenge.feature.transactions.domain.testTransaction
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Test

class TransactionFormatterTest {
    private val formatter = TransactionFormatter(ZoneOffset.UTC, is24Hour = true)

    @Test
    fun `shows pesos with separators and two decimals`() {
        assertThat(formatter.amount(Money(123_456))).isEqualTo("$1,234.56")
        assertThat(formatter.amount(Money(1_800_000))).isEqualTo("$18,000.00")
        assertThat(formatter.amount(Money(5))).isEqualTo("$0.05")
    }

    @Test
    fun `keeps every cent of an amount that a Double would round`() {
        assertThat(formatter.amount(Money(9_007_199_254_740_993))).isEqualTo("$90,071,992,547,409.93")
    }

    @Test
    fun `the sign tells whether the money comes in or goes out`() {
        val transaction = testTransaction().copy(amount = Money(123_456))

        assertThat(formatter.signedAmount(transaction.copy(type = TransactionType.INCOME))).isEqualTo("+$1,234.56")
        assertThat(formatter.signedAmount(transaction.copy(type = TransactionType.EXPENSE))).isEqualTo("-$1,234.56")
    }

    @Test
    fun `the language of the phone does not change the amount`() {
        val phoneLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)

            assertThat(TransactionFormatter(ZoneOffset.UTC, is24Hour = true).amount(Money(123_456)))
                .isEqualTo("$1,234.56")
        } finally {
            Locale.setDefault(phoneLocale)
        }
    }

    @Test
    fun `follows the 12 or 24 hour clock of the phone`() {
        val afternoon = Instant.parse("2026-01-15T14:05:00Z")

        assertThat(formatter.dayAndTime(afternoon)).endsWith(", 14:05")
        assertThat(TransactionFormatter(ZoneOffset.UTC, is24Hour = false).dayAndTime(afternoon)).contains(", 2:05")
    }

    @Test
    fun `uses the time zone of the phone, also to choose the month`() {
        val mexico = TransactionFormatter(ZoneId.of("America/Mexico_City"), is24Hour = true)
        val firstOfMonthInUtc = Instant.parse("2026-02-01T03:00:00Z")

        assertThat(mexico.dayAndTime(firstOfMonthInUtc)).startsWith("31 ")
        assertThat(mexico.dayAndTime(firstOfMonthInUtc)).endsWith(", 21:00")
        assertThat(mexico.monthOf(firstOfMonthInUtc)).isEqualTo(YearMonth.of(2026, 1))
        assertThat(formatter.monthOf(firstOfMonthInUtc)).isEqualTo(YearMonth.of(2026, 2))
    }

    @Test
    fun `writes the month in Spanish with its year`() {
        assertThat(formatter.month(YearMonth.of(2026, 1))).isEqualTo("Enero de 2026")
    }
}
