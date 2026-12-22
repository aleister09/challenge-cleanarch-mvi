package com.aleister09.challenge.core.data.bank.fake

import java.security.MessageDigest
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject

/**
 * Checks passwords against the PBKDF2-HMAC-SHA256 hashes of the simulated server.
 *
 * It is slow on purpose, so that guessing passwords is expensive. Never call it on the main thread.
 */
internal class PasswordHasher
@Inject
constructor() {
    fun matches(password: String, user: UserRecord): Boolean {
        val decoder = Base64.getDecoder()
        val expected = decoder.decode(user.passwordHash)
        val actual = hash(
            password = password,
            salt = decoder.decode(user.passwordSalt),
            iterations = user.passwordIterations,
            sizeInBytes = expected.size,
        )
        // Takes the same time wherever the first difference is, so the time reveals nothing about the hash.
        return MessageDigest.isEqual(expected, actual)
    }

    fun hash(password: String, salt: ByteArray, iterations: Int, sizeInBytes: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, sizeInBytes * Byte.SIZE_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private companion object {
        const val ALGORITHM = "PBKDF2WithHmacSHA256"
    }
}
