package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.fake.FakeBillRepository
import com.example.foodbill.core.domain.fake.FakePeopleRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AddParticipantUseCaseTest {

    private val people = FakePeopleRepository(listOf("Амир"))
    private val bill = FakeBillRepository(people)
    private val addParticipant = AddParticipantUseCase(people, bill)

    @Test
    fun `adds normalized person to directory and bill`() = runBlocking {
        addParticipant("  Новый   участник ")

        assertEquals(listOf("Амир", "Новый участник"), people.observePeople().first().map { it.name })
        assertEquals(listOf("Новый участник"), bill.observeBill().first().participants.map { it.name })
    }

    @Test
    fun `existing person is selected once`() = runBlocking {
        addParticipant("Амир")
        addParticipant("Амир")

        assertEquals(1, people.observePeople().first().size)
        assertEquals(listOf(1L), bill.participantIds.value)
    }

    @Test
    fun `blank name is ignored`() = runBlocking {
        addParticipant("   ")

        assertEquals(1, people.observePeople().first().size)
        assertEquals(emptyList<Long>(), bill.participantIds.value)
    }
}
