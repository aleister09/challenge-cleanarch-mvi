package com.aleister09.challenge.core.data.session

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.data.di.IoDispatcher
import com.aleister09.challenge.core.domain.model.Session
import com.aleister09.challenge.core.domain.repository.SessionRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The open session, in memory and in an encrypted file. There is one instance, so every screen sees the same session. */
@Singleton
internal class EncryptedSessionRepository
@Inject
constructor(
    private val file: SessionFile,
    private val bankApi: BankApi,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
) : SessionRepository,
    SessionStorage {
    /** Guards [current], [isLoaded] and the file, so that they always change together. */
    private val mutex = Mutex()
    private val current = MutableStateFlow<StoredSession?>(null)
    private var isLoaded = false

    override val session: Flow<Session?> = flow {
        withLoadedSession { }
        emitAll(current.map { it?.toDomain() }.distinctUntilChanged())
    }

    override suspend fun open(response: LoginResponse, expiresAt: Instant): Session = withLoadedSession {
        val session = StoredSession(response.token, response.userId, response.userName, expiresAt.toEpochMilli())
        store(session)
        session.toDomain()
    }

    override suspend fun getToken(): String? = withLoadedSession { current.value?.token }

    override suspend fun close(token: String) = withLoadedSession {
        if (current.value?.token == token) discard()
    }

    override suspend fun extendSession(expiresAt: Instant) = withLoadedSession {
        current.value?.let { store(it.copy(expiresAtMillis = expiresAt.toEpochMilli())) }
        Unit
    }

    // It must finish even if the screen that asked for it goes away.
    override suspend fun logout() = withContext(NonCancellable) {
        val token = withLoadedSession {
            val token = current.value?.token
            discard()
            token
        }
        // The phone is already clean. If the server fails, the token still expires on its own.
        if (token != null) bankApi.logout(token)
        Unit
    }

    private fun store(session: StoredSession) {
        file.write(session)
        current.value = session
    }

    private fun discard() {
        file.delete()
        current.value = null
    }

    /** Runs [block] with the lock held, after reading the file the first time. */
    private suspend fun <T> withLoadedSession(block: () -> T): T = withContext(dispatcher) {
        mutex.withLock {
            if (!isLoaded) {
                current.value = file.read()
                isLoaded = true
            }
            block()
        }
    }
}
