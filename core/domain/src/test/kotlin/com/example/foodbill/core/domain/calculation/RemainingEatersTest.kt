package com.example.foodbill.core.domain.calculation

import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import org.junit.Assert.assertEquals
import org.junit.Test

class RemainingEatersTest {

    private val people = (1L..4L).map { Person(it, "Гость $it") }
    private val soup = Dish(1, "Суп", Money(1200))
    private val bread = Dish(2, "Хлеб", Money(600), quantity = 6)

    @Test
    fun `only people without any dish are offered`() {
        val bill = Bill(
            participants = people,
            dishes = listOf(soup, bread),
            assignments = mapOf(1L to mapOf(soup.id to Portion.Default)),
        )

        assertEquals(listOf(2L, 3L, 4L), RemainingEaters.candidates(bill, bread.id))
    }

    @Test
    fun `counted dish left portions are shared evenly`() {
        val bill = Bill(
            participants = people,
            dishes = listOf(soup, bread),
            assignments = mapOf(1L to mapOf(bread.id to Portion.of(3.0))),
        )

        val portions = RemainingEaters.portions(bill, bread.id)

        assertEquals(setOf(2L, 3L, 4L), portions.keys)
        assertEquals(Portion.Default, portions.getValue(2L))
    }

    @Test
    fun `single dish gives a full portion to each`() {
        val bill = Bill(participants = people, dishes = listOf(soup))

        assertEquals(people.associate { it.id to Portion.Default }, RemainingEaters.portions(bill, soup.id))
    }
}
