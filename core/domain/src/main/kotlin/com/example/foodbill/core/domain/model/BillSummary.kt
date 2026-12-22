package com.example.foodbill.core.domain.model

data class AssignedDish(
    val dish: Dish,
    val portion: Portion,
    val total: Money,
    val eaterCount: Int,
)

data class ParticipantBill(
    val person: Person,
    val dishes: List<AssignedDish>,
    val dishesTotal: Money,
    val sharedShare: Money,
) {
    val total: Money get() = dishesTotal + sharedShare
}

data class DishSplit(
    val dish: Dish,
    val shares: Map<Long, Money>,
    val unassigned: Money,
    val assignedPortions: Double,
) {
    val isAssigned: Boolean get() = shares.isNotEmpty()

    val remainingPortions: Double
        get() = if (dish.isCountable) (dish.quantity - assignedPortions).coerceAtLeast(0.0) else 0.0
}

data class BillSummary(
    val participants: List<ParticipantBill> = emptyList(),
    val dishes: List<DishSplit> = emptyList(),
    val sharedTotal: Money = Money.Zero,
) {
    val participantCount: Int get() = participants.size

    val dishCount: Int get() = dishes.size

    val dishesTotal: Money get() = dishes.map { it.dish.price }.sum()

    val total: Money get() = dishesTotal + sharedTotal

    val assignedTotal: Money get() = participants.map(ParticipantBill::total).sum()

    val unassigned: Money get() = total - assignedTotal

    val unassignedDishes: List<DishSplit> get() = dishes.filter { it.unassigned.isPositive }

    val sharedPerParticipant: Money get() = sharedTotal.dividedBy(participantCount)

    val averagePerParticipant: Money get() = total.dividedBy(participantCount)

    fun participant(personId: Long): ParticipantBill? = participants.firstOrNull { it.person.id == personId }

    fun split(dishId: Long): DishSplit? = dishes.firstOrNull { it.dish.id == dishId }
}
