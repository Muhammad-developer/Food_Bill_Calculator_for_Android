package com.example.foodbill.core.domain.model

data class AssignedDish(
    val dish: Dish,
    val portion: Portion,
) {
    val total: Money get() = dish.price * portion
}

data class ParticipantBill(
    val person: Person,
    val dishes: List<AssignedDish>,
    val dishesTotal: Money,
    val sharedShare: Money,
) {
    val total: Money get() = dishesTotal + sharedShare
}

data class BillSummary(
    val participants: List<ParticipantBill> = emptyList(),
    val dishCount: Int = 0,
    val dishesTotal: Money = Money.Zero,
    val sharedTotal: Money = Money.Zero,
) {
    val participantCount: Int get() = participants.size

    val total: Money get() = dishesTotal + sharedTotal

    val sharedPerParticipant: Money get() = sharedTotal.dividedBy(participantCount)

    val averagePerParticipant: Money get() = total.dividedBy(participantCount)

    fun participant(personId: Long): ParticipantBill? = participants.firstOrNull { it.person.id == personId }
}
