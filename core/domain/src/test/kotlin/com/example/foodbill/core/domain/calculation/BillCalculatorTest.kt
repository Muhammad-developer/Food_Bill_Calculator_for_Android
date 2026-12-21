package com.example.foodbill.core.domain.calculation

import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.core.domain.model.SharedCostType
import com.example.foodbill.core.domain.model.SharedCosts
import org.junit.Assert.assertEquals
import org.junit.Test

class BillCalculatorTest {

    private val calculator = BillCalculator()

    private val amir = Person(1, "Амир")
    private val bahrom = Person(2, "Бахром")
    private val plov = Dish(10, "Плов", Money(3000))
    private val tea = Dish(11, "Чай", Money(500))

    @Test
    fun `empty bill produces zero summary`() {
        val summary = calculator.calculate(Bill())

        assertEquals(0, summary.participantCount)
        assertEquals(Money.Zero, summary.total)
        assertEquals(Money.Zero, summary.averagePerParticipant)
    }

    @Test
    fun `dishes are charged by portion and shared costs are split`() {
        val bill = Bill(
            participants = listOf(amir, bahrom),
            dishes = listOf(plov, tea),
            assignments = mapOf(
                amir.id to mapOf(plov.id to Portion.Default, tea.id to Portion.of(0.5)),
                bahrom.id to mapOf(plov.id to Portion.of(0.5)),
            ),
            sharedCosts = SharedCosts(mapOf(SharedCostType.Bread to Money(301))),
        )

        val summary = calculator.calculate(bill)

        assertEquals(Money(4750), summary.dishesTotal)
        assertEquals(Money(301), summary.sharedTotal)
        assertEquals(Money(5051), summary.total)
        assertEquals(Money(3250 + 151), summary.participant(amir.id)!!.total)
        assertEquals(Money(1500 + 150), summary.participant(bahrom.id)!!.total)
        assertEquals(summary.total, summary.participants.map { it.total }.fold(Money.Zero, Money::plus))
    }

    @Test
    fun `assignments of deselected participants and removed dishes are ignored`() {
        val bill = Bill(
            participants = listOf(amir),
            dishes = listOf(plov),
            assignments = mapOf(
                amir.id to mapOf(plov.id to Portion.Default, 99L to Portion.Default),
                bahrom.id to mapOf(plov.id to Portion.Default),
            ),
        )

        val summary = calculator.calculate(bill)

        assertEquals(1, summary.participant(amir.id)!!.dishes.size)
        assertEquals(Money(3000), summary.dishesTotal)
    }

    @Test
    fun `participant dishes are sorted by name`() {
        val bill = Bill(
            participants = listOf(amir),
            dishes = listOf(tea, plov),
            assignments = mapOf(amir.id to mapOf(tea.id to Portion.Default, plov.id to Portion.Default)),
        )

        val names = calculator.calculate(bill).participant(amir.id)!!.dishes.map { it.dish.name }

        assertEquals(listOf("Плов", "Чай"), names)
    }
}
