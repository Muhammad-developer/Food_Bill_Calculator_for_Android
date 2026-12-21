package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.fake.FakeBillRepository
import com.example.foodbill.core.domain.fake.FakePeopleRepository
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.ReceiptScanProgress
import com.example.foodbill.core.domain.model.SharedCostType
import com.example.foodbill.core.domain.receipt.ReceiptTextParser
import com.example.foodbill.core.domain.repository.ReceiptScanner
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanReceiptUseCaseTest {

    private val receiptText = """
        Наименование Кол Цена Сумма
        Чой сиёх 2 2 4
        Гуляш 0,5п 1 14 14
        За обслуживание 12.93
        К оплате: 30,93
    """.trimIndent()

    private val scanner = object : ReceiptScanner {
        override suspend fun prepare() = Unit
        override suspend fun sourceName(image: ContentUri) = "check.jpg"
        override suspend fun recognizeText(image: ContentUri, onProgress: (percent: Int) -> Unit): String {
            onProgress(50)
            return "\n$receiptText\n"
        }
    }

    @Test
    fun `reports progress and imports recognized dishes with service charge`() = runBlocking {
        val bill = FakeBillRepository(FakePeopleRepository())
        bill.setSharedCost(SharedCostType.Bread, Money(300))

        val progress = ScanReceiptUseCase(scanner, ReceiptTextParser(), bill)(ContentUri("content://receipt")).toList()

        assertEquals(ReceiptScanProgress.Recognizing("check.jpg", 0), progress[0])
        assertEquals(ReceiptScanProgress.Recognizing("check.jpg", 50), progress[1])
        val result = (progress.last() as ReceiptScanProgress.Imported).result
        assertEquals("check.jpg", result.sourceName)
        assertEquals(receiptText, result.rawText)
        assertEquals(listOf("Чой сиёх", "Гуляш 0,5п"), bill.dishes.value.map { it.name })
        assertEquals(Money(1293), bill.sharedCosts.value[SharedCostType.Service])
        assertEquals(Money(300), bill.sharedCosts.value[SharedCostType.Bread])
        assertEquals(Money(3093), result.receiptTotal)
        assertEquals(Money(1800), result.itemsTotal)
    }
}
