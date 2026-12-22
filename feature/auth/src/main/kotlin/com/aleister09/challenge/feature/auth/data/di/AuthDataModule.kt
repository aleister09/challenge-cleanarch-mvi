package com.aleister09.challenge.feature.auth.data.di

import android.content.Context
import com.aleister09.challenge.core.data.di.IoDispatcher
import com.aleister09.challenge.feature.auth.data.BankAuthRepository
import com.aleister09.challenge.feature.auth.data.FileLoginAttemptsRepository
import com.aleister09.challenge.feature.auth.domain.repository.AuthRepository
import com.aleister09.challenge.feature.auth.domain.repository.LoginAttemptsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AuthDataModule {
    @Binds
    abstract fun bindAuthRepository(repository: BankAuthRepository): AuthRepository

    companion object {
        /** One instance for the whole app, because it guards the file against simultaneous changes. */
        @Provides
        @Singleton
        fun provideLoginAttemptsRepository(
            @ApplicationContext context: Context,
            @IoDispatcher dispatcher: CoroutineDispatcher,
        ): LoginAttemptsRepository =
            FileLoginAttemptsRepository(File(context.noBackupFilesDir, "login_attempts.json"), dispatcher)
    }
}
