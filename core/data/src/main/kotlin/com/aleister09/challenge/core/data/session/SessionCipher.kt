package com.aleister09.challenge.core.data.session

import java.security.GeneralSecurityException

/** Encrypts the stored session. */
internal interface SessionCipher {
    @Throws(GeneralSecurityException::class)
    fun encrypt(plain: ByteArray): ByteArray

    /** Fails when [encrypted] was changed or when its key no longer exists. */
    @Throws(GeneralSecurityException::class)
    fun decrypt(encrypted: ByteArray): ByteArray

    /** Makes everything encrypted until now unreadable for good. */
    @Throws(GeneralSecurityException::class)
    fun deleteKey()
}
