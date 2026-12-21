package com.example.foodbill.core.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "assignments",
    primaryKeys = ["person_id", "dish_id"],
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = DishEntity::class,
            parentColumns = ["id"],
            childColumns = ["dish_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["dish_id"])],
)
data class AssignmentEntity(
    @ColumnInfo(name = "person_id") val personId: Long,
    @ColumnInfo(name = "dish_id") val dishId: Long,
    val portion: Double,
)
