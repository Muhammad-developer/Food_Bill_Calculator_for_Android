package com.example.foobillcalculator.model

data class Dish(
    val id: Long,
    val name: String,
    val price: Double,
)

data class SharedCosts(
    val bread: Double = 0.0,
    val tea: Double = 0.0,
    val cola: Double = 0.0,
    val service: Double = 0.0,
) {
    val total: Double
        get() = bread.safeMoney() + tea.safeMoney() + cola.safeMoney() + service.safeMoney()
}

data class BillSnapshot(
    val people: List<String> = emptyList(),
    val selectedPeople: List<String> = emptyList(),
    val dishes: List<Dish> = emptyList(),
    val portions: Map<String, Map<Long, Double>> = emptyMap(),
    val costs: SharedCosts = SharedCosts(),
)

data class DishPortion(
    val dish: Dish,
    val portion: Double,
) {
    val total: Double
        get() = dish.price.safeMoney() * portion.safeMoney()
}

data class ParticipantTotal(
    val name: String,
    val dishes: List<DishPortion>,
    val dishesTotal: Double,
    val sharedShare: Double,
    val total: Double,
)

data class BillSummary(
    val participantCount: Int,
    val dishCount: Int,
    val sharedTotal: Double,
    val perPersonShare: Double,
    val dishesTotal: Double,
    val overallTotal: Double,
    val averageTotal: Double,
    val participants: List<ParticipantTotal>,
    val topTotals: List<ParticipantTotal>,
)

data class ReceiptCandidate(
    val name: String,
    val quantity: Double,
    val price: Double,
    val total: Double,
)

data class ReceiptScanState(
    val isScanning: Boolean = false,
    val status: String = "",
    val error: String = "",
    val fileName: String = "",
    val rawText: String = "",
    val candidates: List<ReceiptCandidate> = emptyList(),
)

data class BillUiState(
    val snapshot: BillSnapshot = BillSnapshot(),
    val summary: BillSummary = BillSnapshot().toSummary(),
    val databaseReady: Boolean = false,
    val databaseMessage: String = "Локальная база готовится",
    val receiptScan: ReceiptScanState = ReceiptScanState(),
    val isExporting: Boolean = false,
)

fun Double.safeMoney(): Double = if (isFinite()) this else 0.0

fun BillSnapshot.toSummary(): BillSummary {
    val selectedSet = selectedPeople.toSet()
    val dishById = dishes.associateBy { it.id }
    val sharedTotal = costs.total
    val perPersonShare = if (selectedPeople.isNotEmpty()) sharedTotal / selectedPeople.size else 0.0

    val participants = selectedPeople.map { person ->
        val personDishes = portions[person].orEmpty()
            .mapNotNull { (dishId, portion) ->
                val dish = dishById[dishId] ?: return@mapNotNull null
                DishPortion(dish = dish, portion = portion.safeMoney().coerceAtLeast(0.25))
            }
            .sortedBy { it.dish.name.lowercase() }
        val dishesTotal = participantsDishesTotal(personDishes)

        ParticipantTotal(
            name = person,
            dishes = personDishes,
            dishesTotal = dishesTotal,
            sharedShare = perPersonShare,
            total = dishesTotal + perPersonShare,
        )
    }

    val dishesTotal = participants.sumOf { it.dishesTotal }
    val overallTotal = dishesTotal + sharedTotal

    return BillSummary(
        participantCount = selectedSet.size,
        dishCount = dishes.size,
        sharedTotal = sharedTotal,
        perPersonShare = perPersonShare,
        dishesTotal = dishesTotal,
        overallTotal = overallTotal,
        averageTotal = if (selectedPeople.isNotEmpty()) overallTotal / selectedPeople.size else 0.0,
        participants = participants,
        topTotals = participants.sortedByDescending { it.total }.take(3),
    )
}

private fun participantsDishesTotal(dishes: List<DishPortion>): Double {
    return dishes.sumOf { it.total }
}
