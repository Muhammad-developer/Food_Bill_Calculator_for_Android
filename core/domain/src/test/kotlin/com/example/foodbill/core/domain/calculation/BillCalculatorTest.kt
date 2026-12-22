package com.example.foodbill.core.domain.calculation

import com.example.foodbill.core.domain.model.Bill
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.core.domain.model.SharedCostType
import com.example.foodbill.core.domain.model.SharedCosts
import com.example.foodbill.core.domain.model.sum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillCalculatorTest {

    private val calculator = BillCalculator()

    private val amir = Person(1, "Амир")
    private val bahrom = Person(2, "Бахром")
    private val dilshod = Person(3, "Дилшод")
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
    fun `dish price is split between eaters by their portions`() {
        val bill = Bill(
            participants = listOf(amir, bahrom),
            dishes = listOf(plov, tea),
            assignments = mapOf(
                amir.id to mapOf(plov.id to Portion.Default, tea.id to Portion.Half),
                bahrom.id to mapOf(plov.id to Portion.Half),
            ),
            sharedCosts = SharedCosts(mapOf(SharedCostType.Bread to Money(301))),
        )

        val summary = calculator.calculate(bill)

        assertEquals(Money(3500), summary.dishesTotal)
        assertEquals(Money(3801), summary.total)
        assertEquals(Money(2000 + 500 + 151), summary.participant(amir.id)!!.total)
        assertEquals(Money(1000 + 150), summary.participant(bahrom.id)!!.total)
        assertBalanced(summary)
        assertEquals(Money.Zero, summary.unassigned)
    }

    @Test
    fun `everyone ticked on a single dish pays an equal part`() {
        val bill = Bill(
            participants = listOf(amir, bahrom, dilshod),
            dishes = listOf(Dish(12, "Торт", Money(1000))),
            assignments = listOf(amir, bahrom, dilshod).associate { it.id to mapOf(12L to Portion.Default) },
        )

        val summary = calculator.calculate(bill)

        assertEquals(listOf(Money(334), Money(333), Money(333)), summary.participants.map { it.total })
        assertBalanced(summary)
    }

    @Test
    fun `counted dish charges each eater for the portions taken`() {
        val salad = Dish(13, "Салат", Money(9250), quantity = 5)
        val bill = Bill(
            participants = listOf(amir, bahrom),
            dishes = listOf(salad),
            assignments = mapOf(
                amir.id to mapOf(salad.id to Portion.Default),
                bahrom.id to mapOf(salad.id to Portion.of(2.0)),
            ),
        )

        val summary = calculator.calculate(bill)

        assertEquals(Money(1850), summary.participant(amir.id)!!.total)
        assertEquals(Money(3700), summary.participant(bahrom.id)!!.total)
        assertEquals(Money(3700), summary.unassigned)
        assertEquals(2.0, summary.split(salad.id)!!.remainingPortions, 0.0)
        assertBalanced(summary)
    }

    @Test
    fun `counted dish with more portions than ordered is shared by weight`() {
        val salad = Dish(13, "Салат", Money(1000), quantity = 2)
        val bill = Bill(
            participants = listOf(amir, bahrom, dilshod),
            dishes = listOf(salad),
            assignments = listOf(amir, bahrom, dilshod).associate { it.id to mapOf(salad.id to Portion.Default) },
        )

        val summary = calculator.calculate(bill)

        assertEquals(Money.Zero, summary.unassigned)
        assertEquals(Money(1000), summary.assignedTotal)
        assertBalanced(summary)
    }

    @Test
    fun `six people with one on kebab and five on a counted dish`() {
        val people = (1L..6L).map { Person(it, "Гость $it") }
        val kebab = Dish(20, "Шашлык", Money(2800))
        val rice = Dish(21, "Рис", Money(9250), quantity = 5)
        val withKebab = Bill(
            participants = people,
            dishes = listOf(kebab, rice),
            assignments = mapOf(people.first().id to mapOf(kebab.id to Portion.Default)),
            sharedCosts = SharedCosts(mapOf(SharedCostType.Service to Money(5300))),
        )
        val portions = RemainingEaters.portions(withKebab, rice.id)
        val bill = withKebab.copy(
            assignments = withKebab.assignments + portions.mapValues { (_, portion) -> mapOf(rice.id to portion) },
        )

        val summary = calculator.calculate(bill)

        assertEquals(people.drop(1).map { it.id }.toSet(), portions.keys)
        assertTrue(portions.values.all { it == Portion.Default })
        assertEquals(Money(17350), summary.total)
        assertEquals(Money(2800 + 884), summary.participants[0].total)
        assertEquals(
            listOf(2734L, 2733L, 2733L, 2733L, 2733L).map(::Money),
            summary.participants.drop(1).map { it.total },
        )
        assertEquals(Money.Zero, summary.unassigned)
        assertBalanced(summary)
    }

    @Test
    fun `bill total is shown without participants and stays unassigned`() {
        val bill = Bill(dishes = listOf(tea), sharedCosts = SharedCosts(mapOf(SharedCostType.Tea to Money(200))))

        val summary = calculator.calculate(bill)

        assertEquals(Money(700), summary.total)
        assertEquals(Money(700), summary.unassigned)
        assertEquals(listOf(tea), summary.unassignedDishes.map { it.dish })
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
        assertEquals(Money(3000), summary.participant(amir.id)!!.total)
        assertBalanced(summary)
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

    private fun assertBalanced(summary: BillSummary) {
        assertEquals(summary.total, summary.participants.map { it.total }.sum() + summary.unassigned)
        summary.dishes.forEach { split ->
            assertEquals(split.dish.price, split.shares.values.sum() + split.unassigned)
        }
    }
}
