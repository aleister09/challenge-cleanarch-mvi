package com.aleister09.challenge.core.data.session

import java.security.GeneralSecurityException

/** Flips every bit instead of encrypting. Like the real one, it cannot decrypt once the key is gone. */
internal class FakeSessionCipher : SessionCipher {
    var hasKey = false
        private set
    var isBroken = false

    override fun encrypt(plain: ByteArray): ByteArray {
        if (isBroken) throw GeneralSecurityException("Broken on purpose")
        hasKey = true
        return plain.flipped()
    }

    override fun decrypt(encrypted: ByteArray): ByteArray {
        if (isBroken || !hasKey) throw GeneralSecurityException("There is no key")
        return encrypted.flipped()
    }

    override fun deleteKey() {
        hasKey = false
    }

    private fun ByteArray.flipped() = ByteArray(size) { index -> (this[index].toInt() xor 0xFF).toByte() }
}
