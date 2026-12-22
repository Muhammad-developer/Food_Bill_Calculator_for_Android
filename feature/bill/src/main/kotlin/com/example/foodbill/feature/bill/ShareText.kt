package com.example.foodbill.feature.bill

import android.content.res.Resources
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.wallet.Wallet
import com.example.foodbill.core.designsystem.R as DesignR

internal object ShareText {

    fun build(resources: Resources, summary: BillSummary, wallet: Wallet?): String = buildList {
        add(resources.getString(R.string.bill_share_header, summary.total.format(resources)))
        summary.participants.forEach { participant ->
            val amount = participant.total.format(resources)
            add(resources.getString(R.string.bill_share_line, participant.person.name, amount))
        }
        if (summary.unassigned.isPositive) {
            add(resources.getString(R.string.bill_share_unassigned, summary.unassigned.format(resources)))
        }
        wallet?.let { add(resources.getString(R.string.bill_share_wallet, it.describe())) }
    }.joinToString("\n")

    private fun Money.format(resources: Resources): String =
        resources.getString(DesignR.string.designsystem_money_amount, toDecimalString())

    private fun Wallet.describe(): String = listOfNotNull(title, formattedNumber).joinToString(" · ")
}
