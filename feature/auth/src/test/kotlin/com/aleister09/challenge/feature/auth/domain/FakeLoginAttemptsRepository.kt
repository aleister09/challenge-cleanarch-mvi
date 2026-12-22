package com.aleister09.challenge.feature.auth.domain

import com.aleister09.challenge.feature.auth.domain.model.LoginAttempts
import com.aleister09.challenge.feature.auth.domain.repository.LoginAttemptsRepository

class FakeLoginAttemptsRepository : LoginAttemptsRepository {
    private val attemptsByUsername = mutableMapOf<String, LoginAttempts>()

    override suspend fun get(username: String): LoginAttempts = attemptsByUsername[username] ?: LoginAttempts()

    override suspend fun save(username: String, attempts: LoginAttempts) {
        attemptsByUsername[username] = attempts
    }

    override suspend fun clear(username: String) {
        attemptsByUsername.remove(username)
    }
}
