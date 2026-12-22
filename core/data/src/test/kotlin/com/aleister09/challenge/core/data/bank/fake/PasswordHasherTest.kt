package com.aleister09.challenge.core.data.bank.fake

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import java.util.Base64
import kotlinx.serialization.json.Json
import org.junit.Test

class PasswordHasherTest {
    private val hasher = PasswordHasher()

    // Published PBKDF2-HMAC-SHA256 vectors: they prove that the hash is the standard one.
    @Test
    fun `gives the published result for one iteration`() {
        assertThat(hash("password", "salt", iterations = 1).toHexString())
            .isEqualTo("120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b")
    }

    @Test
    fun `gives the published result for many iterations`() {
        assertThat(hash("password", "salt", iterations = 4096).toHexString())
            .isEqualTo("c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a")
    }

    @Test
    fun `gives a different hash for the same password with another salt`() {
        assertThat(hash("password", "salt-a")).isNotEqualTo(hash("password", "salt-b"))
    }

    @Test
    fun `accepts the correct password`() {
        assertThat(hasher.matches("Correct-1", user("Correct-1"))).isTrue()
    }

    @Test
    fun `rejects a wrong password`() {
        val user = user("Correct-1")

        listOf("Wrong-1", "correct-1", "Correct-1 ", "Correct-", "").forEach { password ->
            assertWithMessage("'$password'").that(hasher.matches(password, user)).isFalse()
        }
    }

    @Test
    fun `tells accented letters apart`() {
        val user = user("contraseña")

        assertThat(hasher.matches("contraseña", user)).isTrue()
        assertThat(hasher.matches("contrasena", user)).isFalse()
    }

    @Test
    fun `accepts each demo password only for its own user`() {
        val passwords = mapOf("ana" to "Ana-Demo-2026", "luis" to "Luis-Demo-2026")
        val users = Json.decodeFromString<List<UserRecord>>(readBankAsset("users.json"))

        assertThat(users.map { it.username }).containsExactlyElementsIn(passwords.keys)
        users.forEach { user ->
            passwords.forEach { (owner, password) ->
                assertWithMessage("password of $owner for ${user.username}")
                    .that(hasher.matches(password, user))
                    .isEqualTo(owner == user.username)
            }
        }
    }

    private fun hash(password: String, salt: String, iterations: Int = TEST_ITERATIONS): ByteArray =
        hasher.hash(password, salt.toByteArray(), iterations, HASH_SIZE)

    private fun user(password: String) = UserRecord(
        id = "user-a",
        username = "a",
        name = "A",
        passwordSalt = Base64.getEncoder().encodeToString("salt".toByteArray()),
        passwordHash = Base64.getEncoder().encodeToString(hash(password, "salt")),
        passwordIterations = TEST_ITERATIONS,
    )

    private companion object {
        /** Few iterations keep the tests fast. The demo users use the real number. */
        const val TEST_ITERATIONS = 10
        const val HASH_SIZE = 32
    }
}
