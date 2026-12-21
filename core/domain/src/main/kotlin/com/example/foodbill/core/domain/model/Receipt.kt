package com.example.foodbill.core.domain.model

data class ReceiptItem(
    val name: String,
    val quantity: Double,
    val price: Money,
    val total: Money,
)

data class ParsedReceipt(
    val text: String,
    val items: List<ReceiptItem>,
    val serviceCharge: Money,
    val total: Money?,
)

sealed interface ReceiptScanProgress {
    data class Recognizing(val sourceName: String, val percent: Int) : ReceiptScanProgress
    data class Imported(val result: ReceiptImport) : ReceiptScanProgress
}

data class ReceiptImport(
    val sourceName: String,
    val rawText: String,
    val items: List<ReceiptItem>,
    val receiptTotal: Money?,
    val serviceCharge: Money,
) {
    val itemsTotal: Money get() = items.map(ReceiptItem::total).sum()
}
