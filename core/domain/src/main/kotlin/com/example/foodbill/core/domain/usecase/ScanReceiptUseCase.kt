package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.ReceiptImport
import com.example.foodbill.core.domain.model.ReceiptScanProgress
import com.example.foodbill.core.domain.receipt.ReceiptTextParser
import com.example.foodbill.core.domain.repository.BillRepository
import com.example.foodbill.core.domain.repository.ReceiptScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import javax.inject.Inject

class ScanReceiptUseCase @Inject constructor(
    private val scanner: ReceiptScanner,
    private val parser: ReceiptTextParser,
    private val billRepository: BillRepository,
) {
    operator fun invoke(image: ContentUri): Flow<ReceiptScanProgress> = channelFlow {
        val sourceName = scanner.sourceName(image)
        send(ReceiptScanProgress.Recognizing(sourceName, percent = 0))

        val text = scanner.recognizeText(image) { percent ->
            trySend(ReceiptScanProgress.Recognizing(sourceName, percent.coerceIn(0, MAX_PERCENT)))
        }
        val receipt = parser.parse(text)
        billRepository.importReceipt(
            drafts = receipt.items.map { DishDraft(it.name, it.price) },
            serviceCharge = receipt.serviceCharge,
        )

        val result = ReceiptImport(
            sourceName = sourceName,
            rawText = receipt.text,
            items = receipt.items,
            receiptTotal = receipt.total,
            serviceCharge = receipt.serviceCharge,
        )
        send(ReceiptScanProgress.Imported(result))
    }

    private companion object {
        const val MAX_PERCENT = 100
    }
}
