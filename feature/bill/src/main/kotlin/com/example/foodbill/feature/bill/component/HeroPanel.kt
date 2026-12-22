package com.example.foodbill.feature.bill.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.AnimatedMoneyText
import com.example.foodbill.core.designsystem.component.GlassChip
import com.example.foodbill.core.designsystem.component.SectionLabel
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.glow
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.motion.bumpOn
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.feature.bill.BillUiState
import com.example.foodbill.feature.bill.R
import com.example.foodbill.feature.bill.StorageStatus
import com.example.foodbill.core.designsystem.R as DesignR

private const val HERO_TINT_ALPHA = 0.28f

@Composable
internal fun HeroPanel(state: BillUiState, modifier: Modifier = Modifier, showSplitBar: Boolean = false) {
    val colors = FoodBillTheme.colors
    val shape = MaterialTheme.shapes.medium
    val summary = state.summary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glow(colors.accentAlt, shape, 32.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
            .background(
                Brush.verticalGradient(listOf(colors.accentAlt.copy(alpha = HERO_TINT_ALPHA), Color.Transparent)),
                shape,
            )
            .glass(shape, borderColor = colors.glassStrong)
            .padding(20.dp)
            .animateContentSize(Motion.expand),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionLabel(stringResource(R.string.bill_hero_overline))
        HeroTotal(summary.total)
        if (showSplitBar) {
            SplitBar(summary)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip(pluralStringResource(R.plurals.bill_metric_dishes, summary.dishCount, summary.dishCount))
                GlassChip(
                    pluralStringResource(
                        R.plurals.bill_metric_participants,
                        summary.participantCount,
                        summary.participantCount,
                    ),
                )
                if (summary.participantCount > 0) {
                    val average = summary.averagePerParticipant.toDecimalString()
                    GlassChip(stringResource(R.string.bill_metric_average, average))
                }
            }
        }
        if (summary.unassigned.isPositive && summary.participantCount > 0) {
            Text(
                text = stringResource(R.string.bill_split_status_left, summary.unassigned.formatted()),
                style = MaterialTheme.typography.labelMedium,
                color = colors.price,
            )
        }
        if (state.storage == StorageStatus.Unavailable) {
            Text(
                text = stringResource(R.string.bill_status_unavailable),
                style = MaterialTheme.typography.labelMedium,
                color = colors.danger,
            )
        }
    }
}

@Composable
private fun HeroTotal(total: Money) {
    val haptics = LocalHapticFeedback.current
    val previous = remember { TotalHolder(total) }
    LaunchedEffect(total) {
        if (total > previous.value) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        previous.value = total
    }
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AnimatedMoneyText(
            money = total,
            modifier = Modifier.bumpOn(total),
            style = MaterialTheme.typography.displayLarge,
            brush = FoodBillTheme.brushes.gold,
            withCurrency = false,
        )
        Text(
            text = stringResource(DesignR.string.designsystem_currency),
            modifier = Modifier.padding(bottom = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            color = FoodBillTheme.colors.muted,
        )
    }
}

@Composable
private fun SplitBar(summary: BillSummary) {
    val colors = FoodBillTheme.colors
    val parts = summary.participants.filter { it.total.isPositive }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (parts.isEmpty()) {
            Box(Modifier.weight(1f).height(8.dp).background(colors.glassStrong, CircleShape))
        }
        summary.participants.forEachIndexed { index, participant ->
            if (participant.total.isPositive) {
                Box(
                    Modifier
                        .weight(participant.total.minorUnits.toFloat())
                        .height(8.dp)
                        .background(colors.participant(index), CircleShape),
                )
            }
        }
    }
}

private class TotalHolder(var value: Money)
