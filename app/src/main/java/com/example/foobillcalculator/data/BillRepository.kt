package com.example.foobillcalculator.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.foobillcalculator.model.BillSnapshot
import com.example.foobillcalculator.model.DefaultPeople
import com.example.foobillcalculator.model.Dish
import com.example.foobillcalculator.model.ReceiptCandidate
import com.example.foobillcalculator.model.SharedCosts
import com.example.foobillcalculator.model.safeMoney
import java.text.Collator
import java.util.Locale

class BillRepository(private val helper: BillDatabaseHelper) {
    private val collator: Collator = Collator.getInstance(Locale("ru")).apply {
        strength = Collator.PRIMARY
    }

    fun ensureSeedPeople() {
        helper.writableDatabase.transaction {
            val count = rawQuery("SELECT COUNT(*) FROM people", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }

            if (count == 0) {
                DefaultPeople.forEachIndexed { index, name ->
                    insertPerson(name, System.currentTimeMillis() + index)
                }
            }
        }
    }

    fun loadSnapshot(): BillSnapshot {
        val db = helper.readableDatabase
        val people = db.query(
            "people",
            arrayOf("name"),
            null,
            null,
            null,
            null,
            null,
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0))
                }
            }.sortedWith(collator)
        }

        val selectedPeople = db.query(
            "selected_people",
            arrayOf("name"),
            null,
            null,
            null,
            null,
            "sort_order ASC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0))
                }
            }
        }

        val dishes = db.query(
            "dishes",
            arrayOf("id", "name", "price"),
            null,
            null,
            null,
            null,
            "created_at ASC, name ASC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Dish(
                            id = cursor.getLong(0),
                            name = cursor.getString(1),
                            price = cursor.getDouble(2).safeMoney(),
                        ),
                    )
                }
            }
        }

        val portions = db.query(
            "portions",
            arrayOf("person_name", "dish_id", "portion"),
            null,
            null,
            null,
            null,
            null,
        ).use { cursor ->
            val result = linkedMapOf<String, MutableMap<Long, Double>>()
            while (cursor.moveToNext()) {
                val person = cursor.getString(0)
                val dishId = cursor.getLong(1)
                val portion = cursor.getDouble(2).safeMoney().coerceAtLeast(MIN_PORTION)
                result.getOrPut(person) { linkedMapOf() }[dishId] = portion
            }
            result
        }

        val costs = db.query(
            "shared_costs",
            arrayOf("bread", "tea", "cola", "service"),
            "id = 1",
            null,
            null,
            null,
            null,
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                SharedCosts(
                    bread = cursor.getDouble(0).safeMoney(),
                    tea = cursor.getDouble(1).safeMoney(),
                    cola = cursor.getDouble(2).safeMoney(),
                    service = cursor.getDouble(3).safeMoney(),
                )
            } else {
                SharedCosts()
            }
        }

        return BillSnapshot(
            people = people,
            selectedPeople = selectedPeople,
            dishes = dishes,
            portions = portions,
            costs = costs,
        )
    }

    fun addPerson(name: String) {
        val normalized = normalizePersonName(name) ?: return
        helper.writableDatabase.transaction {
            insertPerson(normalized)
            if (!isSelected(normalized)) {
                insertSelectedPerson(normalized, selectedCount())
            }
        }
    }

    fun selectAllPeople() {
        helper.writableDatabase.transaction {
            delete("selected_people", null, null)
            val people = loadPeopleInside(this).sortedWith(collator)
            people.forEachIndexed { index, name ->
                insertSelectedPerson(name, index)
            }
        }
    }

    fun clearSelectedPeople() {
        helper.writableDatabase.delete("selected_people", null, null)
    }

    fun removeSelectedPerson(name: String) {
        helper.writableDatabase.delete("selected_people", "name = ?", arrayOf(name))
    }

    fun upsertDish(name: String, price: Double) {
        val normalizedName = name.trim()
        val normalizedPrice = price.safeMoney()

        if (normalizedName.isBlank() || normalizedPrice <= 0.0) return

        helper.writableDatabase.transaction {
            val existing = findDishByName(normalizedName)
            if (existing == null) {
                val values = ContentValues().apply {
                    put("name", normalizedName)
                    put("price", normalizedPrice)
                    put("created_at", System.currentTimeMillis())
                }
                insert("dishes", null, values)
            } else {
                val values = ContentValues().apply {
                    put("name", normalizedName)
                    put("price", normalizedPrice)
                }
                update("dishes", values, "id = ?", arrayOf(existing.id.toString()))
            }
        }
    }

    fun removeDish(dishId: Long) {
        helper.writableDatabase.delete("dishes", "id = ?", arrayOf(dishId.toString()))
    }

    fun setSharedCosts(costs: SharedCosts) {
        helper.writableDatabase.transaction {
            val values = ContentValues().apply {
                put("id", 1)
                put("bread", costs.bread.safeMoney().coerceAtLeast(0.0))
                put("tea", costs.tea.safeMoney().coerceAtLeast(0.0))
                put("cola", costs.cola.safeMoney().coerceAtLeast(0.0))
                put("service", costs.service.safeMoney().coerceAtLeast(0.0))
            }
            insertWithOnConflict("shared_costs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun toggleDish(person: String, dishId: Long) {
        helper.writableDatabase.transaction {
            insertPerson(person)
            val exists = rawQuery(
                "SELECT 1 FROM portions WHERE person_name = ? AND dish_id = ? LIMIT 1",
                arrayOf(person, dishId.toString()),
            ).use(Cursor::moveToFirst)

            if (exists) {
                delete("portions", "person_name = ? AND dish_id = ?", arrayOf(person, dishId.toString()))
            } else {
                insertPortion(person, dishId, DEFAULT_PORTION)
            }
        }
    }

    fun selectAllDishes(person: String) {
        helper.writableDatabase.transaction {
            insertPerson(person)
            val dishes = loadDishesInside(this)
            dishes.forEach { dish ->
                val current = readPortion(person, dish.id) ?: DEFAULT_PORTION
                insertPortion(person, dish.id, current)
            }
        }
    }

    fun clearPersonDishes(person: String) {
        helper.writableDatabase.delete("portions", "person_name = ?", arrayOf(person))
    }

    fun adjustPortion(person: String, dishId: Long, step: Double) {
        helper.writableDatabase.transaction {
            val current = readPortion(person, dishId) ?: DEFAULT_PORTION
            insertPortion(person, dishId, (current + step).coerceAtLeast(MIN_PORTION))
        }
    }

    fun setPortion(person: String, dishId: Long, portion: Double) {
        helper.writableDatabase.transaction {
            insertPortion(person, dishId, portion.safeMoney().takeIf { it > 0.0 } ?: DEFAULT_PORTION)
        }
    }

    fun importReceiptCandidates(candidates: List<ReceiptCandidate>, serviceCharge: Double) {
        helper.writableDatabase.transaction {
            candidates.forEach { candidate ->
                val existing = findDishByName(candidate.name)
                val values = ContentValues().apply {
                    put("name", candidate.name.trim())
                    put("price", candidate.price.safeMoney().coerceAtLeast(0.0))
                }

                if (existing == null && candidate.name.isNotBlank() && candidate.price > 0.0) {
                    values.put("created_at", System.currentTimeMillis())
                    insert("dishes", null, values)
                } else if (existing != null) {
                    update("dishes", values, "id = ?", arrayOf(existing.id.toString()))
                }
            }

            if (serviceCharge > 0.0) {
                val costs = query(
                    "shared_costs",
                    arrayOf("bread", "tea", "cola"),
                    "id = 1",
                    null,
                    null,
                    null,
                    null,
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        SharedCosts(
                            bread = cursor.getDouble(0),
                            tea = cursor.getDouble(1),
                            cola = cursor.getDouble(2),
                            service = serviceCharge,
                        )
                    } else {
                        SharedCosts(service = serviceCharge)
                    }
                }
                val values = ContentValues().apply {
                    put("id", 1)
                    put("bread", costs.bread.safeMoney())
                    put("tea", costs.tea.safeMoney())
                    put("cola", costs.cola.safeMoney())
                    put("service", costs.service.safeMoney())
                }
                insertWithOnConflict("shared_costs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
    }

    fun resetBill() {
        helper.writableDatabase.transaction {
            delete("portions", null, null)
            delete("selected_people", null, null)
            delete("dishes", null, null)
            val values = ContentValues().apply {
                put("id", 1)
                put("bread", 0.0)
                put("tea", 0.0)
                put("cola", 0.0)
                put("service", 0.0)
            }
            insertWithOnConflict("shared_costs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun close() {
        helper.close()
    }

    private fun SQLiteDatabase.loadPeopleInside(db: SQLiteDatabase): List<String> {
        return db.query("people", arrayOf("name"), null, null, null, null, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0))
                }
            }
        }
    }

    private fun SQLiteDatabase.loadDishesInside(db: SQLiteDatabase): List<Dish> {
        return db.query("dishes", arrayOf("id", "name", "price"), null, null, null, null, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(Dish(cursor.getLong(0), cursor.getString(1), cursor.getDouble(2).safeMoney()))
                }
            }
        }
    }

    private fun SQLiteDatabase.findDishByName(name: String): Dish? {
        return query("dishes", arrayOf("id", "name", "price"), null, null, null, null, null).use { cursor ->
            while (cursor.moveToNext()) {
                val dish = Dish(cursor.getLong(0), cursor.getString(1), cursor.getDouble(2).safeMoney())
                if (dish.name.equals(name, ignoreCase = true)) {
                    return@use dish
                }
            }
            null
        }
    }

    private fun SQLiteDatabase.insertPerson(name: String, createdAt: Long = System.currentTimeMillis()) {
        val normalized = normalizePersonName(name) ?: return
        val values = ContentValues().apply {
            put("name", normalized)
            put("created_at", createdAt)
        }
        insertWithOnConflict("people", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    private fun SQLiteDatabase.insertSelectedPerson(name: String, sortOrder: Int) {
        val values = ContentValues().apply {
            put("name", name)
            put("sort_order", sortOrder)
        }
        insertWithOnConflict("selected_people", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun SQLiteDatabase.insertPortion(person: String, dishId: Long, portion: Double) {
        val values = ContentValues().apply {
            put("person_name", person)
            put("dish_id", dishId)
            put("portion", portion.safeMoney().coerceAtLeast(MIN_PORTION))
        }
        insertWithOnConflict("portions", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun SQLiteDatabase.readPortion(person: String, dishId: Long): Double? {
        return rawQuery(
            "SELECT portion FROM portions WHERE person_name = ? AND dish_id = ? LIMIT 1",
            arrayOf(person, dishId.toString()),
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getDouble(0).safeMoney() else null
        }
    }

    private fun SQLiteDatabase.isSelected(name: String): Boolean {
        return rawQuery("SELECT 1 FROM selected_people WHERE name = ? LIMIT 1", arrayOf(name)).use(Cursor::moveToFirst)
    }

    private fun SQLiteDatabase.selectedCount(): Int {
        return rawQuery("SELECT COUNT(*) FROM selected_people", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private inline fun SQLiteDatabase.transaction(block: SQLiteDatabase.() -> Unit) {
        beginTransaction()
        try {
            block()
            setTransactionSuccessful()
        } finally {
            endTransaction()
        }
    }

    private fun normalizePersonName(name: String): String? {
        val normalized = name.replace("\\s+".toRegex(), " ").trim()
        return normalized.takeIf { it.isNotBlank() }
    }

    companion object {
        private const val DEFAULT_PORTION = 1.0
        private const val MIN_PORTION = 0.25
    }
}
