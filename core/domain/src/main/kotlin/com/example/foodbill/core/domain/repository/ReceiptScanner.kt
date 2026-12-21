package com.example.foodbill.core.domain.repository

import com.example.foodbill.core.domain.model.ContentUri

interface ReceiptScanner {

    suspend fun prepare()

    suspend fun sourceName(image: ContentUri): String

    suspend fun recognizeText(image: ContentUri, onProgress: (percent: Int) -> Unit): String
}
