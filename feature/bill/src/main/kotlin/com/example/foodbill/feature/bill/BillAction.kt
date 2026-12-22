package com.example.foodbill.feature.bill

import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.model.SharedCostType

sealed interface BillAction {
    data class AddPerson(val name: String) : BillAction
    data class ToggleParticipant(val personId: Long) : BillAction
    data class RemoveParticipant(val personId: Long) : BillAction
    data object SelectAllParticipants : BillAction
    data object ClearParticipants : BillAction
    data class AddDishes(val input: String) : BillAction
    data class UpdateDish(val dishId: Long, val name: String, val price: String) : BillAction
    data class RemoveDish(val dishId: Long) : BillAction
    data class ChangeSharedCost(val type: SharedCostType, val amount: String) : BillAction
    data class ToggleDish(val personId: Long, val dishId: Long) : BillAction
    data class AssignAllDishes(val personId: Long) : BillAction
    data class AssignDishToRemaining(val dishId: Long) : BillAction
    data class ClearDishes(val personId: Long) : BillAction
    data class IncreasePortion(val personId: Long, val dishId: Long) : BillAction
    data class DecreasePortion(val personId: Long, val dishId: Long) : BillAction
    data class ChangePortion(val personId: Long, val dishId: Long, val portion: String) : BillAction
    data class ScanReceipt(val image: ContentUri) : BillAction
    data object CancelScan : BillAction
    data object DismissScanResult : BillAction
    data class SaveWallet(val input: String) : BillAction
    data object ExportReport : BillAction
    data object ResetBill : BillAction
}
