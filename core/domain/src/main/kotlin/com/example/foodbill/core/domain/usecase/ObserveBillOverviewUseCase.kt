package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.calculation.BillCalculator
import com.example.foodbill.core.domain.coroutines.DefaultDispatcher
import com.example.foodbill.core.domain.model.BillOverview
import com.example.foodbill.core.domain.repository.BillRepository
import com.example.foodbill.core.domain.repository.PeopleRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class ObserveBillOverviewUseCase @Inject constructor(
    private val peopleRepository: PeopleRepository,
    private val billRepository: BillRepository,
    private val calculator: BillCalculator,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<BillOverview> =
        combine(peopleRepository.observePeople(), billRepository.observeBill()) { people, bill ->
            BillOverview(people = people, bill = bill, summary = calculator.calculate(bill))
        }.flowOn(dispatcher)
}
