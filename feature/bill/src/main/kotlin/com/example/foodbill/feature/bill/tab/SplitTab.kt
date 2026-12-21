package com.example.foodbill.feature.bill.tab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.Avatar
import com.example.foodbill.core.designsystem.component.AvatarSize
import com.example.foodbill.core.designsystem.component.BouncyButton
import com.example.foodbill.core.designsystem.component.ButtonIconLabel
import com.example.foodbill.core.designsystem.component.EmptyState
import com.example.foodbill.core.designsystem.component.SectionLabel
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.pressable
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.motion.bumpOn
import com.example.foodbill.core.designsystem.motion.staggerIn
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.BillTab
import com.example.foodbill.feature.bill.BillUiState
import com.example.foodbill.feature.bill.R
import com.example.foodbill.feature.bill.component.ParticipantCard

private const val HALF = 0.5
private const val HALF_INPUT = "0.5"

@Composable
internal fun SplitTab(
    state: BillUiState,
    onAction: (BillAction) -> Unit,
    onNavigate: (BillTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bill = state.bill
    TabList(modifier) {
        when {
            bill.participants.isEmpty() -> item(key = "no-people") {
                GuideState(
                    icon = Icons.Default.Group,
                    text = stringResource(R.string.bill_split_no_people),
                    actionLabel = stringResource(R.string.bill_split_choose_people),
                    onAction = { onNavigate(BillTab.People) },
                )
            }
            bill.dishes.isEmpty() -> item(key = "no-dishes") {
                GuideState(
                    icon = Icons.Default.Restaurant,
                    text = stringResource(R.string.bill_split_no_dishes),
                    actionLabel = stringResource(R.string.bill_split_add_dishes),
                    onAction = { onNavigate(BillTab.Dishes) },
                )
            }
            else -> {
                item(key = "hint") { HintBanner() }
                itemsIndexed(bill.dishes, key = { _, dish -> "split-${dish.id}" }) { index, dish ->
                    DishSplitCard(
                        dish = dish,
                        bill = bill,
                        onAction = onAction,
                        modifier = Modifier
                            .animateItem(fadeInSpec = Motion.items, placementSpec = Motion.itemsOffset)
                            .staggerIn(index),
                    )
                }
                item(key = "by-people") {
                    SectionLabel(stringResource(R.string.bill_split_by_people), Modifier.padding(top = 12.dp))
                }
                items(bill.participants, key = { "participant-${it.id}" }) { person ->
                    ParticipantCard(
                        person = person,
                        bill = bill,
                        participantBill = state.summary.participant(person.id),
                        onAction = onAction,
                        modifier = Modifier.animateItem(fadeInSpec = Motion.items, placementSpec = Motion.itemsOffset),
                    )
                }
            }
        }
    }
}

@Composable
private fun HintBanner() {
    val colors = FoodBillTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(16.dp), strong = true)
            .background(FoodBillTheme.brushes.auroraSoft, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.accent)
        Text(
            stringResource(R.string.bill_split_hint),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onHero,
        )
    }
}

@Composable
private fun DishSplitCard(dish: Dish, bill: Bill, onAction: (BillAction) -> Unit, modifier: Modifier = Modifier) {
    val colors = FoodBillTheme.colors
    val haptics = LocalHapticFeedback.current
    val eaters = bill.participants.mapNotNull { person -> bill.portionOf(person.id, dish.id)?.let { person to it } }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = dish.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(dish.price.toDecimalString(), style = MaterialTheme.typography.titleMedium, color = colors.price)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                bill.participants.forEach { person ->
                    val portion = bill.portionOf(person.id, dish.id)
                    EaterAvatar(
                        person = person,
                        portion = portion,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAction(nextAction(person, dish, portion))
                        },
                    )
                }
            }
            Text(
                text = eatersLabel(dish, eaters),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
            )
        }
    }
}

@Composable
private fun EaterAvatar(person: Person, portion: Portion?, onClick: () -> Unit) {
    Box(modifier = Modifier.pressable(onClick).bumpOn(portion?.value)) {
        Avatar(name = person.name, size = AvatarSize.Small, highlighted = portion != null)
        if (portion != null && portion.value < 1.0) {
            Text(
                text = if (portion.value == HALF) stringResource(R.string.bill_portion_half) else portion.formatted(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .background(FoodBillTheme.colors.price, CircleShape)
                    .padding(horizontal = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = FoodBillTheme.colors.onAccent,
            )
        }
    }
}

@Composable
private fun eatersLabel(dish: Dish, eaters: List<Pair<Person, Portion>>): String {
    val portions = eaters.map { it.second.value }
    return when {
        eaters.isEmpty() -> stringResource(R.string.bill_split_nobody)
        eaters.size == 1 -> stringResource(R.string.bill_split_people, 1)
        portions.distinct().size == 1 -> stringResource(
            R.string.bill_split_each,
            dish.price.dividedBy(eaters.size).toDecimalString(),
        )
        else -> stringResource(R.string.bill_split_people, eaters.size)
    }
}

private fun nextAction(person: Person, dish: Dish, portion: Portion?): BillAction = when {
    portion == null -> BillAction.ToggleDish(person.id, dish.id)
    portion.value >= 1.0 -> BillAction.ChangePortion(person.id, dish.id, HALF_INPUT)
    else -> BillAction.ToggleDish(person.id, dish.id)
}

@Composable
private fun GuideState(icon: ImageVector, text: String, actionLabel: String, onAction: () -> Unit) {
    EmptyState(icon = icon, text = text) {
        BouncyButton(onClick = onAction) {
            ButtonIconLabel(icon, actionLabel)
        }
    }
}
