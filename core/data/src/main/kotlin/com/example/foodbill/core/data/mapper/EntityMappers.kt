package com.example.foodbill.core.data.mapper

import com.example.foodbill.core.data.database.entity.DishEntity
import com.example.foodbill.core.data.database.entity.PersonRow
import com.example.foodbill.core.data.database.entity.SharedCostEntity
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.SharedCostType

internal fun PersonRow.toDomain(): Person = Person(id = id, name = name)

internal fun DishEntity.toDomain(): Dish = Dish(id = id, name = name, price = Money(priceMinor), quantity = quantity)

internal fun DishDraft.toEntity(): DishEntity =
    DishEntity(name = name.trim(), priceMinor = price.minorUnits, quantity = quantity)

internal val SharedCostType.storageKey: String
    get() = when (this) {
        SharedCostType.Bread -> "bread"
        SharedCostType.Tea -> "tea"
        SharedCostType.Cola -> "cola"
        SharedCostType.Service -> "service"
    }

internal fun SharedCostEntity.typeOrNull(): SharedCostType? =
    SharedCostType.entries.firstOrNull { it.storageKey == type }

internal fun sharedCostEntity(type: SharedCostType, amount: Money): SharedCostEntity =
    SharedCostEntity(type = type.storageKey, amountMinor = amount.coerceAtLeastZero().minorUnits)
