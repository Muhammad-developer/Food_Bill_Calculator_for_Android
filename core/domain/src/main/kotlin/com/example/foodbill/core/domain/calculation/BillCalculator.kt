package com.example.foodbill.core.domain.calculation

import com.example.foodbill.core.domain.model.AssignedDish
import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.ParticipantBill
import com.example.foodbill.core.domain.model.sum
import javax.inject.Inject

class BillCalculator @Inject constructor() {

    fun calculate(bill: Bill): BillSummary {
        val sharedTotal = bill.sharedCosts.total
        val sharedShares = sharedTotal.splitEvenly(bill.participants.size)
        val dishesById = bill.dishes.associateBy { it.id }

        val participants = bill.participants.mapIndexed { index, person ->
            val dishes = bill.assignments[person.id].orEmpty()
                .mapNotNull { (dishId, portion) -> dishesById[dishId]?.let { AssignedDish(it, portion) } }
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
            dishCount = bill.dishes.size,
            dishesTotal = participants.map(ParticipantBill::dishesTotal).sum(),
            sharedTotal = sharedTotal,
        )
    }
}
