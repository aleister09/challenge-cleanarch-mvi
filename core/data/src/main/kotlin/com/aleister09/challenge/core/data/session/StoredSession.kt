package com.aleister09.challenge.core.data.session

import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.model.User
import com.aleister09.challenge.core.domain.model.UserId
import java.time.Instant
import kotlinx.serialization.Serializable

/** The open session with its token, as it is written in the encrypted file. */
@Serializable
internal data class StoredSession(
    val token: String,
    val userId: String,
    val userName: String,
    val expiresAtMillis: Long,
) {
    /** The token stays behind: the domain never sees it. */
    fun toDomain() = Session(User(UserId(userId), userName), Instant.ofEpochMilli(expiresAtMillis))

    /** Hides the token, so that it cannot end up in a log by accident. */
    override fun toString(): String = "StoredSession(***)"
}
