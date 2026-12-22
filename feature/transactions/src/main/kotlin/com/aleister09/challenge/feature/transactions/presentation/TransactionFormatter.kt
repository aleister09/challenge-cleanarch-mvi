package com.aleister09.challenge.feature.transactions.presentation

import com.aleister09.challenge.feature.transactions.domain.model.Money
import com.aleister09.challenge.feature.transactions.domain.model.Transaction
import com.aleister09.challenge.feature.transactions.domain.model.TransactionType
import java.text.NumberFormat
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

/**
 * Turns amounts and dates into text.
 *
 * The region is always Mexico, so that an amount reads the same whatever the language of the phone is. The time
 * zone and the 12 or 24 hour clock do come from the phone.
 */
internal class TransactionFormatter(private val zone: ZoneId, is24Hour: Boolean) {
    private val currency = NumberFormat.getCurrencyInstance(MEXICO).apply { currency = Currency.getInstance("MXN") }
    private val month = DateTimeFormatter.ofPattern("LLLL 'de' yyyy", MEXICO)
    private val dayAndTime = DateTimeFormatter.ofPattern(if (is24Hour) "d MMM, HH:mm" else "d MMM, h:mm a", MEXICO)

    /** 123456 cents are $1,234.56. */
    fun amount(amount: Money): String = currency.format(amount.toBigDecimal())

    /** The sign comes from the type, so that the difference does not depend only on the color. */
    fun signedAmount(transaction: Transaction): String = when (transaction.type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
    } + amount(transaction.amount)

    fun dayAndTime(date: Instant): String = dayAndTime.format(date.atZone(zone))

    fun month(month: YearMonth): String = this.month.format(month).replaceFirstChar { it.titlecase(MEXICO) }

    /** The month where the user is: at the end of a month, it can differ from the one in UTC. */
    fun monthOf(date: Instant): YearMonth = YearMonth.from(date.atZone(zone))

    private companion object {
        val MEXICO: Locale = Locale.forLanguageTag("es-MX")
    }
}
