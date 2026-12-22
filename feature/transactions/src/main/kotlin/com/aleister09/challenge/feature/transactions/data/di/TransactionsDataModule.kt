package com.aleister09.challenge.feature.transactions.data.di

import com.aleister09.challenge.feature.transactions.data.BankTransactionsRepository
import com.aleister09.challenge.feature.transactions.domain.repository.TransactionsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class TransactionsDataModule {
    @Binds
    abstract fun bindTransactionsRepository(repository: BankTransactionsRepository): TransactionsRepository
}
