package com.aleister09.challenge.core.data.bank.fake

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.BankError
import com.aleister09.challenge.core.data.bank.model.LoginResponse
import com.aleister09.challenge.core.data.bank.model.TransactionDto
import com.aleister09.challenge.core.data.di.IoDispatcher
import com.aleister09.challenge.core.domain.Outcome
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** A server that lives inside the app. It applies the same rules as a real one, with data from JSON files. */
internal class FakeBankApi
@Inject
constructor(
    private val assets: BankAssets,
    private val passwordHasher: PasswordHasher,
    private val tokenStore: TokenStore,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
) : BankApi {
    override suspend fun login(username: String, password: String): Outcome<LoginResponse, BankError> = respond {
        val users = Json.decodeFromString<List<UserRecord>>(assets.read("users.json"))
        if (users.isEmpty()) return@respond Outcome.Failure(BankError.Unavailable)

        val user = users.find { it.username == username }
        // An unknown user costs the same work, so the response time does not reveal which users exist.
        val matches = passwordHasher.matches(password, user ?: users.first())

        if (user != null && matches) {
            Outcome.Success(LoginResponse(tokenStore.issue(user.id), user.id, user.name))
        } else {
            Outcome.Failure(BankError.InvalidCredentials)
        }
    }

    override suspend fun logout(token: String): Outcome<Unit, BankError> = respond {
        Outcome.Success(tokenStore.revoke(token))
    }

    override suspend fun getTransactions(token: String): Outcome<List<TransactionDto>, BankError> = respond {
        // The token decides whose file is read. The data of other users is never loaded.
        val userId = tokenStore.findUserId(token) ?: return@respond Outcome.Failure(BankError.Unauthorized)
        Outcome.Success(Json.decodeFromString<List<TransactionDto>>(assets.read("transactions/$userId.json")))
    }

    /** Runs [block] off the main thread, and turns unreadable data into [BankError.Unavailable]. */
    private suspend fun <T> respond(block: suspend () -> Outcome<T, BankError>): Outcome<T, BankError> =
        withContext(dispatcher) {
            try {
                block()
            } catch (_: IOException) {
                Outcome.Failure(BankError.Unavailable)
            } catch (_: IllegalArgumentException) {
                // Damaged JSON or Base64.
                Outcome.Failure(BankError.Unavailable)
            }
        }
}
