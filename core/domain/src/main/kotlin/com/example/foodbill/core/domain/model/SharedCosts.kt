package com.example.foodbill.core.domain.model

enum class SharedCostType {
    Bread,
    Tea,
    Cola,
    Service,
}

data class SharedCosts(
    private val amounts: Map<SharedCostType, Money> = emptyMap(),
) {
    val total: Money get() = amounts.values.sum()

    operator fun get(type: SharedCostType): Money = amounts[type] ?: Money.Zero
}
