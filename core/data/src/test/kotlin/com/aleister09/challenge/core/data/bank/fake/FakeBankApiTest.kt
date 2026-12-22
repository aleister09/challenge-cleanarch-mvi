package com.aleister09.challenge.core.data.bank.fake

import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.testing.MutableClock
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.io.FileNotFoundException
import java.util.Base64
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FakeBankApiTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock()
    private val hasher = PasswordHasher()
    private val files = mutableMapOf(
        "users.json" to Json.encodeToString(listOf(user("user-a", "a", "Pass-A"), user("user-b", "b", "Pass-B"))),
        "transactions/user-a.json" to transactions("tx-1" to "user-a", "tx-2" to "user-a"),
        "transactions/user-b.json" to transactions("tx-3" to "user-b"),
    )

    @Test
    fun `returns the user and a token for valid credentials`() = runTest {
        val response = api().signIn("a", "Pass-A")

        assertThat(response.userId).isEqualTo("user-a")
        assertThat(response.userName).isEqualTo("Name of a")
        assertThat(response.token).isNotEmpty()
    }

    @Test
    fun `gives the same error for a wrong password and an unknown user`() = runTest {
        val api = api()

        assertThat(api.login("a", "Pass-B")).isEqualTo(INVALID)
        assertThat(api.login("nobody", "Pass-A")).isEqualTo(INVALID)
    }

    @Test
    fun `also checks the password when the user is unknown`() = runTest {
        // The damaged hash makes the check fail, which proves that it runs.
        files["users.json"] = Json.encodeToString(listOf(user("user-a", "a", "Pass-A").copy(passwordHash = "?")))

        assertThat(api().login("nobody", "Pass-A")).isEqualTo(UNAVAILABLE)
    }

    @Test
    fun `sends each user only their own transactions`() = runTest {
        val api = api()
        val tokenA = api.signIn("a", "Pass-A").token
        val tokenB = api.signIn("b", "Pass-B").token

        assertThat(api.transactionIds(tokenA)).containsExactly("tx-1", "tx-2")
        assertThat(api.transactionIds(tokenB)).containsExactly("tx-3")
    }

    @Test
    fun `sends nothing without a valid token`() = runTest {
        val api = api()
        api.signIn("a", "Pass-A")

        assertThat(api.getTransactions("invented")).isEqualTo(UNAUTHORIZED)
        assertThat(api.getTransactions("user-a")).isEqualTo(UNAUTHORIZED)
    }

    @Test
    fun `sends nothing when the token has expired`() = runTest {
        val api = api()
        val token = api.signIn("a", "Pass-A").token

        clock.advanceBy(TokenStore.LIFETIME)

        assertThat(api.getTransactions(token)).isEqualTo(UNAUTHORIZED)
    }

    @Test
    fun `sends nothing after logout, and keeps the session of the other user`() = runTest {
        val api = api()
        val tokenA = api.signIn("a", "Pass-A").token
        val tokenB = api.signIn("b", "Pass-B").token

        assertThat(api.logout(tokenA)).isEqualTo(Outcome.Success(Unit))

        assertThat(api.getTransactions(tokenA)).isEqualTo(UNAUTHORIZED)
        assertThat(api.transactionIds(tokenB)).containsExactly("tx-3")
    }

    @Test
    fun `accepts a logout with a token that is not valid`() = runTest {
        assertThat(api().logout("invented")).isEqualTo(Outcome.Success(Unit))
    }

    @Test
    fun `reports missing or damaged data as unavailable`() = runTest {
        val api = api()
        val tokenA = api.signIn("a", "Pass-A").token
        val tokenB = api.signIn("b", "Pass-B").token
        files["transactions/user-a.json"] = "[{"
        files.remove("transactions/user-b.json")
        files["users.json"] = "[]"

        assertThat(api.getTransactions(tokenA)).isEqualTo(UNAVAILABLE)
        assertThat(api.getTransactions(tokenB)).isEqualTo(UNAVAILABLE)
        assertThat(api.login("a", "Pass-A")).isEqualTo(UNAVAILABLE)
    }

    @Test
    fun `does not reveal the token as text`() = runTest {
        assertThat(api().signIn("a", "Pass-A").toString()).isEqualTo("LoginResponse(***)")
    }

    private fun TestScope.api() = FakeBankApi(
        assets = { path -> files[path] ?: throw FileNotFoundException(path) },
        passwordHasher = hasher,
        tokenStore = TokenStore(File(folder.root, "tokens.json"), clock),
        dispatcher = StandardTestDispatcher(testScheduler),
    )

    private suspend fun FakeBankApi.signIn(username: String, password: String): LoginResponse =
        (login(username, password) as Outcome.Success).value

    private suspend fun FakeBankApi.transactionIds(token: String): List<String> =
        (getTransactions(token) as Outcome.Success).value.map { it.id }

    private fun user(id: String, username: String, password: String): UserRecord {
        val salt = "salt of $username".toByteArray()
        return UserRecord(
            id = id,
            username = username,
            name = "Name of $username",
            passwordSalt = Base64.getEncoder().encodeToString(salt),
            passwordHash = Base64.getEncoder().encodeToString(hasher.hash(password, salt, ITERATIONS, 32)),
            passwordIterations = ITERATIONS,
        )
    }

    /** Builds the JSON of a file from pairs of transaction id and owner id. */
    private fun transactions(vararg records: Pair<String, String>): String =
        records.joinToString(prefix = "[", postfix = "]") { (id, ownerId) ->
            """
            {"id":"$id","ownerId":"$ownerId","description":"Coffee","amountCents":100,
            "type":"EXPENSE","date":"2026-01-15T10:00:00Z"}
            """.trimIndent()
        }

    private companion object {
        const val ITERATIONS = 10
        val INVALID = Outcome.Failure(BankError.InvalidCredentials)
        val UNAUTHORIZED = Outcome.Failure(BankError.Unauthorized)
        val UNAVAILABLE = Outcome.Failure(BankError.Unavailable)
    }
}
