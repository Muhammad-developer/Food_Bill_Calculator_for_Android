package com.example.foodbill.core.domain.model

data class Dish(
    val id: Long,
    val name: String,
    val price: Money,
    val quantity: Int = 1,
) {
    val isCountable: Boolean get() = quantity > 1

    val displayName: String get() = DishName.compose(name, quantity)

    val unitPrice: Money get() = price.dividedBy(quantity)
}

data class DishDraft(
    val name: String,
    val price: Money,
    val quantity: Int = 1,
) {
    val isValid: Boolean get() = name.isNotBlank() && price.isPositive && quantity in 1..DishName.MAX_QUANTITY

    companion object {
        fun fromInput(rawName: String, price: Money): DishDraft {
            val (name, quantity) = DishName.split(rawName)
            return DishDraft(name, price, quantity)
        }
    }
}

object DishName {
    const val MAX_QUANTITY = 99

    private val countSuffix = Regex("""^(.*\S)\s*[×xхXХ*]\s*(\d{1,2})$""")

    fun compose(name: String, quantity: Int): String = if (quantity > 1) "$name ×$quantity" else name

    fun split(raw: String): Pair<String, Int> {
        val trimmed = raw.trim()
        val match = countSuffix.matchEntire(trimmed) ?: return trimmed to 1
        val quantity = match.groupValues[2].toInt()
        if (quantity !in 1..MAX_QUANTITY) return trimmed to 1
        return match.groupValues[1].trim() to quantity
    }
}
