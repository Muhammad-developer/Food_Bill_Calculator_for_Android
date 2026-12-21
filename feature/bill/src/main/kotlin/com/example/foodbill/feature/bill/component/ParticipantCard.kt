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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.foodbill.core.designsystem.component.DecimalTextField
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.ParticipantBill
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.R

@Composable
internal fun ParticipantCard(
    person: Person,
    bill: Bill,
    participantBill: ParticipantBill?,
    onAction: (BillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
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
                    text = participantBill.dishes.joinToString { "${it.dish.name} × ${it.portion.formatted()}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AnimatedVisibility(visible = expanded) {
                AssignmentEditor(person = person, bill = bill, assignedCount = assignedCount, onAction = onAction)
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Avatar(person.name)
        Column(modifier = Modifier.weight(1f)) {
            Text(person.name, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = stringResource(R.string.bill_participant_summary, assignedCount, total.formatted()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onToggleExpanded) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) R.string.bill_participant_collapse else R.string.bill_participant_expand,
                ),
            )
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.bill_participant_remove))
        }
    }
}

@Composable
private fun AssignmentEditor(person: Person, bill: Bill, assignedCount: Int, onAction: (BillAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { onAction(BillAction.AssignAllDishes(person.id)) },
            ) {
                Text(stringResource(R.string.bill_participant_all_dishes))
            }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { onAction(BillAction.ClearDishes(person.id)) },
                enabled = assignedCount > 0,
            ) {
                Text(stringResource(R.string.bill_participant_reset))
            }
        }
        bill.dishes.forEach { dish ->
            key(dish.id) {
                DishAssignmentRow(
                    dish = dish,
                    portion = bill.portionOf(person.id, dish.id),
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
    onToggle: () -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onPortionChange: (String) -> Unit,
) {
    val selected = portion != null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = selected, onCheckedChange = { onToggle() })
                Column(modifier = Modifier.weight(1f)) {
                    Text(dish.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    Text(
                        text = dish.price.formatted(),
                        style = MaterialTheme.typography.bodySmall,
                        color = FoodBillTheme.colors.price,
                    )
                }
            }
            if (portion != null) {
                PortionStepper(
                    portion = portion,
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
    portion: Portion,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onPortionChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onDecrease, enabled = portion.canDecrease) {
            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.bill_portion_decrease))
        }
        DecimalTextField(
            value = portion.formatted(),
            onValueChange = onPortionChange,
            modifier = Modifier.width(96.dp),
        )
        IconButton(onClick = onIncrease) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.bill_portion_increase))
        }
    }
}
