package com.example.foodbill.core.domain.calculation

import com.example.foodbill.core.domain.model.AssignedDish
import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.DishSplit
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.ParticipantBill
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.core.domain.model.sum
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToLong

class BillCalculator @Inject constructor() {

    fun calculate(bill: Bill): BillSummary {
        val splits = bill.dishes.map { dish -> split(bill, dish) }
        val sharedShares = bill.sharedCosts.total.splitEvenly(bill.participants.size)

        val participants = bill.participants.mapIndexed { index, person ->
            val dishes = splits
                .mapNotNull { split ->
                    val share = split.shares[person.id] ?: return@mapNotNull null
                    val portion = bill.portionOf(person.id, split.dish.id) ?: return@mapNotNull null
                    AssignedDish(split.dish, portion, share, split.shares.size)
                }
                .sortedBy { it.dish.name.lowercase() }

            ParticipantBill(
                person = person,
                dishes = dishes,
                dishesTotal = dishes.map(AssignedDish::total).sum(),
                sharedShare = sharedShares[index],
            )
        }

        return BillSummary(
            participants = participants,
            dishes = splits,
            sharedTotal = bill.sharedCosts.total,
        )
    }

    private fun split(bill: Bill, dish: Dish): DishSplit {
        val eaters = bill.participants.mapNotNull { person ->
            bill.portionOf(person.id, dish.id)?.let { person.id to it }
        }
        val weight = eaters.sumOf { it.second.value }
        if (eaters.isEmpty() || weight <= 0.0) {
            return DishSplit(dish, emptyMap(), dish.price, 0.0)
        }
        val assigned = if (dish.isCountable) {
            Money((dish.price.minorUnits * min(weight, dish.quantity.toDouble()) / dish.quantity).roundToLong())
        } else {
            dish.price
        }
        return DishSplit(
            dish = dish,
            shares = distribute(assigned, eaters),
            unassigned = dish.price - assigned,
            assignedPortions = weight,
        )
    }

    private fun distribute(amount: Money, eaters: List<Pair<Long, Portion>>): Map<Long, Money> {
        val weight = eaters.sumOf { it.second.value }
        val exact = eaters.map { (_, portion) -> amount.minorUnits * portion.value / weight }
        val floors = exact.map { floor(it).toLong() }
        val remainder = amount.minorUnits - floors.sum()
        val bonus = exact.indices
            .sortedByDescending { exact[it] - floors[it] }
            .take(remainder.toInt().coerceAtLeast(0))
            .toSet()
        return eaters.mapIndexed { index, (personId, _) ->
            personId to Money(floors[index] + if (index in bonus) 1 else 0)
        }.toMap()
    }
}
