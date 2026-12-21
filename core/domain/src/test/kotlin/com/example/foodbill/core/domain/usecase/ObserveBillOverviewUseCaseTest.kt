package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.calculation.BillCalculator
import com.example.foodbill.core.domain.fake.FakeBillRepository
import com.example.foodbill.core.domain.fake.FakePeopleRepository
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveBillOverviewUseCaseTest {

    @Test
    fun `combines directory, bill and calculated summary`() = runBlocking {
        val people = FakePeopleRepository(listOf("Амир", "Бахром"))
        val bill = FakeBillRepository(people)
        bill.addParticipant(1)
        bill.saveDishes(listOf(DishDraft("Плов", Money(3000))))
        bill.toggleAssignment(1, 1)

        val overview = ObserveBillOverviewUseCase(people, bill, BillCalculator(), Dispatchers.Unconfined)().first()

        assertEquals(2, overview.people.size)
        assertEquals(1, overview.bill.participants.size)
        assertEquals(Money(3000), overview.summary.total)
    }
}
