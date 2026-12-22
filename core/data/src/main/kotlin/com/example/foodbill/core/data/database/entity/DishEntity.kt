package com.example.foodbill.core.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dishes",
    indices = [Index(value = ["name"], unique = true)],
)
data class DishEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "price_minor") val priceMinor: Long,
    @ColumnInfo(defaultValue = "1") val quantity: Int = 1,
)
