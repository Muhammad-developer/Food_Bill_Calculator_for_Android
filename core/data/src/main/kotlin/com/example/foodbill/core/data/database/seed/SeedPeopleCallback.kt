package com.example.foodbill.core.data.database.seed

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

internal class SeedPeopleCallback(
    private val names: List<String> = DefaultPeople,
) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        names.forEach { name ->
            db.execSQL("INSERT OR IGNORE INTO people (name) VALUES (?)", arrayOf(name))
        }
    }
}
