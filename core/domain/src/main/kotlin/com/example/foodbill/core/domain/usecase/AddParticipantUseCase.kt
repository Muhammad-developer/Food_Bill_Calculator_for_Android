package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.model.Person
import com.example.foodbill.core.domain.repository.BillRepository
import com.example.foodbill.core.domain.repository.PeopleRepository
import javax.inject.Inject

class AddParticipantUseCase @Inject constructor(
    private val peopleRepository: PeopleRepository,
    private val billRepository: BillRepository,
) {
    suspend operator fun invoke(name: String) {
        val normalized = Person.normalizeName(name) ?: return
        val person = peopleRepository.addPerson(normalized)
        billRepository.addParticipant(person.id)
    }
}
