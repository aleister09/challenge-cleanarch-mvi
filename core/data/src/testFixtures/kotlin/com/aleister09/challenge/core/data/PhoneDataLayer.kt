package com.aleister09.challenge.core.data

import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.fake.BankAssets
import com.aleister09.challenge.core.data.bank.fake.FakeBankApi
import com.aleister09.challenge.core.data.bank.fake.PasswordHasher
import com.aleister09.challenge.core.data.bank.fake.TokenStore
import com.aleister09.challenge.core.data.session.EncryptedSessionRepository
import com.aleister09.challenge.core.data.session.FakeSessionCipher
import com.aleister09.challenge.core.data.session.SessionFile
import com.aleister09.challenge.core.data.session.SessionStorage
import com.aleister09.challenge.core.domain.repository.SessionRepository
import java.io.File
import java.time.Clock
import kotlinx.coroutines.CoroutineDispatcher

/**
 * The real data layer of one phone, for the tests of the features.
 *
 * It uses the demo data and the same classes as the app. Only the cipher is fake, because Android
 * Keystore does not exist on the computer.
 *
 * [folder] is the storage of the phone. [restart] opens the app again with whatever is in it.
 */
class PhoneDataLayer private constructor(
    private val folder: File,
    private val clock: Clock,
    val dispatcher: CoroutineDispatcher,
    private val cipher: FakeSessionCipher,
) {
    constructor(folder: File, clock: Clock, dispatcher: CoroutineDispatcher) :
        this(folder, clock, dispatcher, FakeSessionCipher())

    // Gradle runs the tests of a module from the folder of that module.
    private val assets = BankAssets { path -> File("../../core/data/src/main/assets/bank/$path").readText() }

    val bankApi: BankApi =
        FakeBankApi(assets, PasswordHasher(), TokenStore(File(folder, "tokens.json"), clock), dispatcher)

    private val repository =
        EncryptedSessionRepository(SessionFile(File(folder, "session"), cipher), bankApi, dispatcher)

    val sessionRepository: SessionRepository = repository
    val sessionStorage: SessionStorage = repository

    fun restart() = PhoneDataLayer(folder, clock, dispatcher, cipher)
}
