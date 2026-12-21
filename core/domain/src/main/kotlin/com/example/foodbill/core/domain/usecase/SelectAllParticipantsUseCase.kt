package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.repository.BillRepository
import com.example.foodbill.core.domain.repository.PeopleRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class SelectAllParticipantsUseCase @Inject constructor(
    private val peopleRepository: PeopleRepository,
    private val billRepository: BillRepository,
) {
    suspend operator fun invoke() {
        val people = peopleRepository.observePeople().first()
        billRepository.replaceParticipants(people.map { it.id })
    }
}
