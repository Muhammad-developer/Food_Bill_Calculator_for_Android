package com.example.foodbill.core.domain.model

data class Bill(
    val participants: List<Person> = emptyList(),
    val dishes: List<Dish> = emptyList(),
    val assignments: Map<Long, Map<Long, Portion>> = emptyMap(),
    val sharedCosts: SharedCosts = SharedCosts(),
) {
    val isEmpty: Boolean
        get() = participants.isEmpty() && dishes.isEmpty() && !sharedCosts.total.isPositive

    fun portionOf(personId: Long, dishId: Long): Portion? = assignments[personId]?.get(dishId)
}
