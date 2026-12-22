package com.example.foodbill.feature.bill

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodbill.core.domain.input.QuickDishParser
import com.example.foodbill.core.domain.model.BillOverview
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.model.DecimalInput
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Portion
import com.example.foodbill.core.domain.model.ReceiptScanException
import com.example.foodbill.core.domain.model.ReceiptScanProgress
import com.example.foodbill.core.domain.repository.BillReportExporter
import com.example.foodbill.core.domain.repository.BillRepository
import com.example.foodbill.core.domain.usecase.AddParticipantUseCase
import com.example.foodbill.core.domain.usecase.AssignDishToRemainingUseCase
import com.example.foodbill.core.domain.usecase.ObserveBillOverviewUseCase
import com.example.foodbill.core.domain.usecase.PrepareReceiptScannerUseCase
import com.example.foodbill.core.domain.usecase.ScanReceiptUseCase
import com.example.foodbill.core.domain.usecase.SelectAllParticipantsUseCase
import com.example.foodbill.core.domain.wallet.WalletParser
import com.example.foodbill.core.domain.wallet.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

@HiltViewModel
class BillViewModel @Inject constructor(
    observeBillOverview: ObserveBillOverviewUseCase,
    private val billRepository: BillRepository,
    private val addParticipant: AddParticipantUseCase,
    private val selectAllParticipants: SelectAllParticipantsUseCase,
    private val assignDishToRemaining: AssignDishToRemainingUseCase,
    private val scanReceipt: ScanReceiptUseCase,
    private val reportExporter: BillReportExporter,
    private val walletRepository: WalletRepository,
    prepareReceiptScanner: PrepareReceiptScannerUseCase,
) : ViewModel() {

    private val receiptScan = MutableStateFlow<ReceiptScanUiState>(ReceiptScanUiState.Idle)
    private val isExporting = MutableStateFlow(false)
    private val effects = Channel<BillEffect>(Channel.BUFFERED)
    private var scanJob: Job? = null

    val effect: Flow<BillEffect> = effects.receiveAsFlow()

    val uiState: StateFlow<BillUiState> = combine(
        observeBillOverview()
            .map<BillOverview, OverviewState>(OverviewState::Loaded)
            .catch { emit(OverviewState.Unavailable) },
        receiptScan,
        isExporting,
        walletRepository.observeWallet().catch { emit(null) },
    ) { overview, scan, exporting, savedWallet ->
        val base = BillUiState(
            receiptScan = scan,
            isExporting = exporting,
            wallet = savedWallet?.let(WalletParser::parse),
        )
        when (overview) {
            is OverviewState.Loaded -> base.copy(
                storage = StorageStatus.Ready,
                people = overview.value.people,
                bill = overview.value.bill,
                summary = overview.value.summary,
            )
            OverviewState.Unavailable -> base.copy(storage = StorageStatus.Unavailable)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BillUiState())

    init {
        viewModelScope.launch { runCatchingNonCancellation { prepareReceiptScanner() } }
    }

    fun onAction(action: BillAction) {
        when (action) {
            is BillAction.AddPerson -> persist { addParticipant(action.name) }
            is BillAction.ToggleParticipant -> persist { billRepository.toggleParticipant(action.personId) }
            is BillAction.RemoveParticipant -> persist { billRepository.removeParticipant(action.personId) }
            BillAction.SelectAllParticipants -> persist { selectAllParticipants() }
            BillAction.ClearParticipants -> persist { billRepository.clearParticipants() }
            is BillAction.AddDishes -> addDishes(action.input)
            is BillAction.UpdateDish -> persist {
                if (!billRepository.updateDish(action.dishId, dishDraft(action.name, action.price))) {
                    effects.send(BillEffect.ShowMessage(R.string.bill_error_dish_exists))
                }
            }
            is BillAction.RemoveDish -> persist { billRepository.removeDish(action.dishId) }
            is BillAction.ChangeSharedCost -> persist {
                billRepository.setSharedCost(action.type, DecimalInput.toMoney(action.amount).coerceAtLeastZero())
            }
            is BillAction.ToggleDish -> persist { billRepository.toggleAssignment(action.personId, action.dishId) }
            is BillAction.AssignAllDishes -> persist { billRepository.assignAllDishes(action.personId) }
            is BillAction.AssignDishToRemaining -> persist { assignDishToRemaining(action.dishId) }
            is BillAction.ClearDishes -> persist { billRepository.clearAssignments(action.personId) }
            is BillAction.IncreasePortion -> updatePortion(action.personId, action.dishId) {
                it.increased(portionStep(action.dishId))
            }
            is BillAction.DecreasePortion -> updatePortion(action.personId, action.dishId) {
                it.decreased(portionStep(action.dishId))
            }
            is BillAction.ChangePortion -> updatePortion(action.personId, action.dishId) {
                DecimalInput.toPortion(action.portion)
            }
            is BillAction.ScanReceipt -> scan(action.image)
            BillAction.CancelScan -> {
                scanJob?.cancel()
                receiptScan.value = ReceiptScanUiState.Idle
            }
            BillAction.DismissScanResult -> if (receiptScan.value !is ReceiptScanUiState.Scanning) {
                receiptScan.value = ReceiptScanUiState.Idle
            }
            is BillAction.SaveWallet -> persist { walletRepository.saveWallet(action.input) }
            BillAction.ExportReport -> export()
            BillAction.ResetBill -> {
                scanJob?.cancel()
                receiptScan.value = ReceiptScanUiState.Idle
                persist { billRepository.reset() }
            }
        }
    }

    private fun addDishes(input: String) {
        val drafts = QuickDishParser.parse(input)
        if (drafts.isEmpty()) {
            viewModelScope.launch { effects.send(BillEffect.ShowMessage(R.string.bill_error_quick_input)) }
        } else {
            persist { billRepository.saveDishes(drafts) }
        }
    }

    private fun dishDraft(name: String, price: String) = DishDraft.fromInput(name, DecimalInput.toMoney(price))

    private fun portionStep(dishId: Long): Double {
        val countable = uiState.value.bill.dishes.firstOrNull { it.id == dishId }?.isCountable == true
        return if (countable) Portion.WHOLE_STEP else Portion.Half.value
    }

    private fun updatePortion(personId: Long, dishId: Long, transform: (Portion) -> Portion) = persist {
        billRepository.updatePortion(personId, dishId) { current -> transform(current ?: Portion.Default) }
    }

    private fun scan(image: ContentUri) {
        if (receiptScan.value is ReceiptScanUiState.Scanning) return
        receiptScan.value = ReceiptScanUiState.Scanning(sourceName = null, percent = 0)
        val previous = scanJob
        scanJob = viewModelScope.launch {
            previous?.cancelAndJoin()
            var sourceName: String? = null
            try {
                withTimeout(SCAN_TIMEOUT_MILLIS) {
                    scanReceipt(image).collect { progress ->
                        receiptScan.value = when (progress) {
                            is ReceiptScanProgress.Recognizing -> {
                                sourceName = progress.sourceName
                                ReceiptScanUiState.Scanning(progress.sourceName, progress.percent)
                            }
                            is ReceiptScanProgress.Imported -> ReceiptScanUiState.Completed(progress.result)
                        }
                    }
                }
            } catch (exception: TimeoutCancellationException) {
                receiptScan.value = ReceiptScanUiState.Failed(sourceName, ScanError.Timeout)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: ReceiptScanException) {
                receiptScan.value = ReceiptScanUiState.Failed(sourceName, ScanError.Recognition(exception.reason))
            } catch (exception: Exception) {
                receiptScan.value = ReceiptScanUiState.Failed(sourceName, ScanError.Unexpected)
            }
        }
    }

    private fun export() {
        if (isExporting.value) return
        isExporting.value = true
        viewModelScope.launch {
            try {
                val state = uiState.value
                val file = reportExporter.export(state.summary, state.wallet)
                effects.send(BillEffect.ShareReport(file, state.summary, state.wallet))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                effects.send(BillEffect.ShowMessage(R.string.bill_error_export))
            } finally {
                isExporting.value = false
            }
        }
    }

    private fun persist(block: suspend () -> Unit) {
        viewModelScope.launch {
            if (runCatchingNonCancellation { block() }.isFailure) {
                effects.send(BillEffect.ShowMessage(R.string.bill_error_storage))
            }
        }
    }

    private suspend fun <T> runCatchingNonCancellation(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Result.failure(exception)
        }

    private sealed interface OverviewState {
        data class Loaded(val value: BillOverview) : OverviewState
        data object Unavailable : OverviewState
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SCAN_TIMEOUT_MILLIS = 120_000L
    }
}
