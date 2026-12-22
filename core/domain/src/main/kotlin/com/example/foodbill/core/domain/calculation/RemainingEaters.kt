package com.example.foodbill.core.domain.calculation

import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.Portion

object RemainingEaters {

    fun candidates(bill: Bill, dishId: Long): List<Long> =
        bill.participants
            .map { it.id }
            .filter { personId -> bill.assignments[personId].isNullOrEmpty() }
            .filter { personId -> bill.portionOf(personId, dishId) == null }

    fun portions(bill: Bill, dishId: Long): Map<Long, Portion> {
        val dish = bill.dishes.firstOrNull { it.id == dishId } ?: return emptyMap()
        val people = candidates(bill, dishId)
        if (people.isEmpty()) return emptyMap()
        val portion = if (dish.isCountable) {
            val taken = bill.participants.sumOf { bill.portionOf(it.id, dishId)?.value ?: 0.0 }
            val left = dish.quantity - taken
            if (left > 0.0) Portion.of(left / people.size) else Portion.Default
        } else {
            Portion.Default
        }
        return people.associateWith { portion }
    }
}
