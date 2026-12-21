package com.example.foodbill.core.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shared_costs")
data class SharedCostEntity(
    @PrimaryKey val type: String,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
)
