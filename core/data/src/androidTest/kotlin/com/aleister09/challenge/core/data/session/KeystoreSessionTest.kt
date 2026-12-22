package com.aleister09.challenge.core.data.session

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a device, because Android Keystore does not exist on the computer. */
@RunWith(AndroidJUnit4::class)
class KeystoreSessionTest {
    private val cipher = KeystoreSessionCipher()
    private val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "session-test")

    @Before
    @After
    fun deleteSession() = SessionFile(file, cipher).delete()

    @Test
    fun decryptsWhatItEncrypted() {
        val encrypted = cipher.encrypt(PLAIN)

        // Another instance, as after a restart.
        assertThat(KeystoreSessionCipher().decrypt(encrypted)).isEqualTo(PLAIN)
    }

    @Test
    fun encryptsTheSameDataDifferentlyEachTime() {
        assertThat(cipher.encrypt(PLAIN)).isNotEqualTo(cipher.encrypt(PLAIN))
    }

    @Test
    fun rejectsDataThatWasChanged() {
        val encrypted = cipher.encrypt(PLAIN)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()

        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(encrypted) }
    }

    @Test
    fun cannotDecryptAfterTheKeyIsDeleted() {
        val encrypted = cipher.encrypt(PLAIN)

        cipher.deleteKey()

        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(encrypted) }
    }

    @Test
    fun cannotDecryptWithAnotherKey() {
        val encrypted = cipher.encrypt(PLAIN)
        cipher.deleteKey()
        cipher.encrypt(PLAIN)

        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(encrypted) }
    }

    @Test
    fun neverExposesTheKey() {
        cipher.encrypt(PLAIN)

        val key = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.getKey("session", null)
        assertThat(key).isNotNull()
        assertThat(key.encoded).isNull()
    }

    @Test
    fun restoresTheSessionFromTheEncryptedFile() {
        SessionFile(file, cipher).write(SESSION)

        assertThat(SessionFile(file, KeystoreSessionCipher()).read()).isEqualTo(SESSION)
        assertThat(file.readBytes().decodeToString()).doesNotContain(SESSION.token)
    }

    @Test
    fun restoresNothingAfterLogout() {
        SessionFile(file, cipher).write(SESSION)
        val copy = file.readBytes()

        SessionFile(file, cipher).delete()
        assertThat(SessionFile(file, cipher).read()).isNull()

        // Not even with a copy of the file made before the logout.
        file.writeBytes(copy)
        assertThat(SessionFile(file, cipher).read()).isNull()
    }

    private companion object {
        val PLAIN = "secret".encodeToByteArray()
        val SESSION = StoredSession("token-a", "user-a", "Ana", 1_768_471_500_000)
    }
}
