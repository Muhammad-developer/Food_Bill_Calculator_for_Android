package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.fake.FakeBillRepository
import com.example.foodbill.core.domain.fake.FakePeopleRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectAllParticipantsUseCaseTest {

    @Test
    fun `replaces selection with whole directory in directory order`() = runBlocking {
        val people = FakePeopleRepository(listOf("Амир", "Бахром", "Диловар"))
        val bill = FakeBillRepository(people)
        bill.addParticipant(3)

        SelectAllParticipantsUseCase(people, bill)()

        assertEquals(listOf(1L, 2L, 3L), bill.participantIds.value)
    }
}
