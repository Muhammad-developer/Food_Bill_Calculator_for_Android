package com.example.foobillcalculator.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class BillDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE people (
                name TEXT PRIMARY KEY NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE dishes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                price REAL NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE UNIQUE INDEX idx_dishes_name ON dishes(name)")
        db.execSQL(
            """
            CREATE TABLE selected_people (
                name TEXT PRIMARY KEY NOT NULL,
                sort_order INTEGER NOT NULL,
                FOREIGN KEY(name) REFERENCES people(name) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE portions (
                person_name TEXT NOT NULL,
                dish_id INTEGER NOT NULL,
                portion REAL NOT NULL,
                PRIMARY KEY(person_name, dish_id),
                FOREIGN KEY(person_name) REFERENCES people(name) ON DELETE CASCADE,
                FOREIGN KEY(dish_id) REFERENCES dishes(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE shared_costs (
                id INTEGER PRIMARY KEY CHECK(id = 1),
                bread REAL NOT NULL DEFAULT 0,
                tea REAL NOT NULL DEFAULT 0,
                cola REAL NOT NULL DEFAULT 0,
                service REAL NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL("INSERT INTO shared_costs(id, bread, tea, cola, service) VALUES(1, 0, 0, 0, 0)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS portions")
        db.execSQL("DROP TABLE IF EXISTS selected_people")
        db.execSQL("DROP TABLE IF EXISTS dishes")
        db.execSQL("DROP TABLE IF EXISTS shared_costs")
        db.execSQL("DROP TABLE IF EXISTS people")
        onCreate(db)
    }

    companion object {
        private const val DATABASE_NAME = "food-bill-calculator.db"
        private const val DATABASE_VERSION = 1
    }
}
