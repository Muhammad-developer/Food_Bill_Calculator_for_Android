package com.example.foodbill.core.domain.input

import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

class QuickDishParserTest {

    @Test
    fun `parses name with trailing price`() {
        assertEquals(listOf(DishDraft("Плов", Money(3500))), QuickDishParser.parse("Плов 35"))
        assertEquals(listOf(DishDraft("Чай зеленый", Money(250))), QuickDishParser.parse("Чай зеленый 2,5 смн"))
    }

    @Test
    fun `multiplies price by count and parses leading price`() {
        assertEquals(listOf(DishDraft("Самбуса ×3", Money(3600))), QuickDishParser.parse("Самбуса 12 ×3"))
        assertEquals(listOf(DishDraft("Плов ×2", Money(9000))), QuickDishParser.parse("Плов 45x2"))
        assertEquals(listOf(DishDraft("Чай ×4", Money(1000))), QuickDishParser.parse("Чай 2,5 смн × 4"))
        assertEquals(listOf(DishDraft("Нон", Money(400))), QuickDishParser.parse("Нон 4 ×1"))
        assertEquals(listOf(DishDraft("Самбуса", Money(600))), QuickDishParser.parse("6 Самбуса"))
    }

    @Test
    fun `parses several lines and skips invalid ones`() {
        val drafts = QuickDishParser.parse("Плов 35\nСалат\nКола 0.5л 8;  Нон - 4")

        assertEquals(
            listOf(DishDraft("Плов", Money(3500)), DishDraft("Кола 0.5л", Money(800)), DishDraft("Нон", Money(400))),
            drafts,
        )
    }
}
