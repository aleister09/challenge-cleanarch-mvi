package com.aleister09.challenge.core.data.bank.fake

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * The tokens that the simulated server has issued.
 *
 * They are kept in [file], because a real server would not forget them when the app restarts. Only
 * the hash of each token is written, so the file does not help to impersonate anyone.
 */
internal class TokenStore(private val file: File, private val clock: Clock) {
    private val mutex = Mutex()
    private val random = SecureRandom()

    /** Creates a token for [userId] that is valid for [LIFETIME]. */
    @Throws(IOException::class)
    suspend fun issue(userId: String): String = mutex.withLock {
        val token = encoder.encodeToString(ByteArray(TOKEN_BYTES).also(random::nextBytes))
        write(readActive() + TokenRecord(hash(token), userId, (clock.instant() + LIFETIME).toEpochMilli()))
        token
    }

    /** Returns the owner of [token], or null when it is unknown, has expired or was revoked. */
    @Throws(IOException::class)
    suspend fun findUserId(token: String): String? = mutex.withLock {
        val tokenHash = hash(token)
        readActive().find { it.tokenHash == tokenHash }?.userId
    }

    @Throws(IOException::class)
    suspend fun revoke(token: String) = mutex.withLock {
        val tokenHash = hash(token)
        write(readActive().filterNot { it.tokenHash == tokenHash })
    }

    private fun readActive(): List<TokenRecord> {
        if (!file.exists()) return emptyList()
        val records = try {
            Json.decodeFromString<List<TokenRecord>>(file.readText())
        } catch (_: SerializationException) {
            // A damaged file closes every session, which is safer than trusting it.
            emptyList()
        }
        val now = clock.instant()
        return records.filter { now < Instant.ofEpochMilli(it.expiresAtMillis) }
    }

    /** Replaces the file in one step, so that closing the app halfway cannot damage it. */
    private fun write(records: List<TokenRecord>) {
        val temporary = File(file.path + ".tmp")
        temporary.writeText(Json.encodeToString(records))
        Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    private fun hash(token: String): String =
        encoder.encodeToString(MessageDigest.getInstance("SHA-256").digest(token.toByteArray()))

    @Serializable
    private class TokenRecord(val tokenHash: String, val userId: String, val expiresAtMillis: Long)

    companion object {
        /** The longest a session can last, however active the user is. */
        val LIFETIME: Duration = Duration.ofMinutes(30)

        private const val TOKEN_BYTES = 32
        private val encoder = Base64.getUrlEncoder().withoutPadding()
    }
}
