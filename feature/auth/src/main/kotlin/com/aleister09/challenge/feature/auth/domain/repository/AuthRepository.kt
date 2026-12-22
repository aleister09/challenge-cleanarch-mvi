package com.aleister09.challenge.feature.auth.domain.repository

import com.aleister09.challenge.core.domain.Outcome
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.feature.auth.domain.error.LoginError

interface AuthRepository {
    /** Checks the credentials and, when they are valid, opens and stores a session. */
    suspend fun login(username: String, password: String): Outcome<Session, LoginError>
}
