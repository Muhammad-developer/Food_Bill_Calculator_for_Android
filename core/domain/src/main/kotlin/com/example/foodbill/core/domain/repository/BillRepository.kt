package com.example.foodbill.core.domain.repository

import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.core.domain.model.SharedCostType
import kotlinx.coroutines.flow.Flow

interface BillRepository {

    fun observeBill(): Flow<Bill>

    suspend fun addParticipant(personId: Long)

    suspend fun toggleParticipant(personId: Long)

    suspend fun removeParticipant(personId: Long)

    suspend fun replaceParticipants(personIds: List<Long>)

    suspend fun clearParticipants()

    suspend fun saveDishes(drafts: List<DishDraft>)

    suspend fun importReceipt(drafts: List<DishDraft>, serviceCharge: Money)

    suspend fun updateDish(dishId: Long, draft: DishDraft): Boolean

    suspend fun removeDish(dishId: Long)

    suspend fun setSharedCost(type: SharedCostType, amount: Money)

    suspend fun toggleAssignment(personId: Long, dishId: Long)

    suspend fun assignAllDishes(personId: Long)

    suspend fun assignDish(dishId: Long, portions: Map<Long, Portion>)

    suspend fun clearAssignments(personId: Long)

    suspend fun updatePortion(personId: Long, dishId: Long, transform: (Portion?) -> Portion)

    suspend fun reset()
}
