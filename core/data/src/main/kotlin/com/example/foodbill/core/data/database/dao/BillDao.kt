package com.example.foodbill.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.foodbill.core.data.database.entity.AssignmentEntity
import com.example.foodbill.core.data.database.entity.DishEntity
import com.example.foodbill.core.data.database.entity.ParticipantEntity
import com.example.foodbill.core.data.database.entity.PersonRow
import com.example.foodbill.core.data.database.entity.SharedCostEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class BillDao {

    @Query(
        """
        SELECT people.id, people.name FROM participants
        INNER JOIN people ON people.id = participants.person_id
        ORDER BY participants.position
        """,
    )
    abstract fun observeParticipants(): Flow<List<PersonRow>>

    @Query("SELECT * FROM dishes ORDER BY id")
    abstract fun observeDishes(): Flow<List<DishEntity>>

    @Query("SELECT * FROM assignments")
    abstract fun observeAssignments(): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM shared_costs")
    abstract fun observeSharedCosts(): Flow<List<SharedCostEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM participants WHERE person_id = :personId)")
    abstract suspend fun isParticipant(personId: Long): Boolean

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM participants")
    abstract suspend fun nextParticipantPosition(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertParticipants(participants: List<ParticipantEntity>)

    @Query("DELETE FROM participants WHERE person_id = :personId")
    abstract suspend fun deleteParticipant(personId: Long)

    @Query("DELETE FROM participants")
    abstract suspend fun deleteParticipants()

    @Transaction
    open suspend fun addParticipant(personId: Long) {
        if (!isParticipant(personId)) {
            insertParticipants(listOf(ParticipantEntity(personId, nextParticipantPosition())))
        }
    }

    @Transaction
    open suspend fun toggleParticipant(personId: Long) {
        if (isParticipant(personId)) deleteParticipant(personId) else addParticipant(personId)
    }

    @Transaction
    open suspend fun replaceParticipants(personIds: List<Long>) {
        deleteParticipants()
        insertParticipants(personIds.mapIndexed { position, id -> ParticipantEntity(id, position) })
    }

    @Query("SELECT * FROM dishes")
    abstract suspend fun getDishes(): List<DishEntity>

    @Insert
    abstract suspend fun insertDish(dish: DishEntity): Long

    @Query("UPDATE dishes SET name = :name, price_minor = :priceMinor, quantity = :quantity WHERE id = :id")
    abstract suspend fun updateDish(id: Long, name: String, priceMinor: Long, quantity: Int)

    @Query("DELETE FROM dishes WHERE id = :id")
    abstract suspend fun deleteDish(id: Long)

    @Query("DELETE FROM dishes")
    abstract suspend fun deleteDishes()

    @Transaction
    open suspend fun saveDishes(dishes: List<DishEntity>) {
        val existing = getDishes().toMutableList()
        dishes.forEach { dish ->
            val match = existing.firstOrNull { it.name.equals(dish.name, ignoreCase = true) }
            if (match == null) {
                existing += dish.copy(id = insertDish(dish))
            } else {
                updateDish(match.id, dish.name, dish.priceMinor, dish.quantity)
            }
        }
    }

    @Transaction
    open suspend fun editDish(dish: DishEntity): Boolean {
        val conflict = getDishes().any { it.id != dish.id && it.name.equals(dish.name, ignoreCase = true) }
        if (conflict) return false
        updateDish(dish.id, dish.name, dish.priceMinor, dish.quantity)
        return true
    }

    @Upsert
    abstract suspend fun upsertSharedCost(cost: SharedCostEntity)

    @Query("DELETE FROM shared_costs")
    abstract suspend fun deleteSharedCosts()

    @Transaction
    open suspend fun importReceipt(dishes: List<DishEntity>, serviceCharge: SharedCostEntity?) {
        saveDishes(dishes)
        serviceCharge?.let { upsertSharedCost(it) }
    }

    @Query("SELECT portion FROM assignments WHERE person_id = :personId AND dish_id = :dishId")
    abstract suspend fun getPortion(personId: Long, dishId: Long): Double?

    @Upsert
    abstract suspend fun upsertAssignment(assignment: AssignmentEntity)

    @Upsert
    abstract suspend fun upsertAssignments(assignments: List<AssignmentEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertAssignmentsIfAbsent(assignments: List<AssignmentEntity>)

    @Query("DELETE FROM assignments WHERE person_id = :personId AND dish_id = :dishId")
    abstract suspend fun deleteAssignment(personId: Long, dishId: Long)

    @Query("DELETE FROM assignments WHERE person_id = :personId")
    abstract suspend fun deleteAssignments(personId: Long)

    @Query("DELETE FROM assignments")
    abstract suspend fun deleteAllAssignments()

    @Transaction
    open suspend fun toggleAssignment(personId: Long, dishId: Long, defaultPortion: Double) {
        if (getPortion(personId, dishId) == null) {
            upsertAssignment(AssignmentEntity(personId, dishId, defaultPortion))
        } else {
            deleteAssignment(personId, dishId)
        }
    }

    @Transaction
    open suspend fun assignAllDishes(personId: Long, defaultPortion: Double) {
        insertAssignmentsIfAbsent(getDishes().map { AssignmentEntity(personId, it.id, defaultPortion) })
    }

    @Transaction
    open suspend fun reset() {
        deleteAllAssignments()
        deleteParticipants()
        deleteDishes()
        deleteSharedCosts()
    }
}
