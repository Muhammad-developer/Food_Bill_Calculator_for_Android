package com.example.foodbill.core.domain.wallet

import kotlinx.coroutines.flow.Flow

interface WalletRepository {

    fun observeWallet(): Flow<String?>

    suspend fun saveWallet(raw: String?)
}
