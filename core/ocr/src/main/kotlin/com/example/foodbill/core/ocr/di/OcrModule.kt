package com.example.foodbill.core.ocr.di

import com.example.foodbill.core.domain.repository.ReceiptScanner
import com.example.foodbill.core.ocr.TesseractReceiptScanner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface OcrModule {

    @Binds
    fun bindReceiptScanner(scanner: TesseractReceiptScanner): ReceiptScanner
}
