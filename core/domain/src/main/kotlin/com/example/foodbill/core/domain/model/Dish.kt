package com.example.foodbill.core.domain.model

data class Dish(
    val id: Long,
    val name: String,
    val price: Money,
)

data class DishDraft(
    val name: String,
    val price: Money,
) {
    val isValid: Boolean get() = name.isNotBlank() && price.isPositive
}
