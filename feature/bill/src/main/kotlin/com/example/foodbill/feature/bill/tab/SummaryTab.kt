package com.example.foodbill.feature.bill.tab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.AnimatedMoneyText
import com.example.foodbill.core.designsystem.component.BouncyButton
import com.example.foodbill.core.designsystem.component.BouncyOutlinedButton
import com.example.foodbill.core.designsystem.component.ButtonIconLabel
import com.example.foodbill.core.designsystem.component.EmptyState
import com.example.foodbill.core.designsystem.component.SummaryRow
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.format.describe
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.motion.staggerIn
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.ParticipantBill
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.BillUiState
import com.example.foodbill.feature.bill.R
import com.example.foodbill.feature.bill.ShareText
import com.example.foodbill.feature.bill.component.HeroPanel
import com.example.foodbill.feature.bill.component.WalletCard

private val RowShape = RoundedCornerShape(20.dp)

@Composable
internal fun SummaryTab(
    state: BillUiState,
    onAction: (BillAction) -> Unit,
    onCopy: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.summary
    val resources = LocalContext.current.resources
    TabList(modifier) {
        item(key = "hero") { HeroPanel(state = state, showSplitBar = true) }
        if (summary.participants.isEmpty()) {
            item(key = "empty") {
                EmptyState(icon = Icons.Default.Group, text = stringResource(R.string.bill_report_empty))
            }
        }
        itemsIndexed(summary.participants, key = { _, it -> "report-${it.person.id}" }) { index, participant ->
            ParticipantReport(
                participant = participant,
                dotColor = FoodBillTheme.colors.participant(index),
                modifier = Modifier
                    .animateItem(fadeInSpec = Motion.items, placementSpec = Motion.itemsOffset)
                    .staggerIn(index),
            )
        }
        if (summary.sharedTotal.isPositive || summary.unassigned.isPositive) {
            item(key = "totals") { Totals(summary) }
        }
        item(key = "wallet") {
            WalletCard(
                wallet = state.wallet,
                onSave = { onAction(BillAction.SaveWallet(it)) },
                onCopy = onCopy,
            )
        }
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BouncyButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(BillAction.ExportReport) },
                    enabled = state.canExport,
                ) {
                    val label = if (state.isExporting) R.string.bill_report_preparing else R.string.bill_report_share
                    ButtonIconLabel(Icons.Default.Share, stringResource(label))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BouncyOutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { onCopy(ShareText.build(resources, summary, state.wallet)) },
                        enabled = summary.participants.isNotEmpty(),
                    ) {
                        ButtonIconLabel(Icons.Default.ContentCopy, stringResource(R.string.bill_copy_summary))
                    }
                    BouncyOutlinedButton(modifier = Modifier.weight(1f), onClick = onReset, enabled = state.canReset) {
                        ButtonIconLabel(Icons.Default.Refresh, stringResource(R.string.bill_action_reset))
                    }
                }
            }
        }
    }
}

@Composable
private fun Totals(summary: BillSummary) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(RowShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SummaryRow(stringResource(R.string.bill_report_dishes), summary.dishesTotal.formatted())
        SummaryRow(stringResource(R.string.bill_report_shared), summary.sharedTotal.formatted())
        if (summary.unassigned.isPositive) {
            SummaryRow(
                stringResource(R.string.bill_unassigned_label),
                summary.unassigned.formatted(),
                valueColor = FoodBillTheme.colors.price,
            )
        }
    }
}

@Composable
private fun ParticipantReport(
    participant: ParticipantBill,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = FoodBillTheme.colors
    val dishes = participant.dishes.map { it.describe() }.joinToString(", ")
    val details = buildList {
        if (dishes.isNotEmpty()) add(dishes)
        if (participant.sharedShare.isPositive) {
            add(stringResource(R.string.bill_report_shared_short, participant.sharedShare.toDecimalString()))
        }
    }.joinToString(" · ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(RowShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(dotColor, CircleShape),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = participant.person.name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (details.isNotEmpty()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AnimatedMoneyText(
            money = participant.total,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onHero,
            withCurrency = false,
        )
    }
}
