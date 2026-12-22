package com.example.foodbill.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.foodbill.core.data.database.dao.BillDao
import com.example.foodbill.core.data.database.dao.PersonDao
import com.example.foodbill.core.data.database.entity.AssignmentEntity
import com.example.foodbill.core.data.database.entity.DishEntity
import com.example.foodbill.core.data.database.entity.ParticipantEntity
import com.example.foodbill.core.data.database.entity.PersonEntity
import com.example.foodbill.core.data.database.entity.SharedCostEntity

@Database(
    entities = [
        PersonEntity::class,
        DishEntity::class,
        ParticipantEntity::class,
        AssignmentEntity::class,
        SharedCostEntity::class,
    ],
    version = FoodBillDatabase.VERSION,
)
abstract class FoodBillDatabase : RoomDatabase() {

    abstract fun personDao(): PersonDao

    abstract fun billDao(): BillDao

    companion object {
        const val NAME = "food-bill-calculator.db"
        const val VERSION = 3
    }
}
