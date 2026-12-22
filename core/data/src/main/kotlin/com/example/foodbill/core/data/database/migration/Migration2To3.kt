package com.example.foodbill.core.data.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.foodbill.core.domain.model.DishName

internal object Migration2To3 : Migration(2, 3) {

    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `dishes` ADD COLUMN `quantity` INTEGER NOT NULL DEFAULT 1")
        val dishes = buildList {
            db.query("SELECT id, name FROM dishes").use { cursor ->
                while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1))
            }
        }
        val names = dishes.map { it.second.lowercase() }.toMutableSet()
        dishes.forEach { (id, name) ->
            val (base, quantity) = DishName.split(name)
            if (quantity <= 1 || base.lowercase() in names) return@forEach
            names -= name.lowercase()
            names += base.lowercase()
            db.execSQL("UPDATE dishes SET name = ?, quantity = ? WHERE id = ?", arrayOf<Any>(base, quantity, id))
            rescalePortions(db, id, quantity)
        }
    }

    private fun rescalePortions(db: SupportSQLiteDatabase, dishId: Long, quantity: Int) {
        val total = db.query("SELECT COALESCE(SUM(portion), 0) FROM assignments WHERE dish_id = ?", arrayOf(dishId))
            .use { cursor -> if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0 }
        if (total <= 0.0) return
        db.execSQL(
            "UPDATE assignments SET portion = ROUND(portion * ? / ?, 2) WHERE dish_id = ?",
            arrayOf<Any>(quantity, total, dishId),
        )
    }
}
