package com.example.foodbill.feature.bill.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.DecimalTextField
import com.example.foodbill.core.designsystem.component.SectionCard
import com.example.foodbill.core.designsystem.component.SectionTrailingText
import com.example.foodbill.core.designsystem.component.SummaryRow
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.format.toInputText
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.SharedCostType
import com.example.foodbill.core.domain.model.SharedCosts
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.R

private const val FIELDS_PER_ROW = 2

@Composable
internal fun SharedCostsSection(
    costs: SharedCosts,
    perParticipant: Money,
    onAction: (BillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = stringResource(R.string.bill_shared_title),
        icon = Icons.Default.Receipt,
        modifier = modifier,
        trailing = { SectionTrailingText(costs.total.formatted()) },
    ) {
        SharedCostType.entries.chunked(FIELDS_PER_ROW).forEach { types ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                types.forEach { type ->
                    key(type) {
                        DecimalTextField(
                            value = costs[type].toInputText(),
                            onValueChange = { onAction(BillAction.ChangeSharedCost(type, it)) },
                            modifier = Modifier.weight(1f),
                            label = stringResource(type.labelRes),
                            clearable = true,
                        )
                    }
                }
            }
        }
        val colors = FoodBillTheme.colors
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = colors.hero,
            contentColor = colors.onHero,
        ) {
            SummaryRow(
                title = stringResource(R.string.bill_shared_per_person),
                value = perParticipant.formatted(),
                modifier = Modifier.padding(12.dp),
                emphasized = true,
                valueColor = colors.price,
            )
        }
    }
}

@get:StringRes
private val SharedCostType.labelRes: Int
    get() = when (this) {
        SharedCostType.Bread -> R.string.bill_shared_bread
        SharedCostType.Tea -> R.string.bill_shared_tea
        SharedCostType.Cola -> R.string.bill_shared_cola
        SharedCostType.Service -> R.string.bill_shared_service
    }
