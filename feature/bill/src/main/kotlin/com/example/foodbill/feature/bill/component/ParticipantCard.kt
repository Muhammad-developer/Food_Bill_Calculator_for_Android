package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.Avatar
import com.example.foodbill.core.designsystem.component.BouncyOutlinedButton
import com.example.foodbill.core.designsystem.component.DecimalTextField
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.format.describe
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.R

@Composable
internal fun ParticipantCard(
    person: Person,
    bill: Bill,
    summary: BillSummary,
    onAction: (BillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val participantBill = summary.participant(person.id)
    val assignedCount = participantBill?.dishes?.size ?: 0
    var expanded by rememberSaveable(person.id) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ParticipantHeader(
                person = person,
                assignedCount = assignedCount,
                total = participantBill?.total ?: Money.Zero,
                expanded = expanded,
                onToggleExpanded = { expanded = !expanded },
                onRemove = { onAction(BillAction.RemoveParticipant(person.id)) },
            )
            if (!expanded && participantBill != null && participantBill.dishes.isNotEmpty()) {
                Text(
                    text = participantBill.dishes
                        .map { "${it.describe()} — ${it.total.toDecimalString()}" }
                        .joinToString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = FoodBillTheme.colors.muted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AnimatedVisibility(visible = expanded) {
                AssignmentEditor(
                    person = person,
                    bill = bill,
                    summary = summary,
                    assignedCount = assignedCount,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun ParticipantHeader(
    person: Person,
    assignedCount: Int,
    total: Money,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = FoodBillTheme.colors
    val iconColors = IconButtonDefaults.iconButtonColors(contentColor = colors.onHero)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Avatar(person.name)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.bill_participant_summary, total.formatted(), assignedCount),
                style = MaterialTheme.typography.bodySmall,
                color = colors.price,
            )
        }
        IconButton(onClick = onToggleExpanded, colors = iconColors) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) R.string.bill_participant_collapse else R.string.bill_participant_expand,
                ),
            )
        }
        IconButton(onClick = onRemove, colors = IconButtonDefaults.iconButtonColors(contentColor = colors.muted)) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.bill_participant_remove))
        }
    }
}

@Composable
private fun AssignmentEditor(
    person: Person,
    bill: Bill,
    summary: BillSummary,
    assignedCount: Int,
    onAction: (BillAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BouncyOutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { onAction(BillAction.AssignAllDishes(person.id)) },
            ) {
                Text(stringResource(R.string.bill_participant_all_dishes))
            }
            BouncyOutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { onAction(BillAction.ClearDishes(person.id)) },
                enabled = assignedCount > 0,
            ) {
                Text(stringResource(R.string.bill_participant_reset))
            }
        }
        bill.dishes.forEach { dish ->
            key(dish.id) {
                val split = summary.split(dish.id)
                DishAssignmentRow(
                    dish = dish,
                    portion = bill.portionOf(person.id, dish.id),
                    share = split?.shares?.get(person.id),
                    canIncrease = !dish.isCountable || (split?.remainingPortions ?: 0.0) > 0.0,
                    onToggle = { onAction(BillAction.ToggleDish(person.id, dish.id)) },
                    onDecrease = { onAction(BillAction.DecreasePortion(person.id, dish.id)) },
                    onIncrease = { onAction(BillAction.IncreasePortion(person.id, dish.id)) },
                    onPortionChange = { onAction(BillAction.ChangePortion(person.id, dish.id, it)) },
                )
            }
        }
    }
}

@Composable
private fun DishAssignmentRow(
    dish: Dish,
    portion: Portion?,
    share: Money?,
    canIncrease: Boolean,
    onToggle: () -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onPortionChange: (String) -> Unit,
) {
    val colors = FoodBillTheme.colors
    val selected = portion != null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentColor = colors.onHero,
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(uncheckedColor = colors.muted),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dish.displayName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) colors.accent else colors.onHero,
                    )
                    Text(
                        text = if (share != null) {
                            stringResource(
                                R.string.bill_participant_share,
                                share.formatted(),
                                dish.price.toDecimalString(),
                            )
                        } else {
                            dish.price.formatted()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.price,
                    )
                }
            }
            if (portion != null) {
                PortionStepper(
                    caption = if (dish.isCountable) {
                        stringResource(R.string.bill_portion_caption_count, dish.quantity)
                    } else {
                        stringResource(R.string.bill_portion_caption_share)
                    },
                    portion = portion,
                    canIncrease = canIncrease,
                    onDecrease = onDecrease,
                    onIncrease = onIncrease,
                    onPortionChange = onPortionChange,
                )
            }
        }
    }
}

@Composable
private fun PortionStepper(
    caption: String,
    portion: Portion,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onPortionChange: (String) -> Unit,
) {
    val colors = FoodBillTheme.colors
    val iconColors = IconButtonDefaults.iconButtonColors(
        contentColor = colors.accent,
        disabledContentColor = colors.muted.copy(alpha = 0.4f),
    )
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = caption,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
        )
        IconButton(onClick = onDecrease, enabled = portion.canDecrease, colors = iconColors) {
            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.bill_portion_decrease))
        }
        DecimalTextField(
            value = portion.formatted(),
            onValueChange = onPortionChange,
            modifier = Modifier.width(72.dp),
        )
        IconButton(onClick = onIncrease, enabled = canIncrease, colors = iconColors) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.bill_portion_increase))
        }
    }
}
