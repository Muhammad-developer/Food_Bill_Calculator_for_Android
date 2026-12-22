package com.example.foodbill.core.domain.fake

import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.core.domain.model.SharedCostType
import com.example.foodbill.core.domain.model.SharedCosts
import com.example.foodbill.core.domain.repository.BillRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

class FakeBillRepository(private val people: FakePeopleRepository) : BillRepository {

    val participantIds = MutableStateFlow<List<Long>>(emptyList())
    val dishes = MutableStateFlow<List<Dish>>(emptyList())
    val assignments = MutableStateFlow<Map<Long, Map<Long, Portion>>>(emptyMap())
    val sharedCosts = MutableStateFlow<Map<SharedCostType, Money>>(emptyMap())

    override fun observeBill(): Flow<Bill> =
        combine(
            people.observePeople(),
            participantIds,
            dishes,
            assignments,
            sharedCosts,
        ) { all, ids, menu, shares, costs ->
            val byId: Map<Long, Person> = all.associateBy { it.id }
            Bill(
                participants = ids.mapNotNull(byId::get),
                dishes = menu,
                assignments = shares,
                sharedCosts = SharedCosts(costs),
            )
        }

    override suspend fun addParticipant(personId: Long) =
        participantIds.update { if (personId in it) it else it + personId }

    override suspend fun toggleParticipant(personId: Long) =
        participantIds.update { if (personId in it) it - personId else it + personId }

    override suspend fun removeParticipant(personId: Long) = participantIds.update { it - personId }

    override suspend fun replaceParticipants(personIds: List<Long>) {
        participantIds.value = personIds
    }

    override suspend fun clearParticipants() {
        participantIds.value = emptyList()
    }

    override suspend fun saveDishes(drafts: List<DishDraft>) {
        drafts.filter(DishDraft::isValid).forEach { draft ->
            dishes.update { current ->
                val existing = current.firstOrNull { it.name.equals(draft.name, ignoreCase = true) }
                if (existing == null) {
                    current + Dish(current.size + 1L, draft.name, draft.price, draft.quantity)
                } else {
                    current.map {
                        if (it.id == existing.id) it.copy(
                            name = draft.name,
                            price = draft.price,
                            quantity = draft.quantity,
                        ) else it
                    }
                }
            }
        }
    }

    override suspend fun importReceipt(drafts: List<DishDraft>, serviceCharge: Money) {
        saveDishes(drafts)
        if (serviceCharge.isPositive) setSharedCost(SharedCostType.Service, serviceCharge)
    }

    override suspend fun updateDish(dishId: Long, draft: DishDraft): Boolean {
        val current = dishes.value
        val conflict = current.any { it.id != dishId && it.name.equals(draft.name.trim(), ignoreCase = true) }
        if (!draft.isValid || conflict) return false
        dishes.value = current.map { dish ->
            if (dish.id == dishId) {
                dish.copy(name = draft.name.trim(), price = draft.price, quantity = draft.quantity)
            } else {
                dish
            }
        }
        return true
    }

    override suspend fun removeDish(dishId: Long) = dishes.update { list -> list.filterNot { it.id == dishId } }

    override suspend fun setSharedCost(type: SharedCostType, amount: Money) =
        sharedCosts.update { it + (type to amount) }

    override suspend fun toggleAssignment(personId: Long, dishId: Long) = updateAssignments(personId) { current ->
        if (dishId in current) current - dishId else current + (dishId to Portion.Default)
    }

    override suspend fun assignAllDishes(personId: Long) = updateAssignments(personId) { current ->
        dishes.value.associate { it.id to (current[it.id] ?: Portion.Default) }
    }

    override suspend fun assignDish(dishId: Long, portions: Map<Long, Portion>) =
        portions.forEach { (personId, portion) -> updateAssignments(personId) { it + (dishId to portion) } }

    override suspend fun clearAssignments(personId: Long) = updateAssignments(personId) { emptyMap() }

    override suspend fun updatePortion(personId: Long, dishId: Long, transform: (Portion?) -> Portion) =
        updateAssignments(personId) { current -> current + (dishId to transform(current[dishId])) }

    override suspend fun reset() {
        participantIds.value = emptyList()
        dishes.value = emptyList()
        assignments.value = emptyMap()
        sharedCosts.value = emptyMap()
    }

    private fun updateAssignments(personId: Long, transform: (Map<Long, Portion>) -> Map<Long, Portion>) =
        assignments.update { all -> all + (personId to transform(all[personId].orEmpty())) }
}
