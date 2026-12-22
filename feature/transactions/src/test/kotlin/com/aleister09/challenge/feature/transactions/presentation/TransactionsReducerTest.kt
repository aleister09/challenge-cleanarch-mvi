package com.aleister09.challenge.feature.transactions.presentation

import com.aleister09.challenge.feature.transactions.domain.error.TransactionsError
import com.aleister09.challenge.feature.transactions.domain.testTransaction
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TransactionsReducerTest {
    private val loading = TransactionsState(userName = "Ana")
    private val loaded = loading.copy(content = TransactionsContent.Loaded(listOf(testTransaction())))

    @Test
    fun `finding the user changes only the name`() {
        assertThat(reduceTransactions(loaded.copy(userName = ""), TransactionsResult.UserFound("Ana")))
            .isEqualTo(loaded)
    }

    @Test
    fun `starting removes the previous error`() {
        val failed = loading.copy(content = TransactionsContent.Failed(TransactionsError.Unavailable))

        assertThat(reduceTransactions(failed, TransactionsResult.Started)).isEqualTo(loading)
    }

    @Test
    fun `a success shows the transactions`() {
        assertThat(reduceTransactions(loading, TransactionsResult.Succeeded(listOf(testTransaction()))))
            .isEqualTo(loaded)
    }

    @Test
    fun `a success without transactions shows the empty state`() {
        assertThat(reduceTransactions(loading, TransactionsResult.Succeeded(emptyList())))
            .isEqualTo(loading.copy(content = TransactionsContent.Empty))
    }

    @Test
    fun `a failure shows its error`() {
        listOf(TransactionsError.Unavailable, TransactionsError.OwnerMismatch).forEach { error ->
            assertThat(reduceTransactions(loading, TransactionsResult.Failed(error)))
                .isEqualTo(loading.copy(content = TransactionsContent.Failed(error)))
        }
    }

    @Test
    fun `a closed session removes the transactions and shows no error`() {
        assertThat(reduceTransactions(loaded, TransactionsResult.Failed(TransactionsError.NoSession)))
            .isEqualTo(loading)
    }

    @Test
    fun `logout leaves nothing of the user`() {
        assertThat(reduceTransactions(loaded, TransactionsResult.LoggedOut)).isEqualTo(TransactionsState())
    }
}
