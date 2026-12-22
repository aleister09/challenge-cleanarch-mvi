package com.aleister09.challenge.core.data.di

import android.content.Context
import com.aleister09.challenge.core.data.bank.BankApi
import com.aleister09.challenge.core.data.bank.fake.AndroidBankAssets
import com.aleister09.challenge.core.data.bank.fake.BankAssets
import com.aleister09.challenge.core.data.bank.fake.FakeBankApi
import com.aleister09.challenge.core.data.bank.fake.TokenStore
import com.aleister09.challenge.core.data.session.EncryptedSessionRepository
import com.aleister09.challenge.core.data.session.KeystoreSessionCipher
import com.aleister09.challenge.core.data.session.SessionCipher
import com.aleister09.challenge.core.data.session.SessionFile
import com.aleister09.challenge.core.data.session.SessionStorage
import com.aleister09.challenge.core.domain.repository.SessionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds
    abstract fun bindBankApi(api: FakeBankApi): BankApi

    @Binds
    abstract fun bindBankAssets(assets: AndroidBankAssets): BankAssets

    @Binds
    abstract fun bindSessionRepository(repository: EncryptedSessionRepository): SessionRepository

    @Binds
    abstract fun bindSessionStorage(repository: EncryptedSessionRepository): SessionStorage

    @Binds
    abstract fun bindSessionCipher(cipher: KeystoreSessionCipher): SessionCipher

    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemUTC()

        @Provides
        @IoDispatcher
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

        /** One instance for the whole app, because it guards the file against simultaneous changes. */
        @Provides
        @Singleton
        fun provideTokenStore(@ApplicationContext context: Context, clock: Clock): TokenStore =
            TokenStore(File(context.noBackupFilesDir, "bank_tokens.json"), clock)

        @Provides
        fun provideSessionFile(@ApplicationContext context: Context, cipher: SessionCipher): SessionFile =
            SessionFile(File(context.noBackupFilesDir, "session"), cipher)
    }
}
