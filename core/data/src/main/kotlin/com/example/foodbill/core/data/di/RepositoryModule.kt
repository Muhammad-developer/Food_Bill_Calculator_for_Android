package com.example.foodbill.core.data.di

import com.example.foodbill.core.data.repository.DataStoreWalletRepository
import com.example.foodbill.core.data.repository.RoomBillRepository
import com.example.foodbill.core.data.repository.RoomPeopleRepository
import com.example.foodbill.core.domain.repository.BillRepository
import com.example.foodbill.core.domain.repository.PeopleRepository
import com.example.foodbill.core.domain.wallet.WalletRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface RepositoryModule {

    @Binds
    fun bindPeopleRepository(repository: RoomPeopleRepository): PeopleRepository

    @Binds
    fun bindBillRepository(repository: RoomBillRepository): BillRepository

    @Binds
    fun bindWalletRepository(repository: DataStoreWalletRepository): WalletRepository
}
