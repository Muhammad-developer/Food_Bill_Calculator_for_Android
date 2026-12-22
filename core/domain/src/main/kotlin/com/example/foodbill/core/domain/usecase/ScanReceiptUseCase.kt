package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.DishName
import com.example.foodbill.core.domain.model.ReceiptImport
import com.example.foodbill.core.domain.model.ReceiptItem
import com.example.foodbill.core.domain.model.ReceiptScanProgress
import com.example.foodbill.core.domain.receipt.ReceiptTextParser
import com.example.foodbill.core.domain.repository.BillRepository
import com.example.foodbill.core.domain.repository.ReceiptScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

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
            drafts = receipt.items.map(::draftOf),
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

    private fun draftOf(item: ReceiptItem): DishDraft {
        val count = item.quantity.roundToInt()
        val countable = count in 2..DishName.MAX_QUANTITY && abs(item.quantity - count) < WHOLE_TOLERANCE
        return DishDraft(item.name, item.total, if (countable) count else 1)
    }

    private companion object {
        const val WHOLE_TOLERANCE = 0.001
        const val MAX_PERCENT = 100
    }
}
