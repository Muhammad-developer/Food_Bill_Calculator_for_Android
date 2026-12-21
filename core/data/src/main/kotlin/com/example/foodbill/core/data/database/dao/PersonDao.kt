package com.example.foodbill.core.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.foodbill.core.data.database.entity.PersonEntity
import com.example.foodbill.core.data.database.entity.PersonRow
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PersonDao {

    @Query("SELECT id, name FROM people")
    abstract fun observeAll(): Flow<List<PersonRow>>

    @Query("SELECT id, name FROM people WHERE name = :name")
    abstract suspend fun findByName(name: String): PersonRow?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(person: PersonEntity): Long

    @Transaction
    open suspend fun insertIfAbsent(name: String): PersonRow =
        findByName(name) ?: PersonRow(id = insert(PersonEntity(name = name)), name = name)
}
