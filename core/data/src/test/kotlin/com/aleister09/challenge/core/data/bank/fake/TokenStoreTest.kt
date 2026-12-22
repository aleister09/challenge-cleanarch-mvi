package com.aleister09.challenge.core.data.bank.fake

import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TokenStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock()
    private val file by lazy { File(folder.root, "tokens.json") }
    private val store by lazy { TokenStore(file, clock) }

    @Test
    fun `finds the owner of each token`() = runTest {
        val tokenA = store.issue("user-a")
        val tokenB = store.issue("user-b")

        assertThat(store.findUserId(tokenA)).isEqualTo("user-a")
        assertThat(store.findUserId(tokenB)).isEqualTo("user-b")
    }

    @Test
    fun `never repeats a token, not even for the same user`() = runTest {
        val tokens = List(20) { store.issue("user-a") }

        assertThat(tokens).containsNoDuplicates()
    }

    @Test
    fun `rejects a token that it did not issue`() = runTest {
        store.issue("user-a")

        assertThat(store.findUserId("invented")).isNull()
        assertThat(store.findUserId("")).isNull()
    }

    @Test
    fun `accepts a token until just before it expires`() = runTest {
        val token = store.issue("user-a")

        clock.advanceBy(TokenStore.LIFETIME - Duration.ofMillis(1))
        assertThat(store.findUserId(token)).isEqualTo("user-a")

        clock.advanceBy(Duration.ofMillis(1))
        assertThat(store.findUserId(token)).isNull()
    }

    @Test
    fun `revokes only the given token`() = runTest {
        val tokenA = store.issue("user-a")
        val tokenB = store.issue("user-b")

        store.revoke(tokenA)

        assertThat(store.findUserId(tokenA)).isNull()
        assertThat(store.findUserId(tokenB)).isEqualTo("user-b")
    }

    @Test
    fun `remembers the tokens after a restart`() = runTest {
        val token = store.issue("user-a")

        assertThat(TokenStore(file, clock).findUserId(token)).isEqualTo("user-a")
    }

    @Test
    fun `never writes the token itself`() = runTest {
        val token = store.issue("user-a")

        assertThat(file.readText()).doesNotContain(token)
    }

    @Test
    fun `closes every session when the file is damaged, and keeps working`() = runTest {
        val token = store.issue("user-a")
        file.writeText("{ damaged")

        assertThat(store.findUserId(token)).isNull()
        assertThat(store.findUserId(store.issue("user-a"))).isEqualTo("user-a")
    }

    @Test
    fun `keeps every token when several are issued at the same time`() = runTest {
        val tokens = List(50) { index -> async(Dispatchers.IO) { index to store.issue("user-$index") } }.awaitAll()

        tokens.forEach { (index, token) -> assertThat(store.findUserId(token)).isEqualTo("user-$index") }
    }
}
