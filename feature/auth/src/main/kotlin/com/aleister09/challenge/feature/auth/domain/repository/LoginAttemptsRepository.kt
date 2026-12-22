package com.aleister09.challenge.feature.auth.domain.repository

import com.aleister09.challenge.feature.auth.domain.model.LoginAttempts

/**
 * Remembers failed logins, also after the app restarts.
 *
 * It treats every username the same way, whether or not the user exists.
 */
interface LoginAttemptsRepository {
    suspend fun get(username: String): LoginAttempts

    suspend fun save(username: String, attempts: LoginAttempts)

    suspend fun clear(username: String)
}
