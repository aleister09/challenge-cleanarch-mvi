package com.aleister09.challenge.core.data.bank.fake

import kotlinx.serialization.Serializable

/**
 * A user as the simulated server stores it. It never leaves the server.
 *
 * [passwordSalt] and [passwordHash] are in Base64. The hash is PBKDF2-HMAC-SHA256.
 */
@Serializable
internal data class UserRecord(
    val id: String,
    val username: String,
    val name: String,
    val passwordSalt: String,
    val passwordHash: String,
    val passwordIterations: Int,
) {
    /** Hides the contents, so that the hash cannot end up in a log by accident. */
    override fun toString(): String = "UserRecord(***)"
}
