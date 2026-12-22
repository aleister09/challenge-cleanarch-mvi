package com.aleister09.challenge.feature.auth.data

import com.aleister09.challenge.core.data.file.replaceContents
import com.aleister09.challenge.feature.auth.domain.model.LoginAttempts
import com.aleister09.challenge.feature.auth.domain.repository.LoginAttemptsRepository
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.time.Instant
import java.util.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Keeps the failed logins in [file], so that restarting the app does not end a lockout.
 *
 * The file has a hash of each username instead of its text, because people sometimes type the
 * password in the wrong field.
 */
internal class FileLoginAttemptsRepository(private val file: File, private val dispatcher: CoroutineDispatcher) :
    LoginAttemptsRepository {
    private val mutex = Mutex()
    private var records: Map<String, AttemptsRecord>? = null

    override suspend fun get(username: String): LoginAttempts = withRecords { records ->
        records[hash(username)]?.toDomain() ?: LoginAttempts()
    }

    override suspend fun save(username: String, attempts: LoginAttempts) = withRecords { records ->
        store(records + (hash(username) to attempts.toRecord()))
    }

    override suspend fun clear(username: String) = withRecords { records ->
        store(records - hash(username))
    }

    private suspend fun <T> withRecords(block: (Map<String, AttemptsRecord>) -> T): T = withContext(dispatcher) {
        mutex.withLock { block(records ?: read().also { records = it }) }
    }

    private fun read(): Map<String, AttemptsRecord> = try {
        if (file.exists()) Json.decodeFromString(file.readText()) else emptyMap()
    } catch (_: IOException) {
        emptyMap()
    } catch (_: SerializationException) {
        emptyMap()
    }

    private fun store(newRecords: Map<String, AttemptsRecord>) {
        records = newRecords
        try {
            file.replaceContents(Json.encodeToString(newRecords).encodeToByteArray())
        } catch (_: IOException) {
            // The lockout still works from memory until the app closes.
        }
    }

    private fun hash(username: String): String =
        Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(username.toByteArray()))

    private fun LoginAttempts.toRecord() = AttemptsRecord(failures, lockedUntil?.toEpochMilli())

    @Serializable
    private class AttemptsRecord(val failures: Int, val lockedUntilMillis: Long? = null) {
        fun toDomain() = LoginAttempts(failures, lockedUntilMillis?.let(Instant::ofEpochMilli))
    }
}
