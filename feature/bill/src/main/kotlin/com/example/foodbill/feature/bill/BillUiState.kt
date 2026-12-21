package com.example.foodbill.feature.bill

import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.ReceiptImport
import com.example.foodbill.core.domain.model.ReceiptScanException
import com.example.foodbill.core.domain.wallet.Wallet

data class BillUiState(
    val storage: StorageStatus = StorageStatus.Loading,
    val people: List<Person> = emptyList(),
    val bill: Bill = Bill(),
    val summary: BillSummary = BillSummary(),
    val receiptScan: ReceiptScanUiState = ReceiptScanUiState.Idle,
    val isExporting: Boolean = false,
    val wallet: Wallet? = null,
) {
    val canReset: Boolean get() = !bill.isEmpty

    val canExport: Boolean get() = summary.participantCount > 0 && !isExporting
}

enum class StorageStatus {
    Loading,
    Ready,
    Unavailable,
}

sealed interface ReceiptScanUiState {

    data object Idle : ReceiptScanUiState

    data class Scanning(val sourceName: String?, val percent: Int) : ReceiptScanUiState

    data class Completed(val result: ReceiptImport) : ReceiptScanUiState

    data class Failed(val sourceName: String?, val error: ScanError) : ReceiptScanUiState
}

sealed interface ScanError {
    data class Recognition(val reason: ReceiptScanException.Reason) : ScanError
    data object Timeout : ScanError
    data object Unexpected : ScanError
}
