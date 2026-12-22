package com.example.foodbill.core.domain.usecase

import com.example.foodbill.core.domain.calculation.RemainingEaters
import com.example.foodbill.core.domain.repository.BillRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class AssignDishToRemainingUseCase @Inject constructor(
    private val billRepository: BillRepository,
) {
    suspend operator fun invoke(dishId: Long) {
        val portions = RemainingEaters.portions(billRepository.observeBill().first(), dishId)
        if (portions.isNotEmpty()) billRepository.assignDish(dishId, portions)
    }
}
