package com.example.foodbill.feature.bill.tab

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.Avatar
import com.example.foodbill.core.designsystem.component.AvatarSize
import com.example.foodbill.core.designsystem.component.BouncyButton
import com.example.foodbill.core.designsystem.component.BouncyOutlinedButton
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
import com.example.foodbill.core.domain.calculation.RemainingEaters
import com.example.foodbill.core.domain.format.DisplayFormat
import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.DishSplit
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.BillTab
import com.example.foodbill.feature.bill.BillUiState
import com.example.foodbill.feature.bill.R
import com.example.foodbill.feature.bill.component.ParticipantCard

private val CardShape = RoundedCornerShape(20.dp)
private val BannerShape = RoundedCornerShape(16.dp)

@Composable
internal fun SplitTab(
    state: BillUiState,
    onAction: (BillAction) -> Unit,
    onNavigate: (BillTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bill = state.bill
    val summary = state.summary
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
                item(key = "hint") { HowItWorks(bill) }
                item(key = "status") { SplitStatus(summary) }
                itemsIndexed(bill.dishes, key = { _, dish -> "split-${dish.id}" }) { index, dish ->
                    DishSplitCard(
                        dish = dish,
                        bill = bill,
                        split = summary.split(dish.id),
                        onAction = onAction,
                        modifier = Modifier
                            .animateItem(fadeInSpec = Motion.items, placementSpec = Motion.itemsOffset)
                            .staggerIn(index),
                    )
                }
                item(key = "by-people") {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SectionLabel(stringResource(R.string.bill_split_by_people))
                        Text(
                            text = stringResource(R.string.bill_split_by_people_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = FoodBillTheme.colors.muted,
                        )
                    }
                }
                items(bill.participants, key = { "participant-${it.id}" }) { person ->
                    ParticipantCard(
                        person = person,
                        bill = bill,
                        summary = summary,
                        onAction = onAction,
                        modifier = Modifier.animateItem(fadeInSpec = Motion.items, placementSpec = Motion.itemsOffset),
                    )
                }
            }
        }
    }
}

@Composable
private fun HowItWorks(bill: Bill) {
    val colors = FoodBillTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(BannerShape, strong = true)
            .background(FoodBillTheme.brushes.auroraSoft, BannerShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.TouchApp, contentDescription = null, tint = colors.accent)
            Text(
                stringResource(R.string.bill_split_hint_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onHero,
            )
        }
        HintLine(stringResource(R.string.bill_split_hint_tap))
        HintLine(stringResource(R.string.bill_split_hint_half))
        if (bill.dishes.any(Dish::isCountable)) HintLine(stringResource(R.string.bill_split_hint_count))
    }
}

@Composable
private fun HintLine(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = FoodBillTheme.colors.onHero)
}

@Composable
private fun SplitStatus(summary: BillSummary) {
    val colors = FoodBillTheme.colors
    val done = !summary.unassigned.isPositive
    val tint by animateColorAsState(if (done) colors.success else colors.price, label = "split-status")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(BannerShape, borderColor = tint.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(if (done) Icons.Default.CheckCircle else Icons.Default.Info, contentDescription = null, tint = tint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (done) {
                    stringResource(R.string.bill_split_status_done)
                } else {
                    stringResource(R.string.bill_split_status_left, summary.unassigned.formatted())
                },
                style = MaterialTheme.typography.titleSmall,
                color = tint,
            )
            Text(
                text = stringResource(
                    R.string.bill_split_status_detail,
                    summary.assignedTotal.formatted(),
                    summary.total.formatted(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
            )
        }
    }
}

@Composable
private fun DishSplitCard(
    dish: Dish,
    bill: Bill,
    split: DishSplit?,
    onAction: (BillAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodBillTheme.colors
    val haptics = LocalHapticFeedback.current
    val remaining = RemainingEaters.candidates(bill, dish.id)
    val unassigned = split?.unassigned ?: dish.price
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glass(CardShape, borderColor = if (unassigned.isPositive) colors.price.copy(alpha = 0.35f) else null)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dish.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onHero,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = dishRule(dish, split),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
            }
            Text(dish.price.toDecimalString(), style = MaterialTheme.typography.titleMedium, color = colors.price)
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            bill.participants.forEach { person ->
                val portion = bill.portionOf(person.id, dish.id)
                EaterChip(
                    person = person,
                    dish = dish,
                    portion = portion,
                    share = split?.shares?.get(person.id),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction(nextAction(person, dish, portion, split))
                    },
                )
            }
        }
        DishFooter(dish = dish, unassigned = unassigned, split = split, remaining = remaining, onAction = onAction)
    }
}

@Composable
private fun DishFooter(
    dish: Dish,
    unassigned: Money,
    split: DishSplit?,
    remaining: List<Long>,
    onAction: (BillAction) -> Unit,
) {
    val colors = FoodBillTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = when {
                !unassigned.isPositive -> stringResource(R.string.bill_split_dish_done)
                split?.isAssigned != true -> stringResource(R.string.bill_split_dish_nobody, unassigned.formatted())
                else -> stringResource(
                    R.string.bill_split_dish_left,
                    DisplayFormat.quantity(split.remainingPortions),
                    unassigned.formatted(),
                )
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = if (unassigned.isPositive) colors.price else colors.success,
        )
        if (remaining.isNotEmpty() && unassigned.isPositive) {
            BouncyOutlinedButton(onClick = { onAction(BillAction.AssignDishToRemaining(dish.id)) }) {
                ButtonIconLabel(Icons.Default.GroupAdd, stringResource(R.string.bill_split_remaining, remaining.size))
            }
        }
    }
}

@Composable
private fun EaterChip(person: Person, dish: Dish, portion: Portion?, share: Money?, onClick: () -> Unit) {
    val colors = FoodBillTheme.colors
    Column(
        modifier = Modifier
            .width(64.dp)
            .pressable(onClick)
            .bumpOn(portion?.value),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box {
            Avatar(name = person.name, size = AvatarSize.Small, highlighted = portion != null)
            portionBadge(dish, portion)?.let { badge ->
                Text(
                    text = badge,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = (-6).dp)
                        .background(colors.price, CircleShape)
                        .padding(horizontal = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onAccent,
                )
            }
        }
        Text(
            text = person.name.substringBefore(' '),
            style = MaterialTheme.typography.labelSmall,
            color = if (portion != null) colors.onHero else colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = share?.toDecimalString() ?: "—",
            style = MaterialTheme.typography.labelSmall,
            color = if (share != null) colors.price else colors.muted,
        )
    }
}

@Composable
private fun portionBadge(dish: Dish, portion: Portion?): String? = when {
    portion == null -> null
    dish.isCountable -> stringResource(R.string.bill_split_badge_count, DisplayFormat.quantity(portion.value))
    portion == Portion.Half -> stringResource(R.string.bill_portion_half)
    portion != Portion.Default -> DisplayFormat.quantity(portion.value)
    else -> null
}

@Composable
private fun dishRule(dish: Dish, split: DishSplit?): String {
    val eaters = split?.shares?.size ?: 0
    return when {
        dish.isCountable -> stringResource(
            R.string.bill_split_rule_count,
            dish.quantity,
            dish.unitPrice.toDecimalString(),
        )
        eaters > 1 -> stringResource(R.string.bill_split_rule_shared, eaters)
        else -> stringResource(R.string.bill_split_rule_single)
    }
}

private fun nextAction(person: Person, dish: Dish, portion: Portion?, split: DishSplit?): BillAction = when {
    portion == null -> BillAction.ToggleDish(person.id, dish.id)
    dish.isCountable && (split?.remainingPortions ?: 0.0) >= 1.0 ->
        BillAction.ChangePortion(person.id, dish.id, (portion.value + 1).toString())
    dish.isCountable -> BillAction.ToggleDish(person.id, dish.id)
    portion.value >= 1.0 -> BillAction.ChangePortion(person.id, dish.id, Portion.Half.value.toString())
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
