package com.aleister09.challenge.core.data.bank.fake

import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.data.bank.model.TransactionTypeDto
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import java.time.Instant
import java.util.Base64
import kotlinx.serialization.json.Json
import org.junit.Test

/** Checks the JSON files that ship with the app. */
class DemoDataTest {
    private val users = Json.decodeFromString<List<UserRecord>>(readBankAsset("users.json"))
    private val transactionsByUser = users.associate { user ->
        user.id to Json.decodeFromString<List<TransactionDto>>(readBankAsset("transactions/${user.id}.json"))
    }
    private val allTransactions = transactionsByUser.values.flatten()

    @Test
    fun `has at least two users, to prove that their data stays apart`() {
        assertThat(users.size).isAtLeast(2)
    }

    @Test
    fun `gives every user a different id and username`() {
        assertThat(users.map { it.id }).containsNoDuplicates()
        assertThat(users.map { it.username }).containsNoDuplicates()
    }

    @Test
    fun `writes usernames the way login sends them`() {
        users.forEach { assertThat(it.username).isEqualTo(it.username.trim().lowercase()) }
    }

    @Test
    fun `gives every user a different salt`() {
        assertThat(users.map { it.passwordSalt }).containsNoDuplicates()
    }

    @Test
    fun `stores strong password hashes`() {
        users.forEach { user ->
            assertThat(Base64.getDecoder().decode(user.passwordSalt)).hasLength(16)
            assertThat(Base64.getDecoder().decode(user.passwordHash)).hasLength(32)
            assertThat(user.passwordIterations).isAtLeast(600_000)
        }
    }

    @Test
    fun `uses the same iterations for every user, so that every login takes the same time`() {
        assertThat(users.map { it.passwordIterations }.toSet()).hasSize(1)
    }

    @Test
    fun `has 500 transactions per user`() {
        transactionsByUser.forEach { (userId, transactions) ->
            assertWithMessage(userId).that(transactions).hasSize(500)
        }
    }

    @Test
    fun `gives every transaction the owner of its file`() {
        transactionsByUser.forEach { (userId, transactions) ->
            assertThat(transactions.map { it.ownerId }.toSet()).containsExactly(userId)
        }
    }

    @Test
    fun `never repeats a transaction id, not even between users`() {
        assertThat(allTransactions.map { it.id }).containsNoDuplicates()
    }

    @Test
    fun `has a description and a positive amount in every transaction`() {
        allTransactions.forEach { transaction ->
            assertWithMessage(transaction.id).that(transaction.description).isNotEmpty()
            assertWithMessage(transaction.id).that(transaction.amountCents).isGreaterThan(0)
        }
    }

    @Test
    fun `has a valid date in every transaction`() {
        // Instant.parse throws when a date is not valid.
        allTransactions.forEach { Instant.parse(it.date) }
    }

    @Test
    fun `has income and expenses for every user`() {
        transactionsByUser.values.forEach { transactions ->
            assertThat(transactions.map { it.type }.toSet())
                .containsExactly(TransactionTypeDto.INCOME, TransactionTypeDto.EXPENSE)
        }
    }

    @Test
    fun `does not reveal the contents of a record as text`() {
        assertThat(users.first().toString()).isEqualTo("UserRecord(***)")
        assertThat(allTransactions.first().toString()).isEqualTo("TransactionDto(***)")
    }
}
