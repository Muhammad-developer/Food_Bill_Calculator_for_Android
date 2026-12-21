package com.example.foodbill.core.data.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal object Migration1To2 : Migration(1, 2) {

    private val legacyTables = listOf("portions", "selected_people", "shared_costs", "dishes", "people")
    private val sharedCostColumns = listOf("bread", "tea", "cola", "service")

    override fun migrate(db: SupportSQLiteDatabase) {
        legacyTables.forEach { db.execSQL("ALTER TABLE `$it` RENAME TO `${it}_legacy`") }
        createSchema(db)
        copyData(db)
        legacyTables.forEach { db.execSQL("DROP TABLE `${it}_legacy`") }
    }

    private fun createSchema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `people` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL)",
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_people_name` ON `people` (`name`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `dishes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `price_minor` INTEGER NOT NULL)",
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dishes_name` ON `dishes` (`name`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `participants` (`person_id` INTEGER NOT NULL, " +
                "`position` INTEGER NOT NULL, PRIMARY KEY(`person_id`), " +
                "FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `assignments` (`person_id` INTEGER NOT NULL, " +
                "`dish_id` INTEGER NOT NULL, `portion` REAL NOT NULL, PRIMARY KEY(`person_id`, `dish_id`), " +
                "FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`dish_id`) REFERENCES `dishes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_assignments_dish_id` ON `assignments` (`dish_id`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `shared_costs` (`type` TEXT NOT NULL, " +
                "`amount_minor` INTEGER NOT NULL, PRIMARY KEY(`type`))",
        )
    }

    private fun copyData(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO people (name) SELECT name FROM people_legacy ORDER BY created_at, name")
        db.execSQL(
            "INSERT INTO dishes (name, price_minor) " +
                "SELECT name, CAST(ROUND(price * 100) AS INTEGER) FROM dishes_legacy ORDER BY created_at, name",
        )
        db.execSQL(
            "INSERT INTO participants (person_id, position) " +
                "SELECT people.id, legacy.sort_order FROM selected_people_legacy AS legacy " +
                "INNER JOIN people ON people.name = legacy.name",
        )
        db.execSQL(
            "INSERT INTO assignments (person_id, dish_id, portion) " +
                "SELECT people.id, dishes.id, MAX(legacy.portion, 0.25) FROM portions_legacy AS legacy " +
                "INNER JOIN people ON people.name = legacy.person_name " +
                "INNER JOIN dishes_legacy ON dishes_legacy.id = legacy.dish_id " +
                "INNER JOIN dishes ON dishes.name = dishes_legacy.name",
        )
        sharedCostColumns.forEach { column ->
            db.execSQL(
                "INSERT INTO shared_costs (type, amount_minor) " +
                    "SELECT '$column', CAST(ROUND($column * 100) AS INTEGER) FROM shared_costs_legacy " +
                    "WHERE id = 1 AND $column > 0",
            )
        }
    }
}
