package com.aleister09.challenge.core.data.session

import com.aleister09.challenge.core.data.file.replaceContents
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Keeps the session encrypted in [file].
 *
 * A session that cannot be read or written is only a session that does not survive a restart, so
 * the failures end here: the user signs in again.
 */
internal class SessionFile(private val file: File, private val cipher: SessionCipher) {
    /** Returns null when there is no session, and deletes a session that cannot be read. */
    fun read(): StoredSession? {
        if (!file.exists()) return null
        val session = nullOnFailure {
            Json.decodeFromString<StoredSession>(cipher.decrypt(file.readBytes()).decodeToString())
        }
        if (session == null) delete()
        return session
    }

    fun write(session: StoredSession) {
        val written = nullOnFailure {
            file.replaceContents(cipher.encrypt(Json.encodeToString(session).encodeToByteArray()))
        }
        // An older session must not stay behind when the new one could not be written.
        if (written == null) delete()
    }

    /** Also deletes the key, so that a leftover copy of the file cannot be decrypted. */
    fun delete() {
        file.delete()
        nullOnFailure { cipher.deleteKey() }
    }

    private inline fun <T> nullOnFailure(block: () -> T): T? = try {
        block()
    } catch (_: IOException) {
        null
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: ProviderException) {
        // Keystore reports some hardware failures with this unchecked exception.
        null
    }
}
