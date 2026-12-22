package com.example.foodbill.core.data.repository

import androidx.room.withTransaction
import com.example.foodbill.core.data.database.FoodBillDatabase
import com.example.foodbill.core.data.database.dao.BillDao
import com.example.foodbill.core.data.database.entity.AssignmentEntity
import com.example.foodbill.core.data.mapper.sharedCostEntity
import com.example.foodbill.core.data.mapper.toDomain
import com.example.foodbill.core.data.mapper.toEntity
import com.example.foodbill.core.data.mapper.typeOrNull
import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.core.domain.model.SharedCostType
import com.example.foodbill.core.domain.model.SharedCosts
import com.example.foodbill.core.domain.repository.BillRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

internal class RoomBillRepository @Inject constructor(
    private val database: FoodBillDatabase,
    private val billDao: BillDao,
) : BillRepository {

    override fun observeBill(): Flow<Bill> = combine(
        billDao.observeParticipants(),
        billDao.observeDishes(),
        billDao.observeAssignments(),
        billDao.observeSharedCosts(),
    ) { participants, dishes, assignments, costs ->
        Bill(
            participants = participants.map { it.toDomain() },
            dishes = dishes.map { it.toDomain() },
            assignments = assignments
                .groupBy({ it.personId }, { it.dishId to Portion.of(it.portion) })
                .mapValues { (_, portions) -> portions.toMap() },
            sharedCosts = SharedCosts(
                costs.mapNotNull { cost -> cost.typeOrNull()?.let { it to Money(cost.amountMinor) } }.toMap(),
            ),
        )
    }

    override suspend fun addParticipant(personId: Long) = billDao.addParticipant(personId)

    override suspend fun toggleParticipant(personId: Long) = billDao.toggleParticipant(personId)

    override suspend fun removeParticipant(personId: Long) = billDao.deleteParticipant(personId)

    override suspend fun replaceParticipants(personIds: List<Long>) = billDao.replaceParticipants(personIds)

    override suspend fun clearParticipants() = billDao.deleteParticipants()

    override suspend fun saveDishes(drafts: List<DishDraft>) =
        billDao.saveDishes(drafts.filter(DishDraft::isValid).map { it.toEntity() })

    override suspend fun importReceipt(drafts: List<DishDraft>, serviceCharge: Money) =
        billDao.importReceipt(
            dishes = drafts.filter(DishDraft::isValid).map { it.toEntity() },
            serviceCharge = serviceCharge
                .takeIf { it.isPositive }
                ?.let { sharedCostEntity(SharedCostType.Service, it) },
        )

    override suspend fun updateDish(dishId: Long, draft: DishDraft): Boolean =
        draft.isValid && billDao.editDish(draft.toEntity().copy(id = dishId))

    override suspend fun removeDish(dishId: Long) = billDao.deleteDish(dishId)

    override suspend fun setSharedCost(type: SharedCostType, amount: Money) =
        billDao.upsertSharedCost(sharedCostEntity(type, amount))

    override suspend fun toggleAssignment(personId: Long, dishId: Long) =
        billDao.toggleAssignment(personId, dishId, Portion.Default.value)

    override suspend fun assignAllDishes(personId: Long) =
        billDao.assignAllDishes(personId, Portion.Default.value)

    override suspend fun assignDish(dishId: Long, portions: Map<Long, Portion>) =
        billDao.upsertAssignments(
            portions.map { (personId, portion) -> AssignmentEntity(personId, dishId, portion.value) },
        )

    override suspend fun clearAssignments(personId: Long) = billDao.deleteAssignments(personId)

    override suspend fun updatePortion(personId: Long, dishId: Long, transform: (Portion?) -> Portion) =
        database.withTransaction {
            val current = billDao.getPortion(personId, dishId)?.let(Portion::of)
            billDao.upsertAssignment(AssignmentEntity(personId, dishId, transform(current).value))
        }

    override suspend fun reset() = billDao.reset()
}
