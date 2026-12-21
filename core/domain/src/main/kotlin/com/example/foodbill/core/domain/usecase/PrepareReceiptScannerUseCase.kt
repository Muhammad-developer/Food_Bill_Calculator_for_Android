package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.repository.ReceiptScanner
import javax.inject.Inject

class PrepareReceiptScannerUseCase @Inject constructor(
    private val scanner: ReceiptScanner,
) {
    suspend operator fun invoke() = scanner.prepare()
}
