package com.example.foodbill.core.domain.repository

import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.wallet.Wallet

interface BillReportExporter {

    suspend fun export(summary: BillSummary, wallet: Wallet?): ContentUri
}
