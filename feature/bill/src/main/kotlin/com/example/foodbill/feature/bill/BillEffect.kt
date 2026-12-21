package com.example.foodbill.feature.bill

import androidx.annotation.StringRes
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.wallet.Wallet

sealed interface BillEffect {
    data class ShareReport(val file: ContentUri, val summary: BillSummary, val wallet: Wallet?) : BillEffect
    data class ShowMessage(@param:StringRes val message: Int) : BillEffect
}
