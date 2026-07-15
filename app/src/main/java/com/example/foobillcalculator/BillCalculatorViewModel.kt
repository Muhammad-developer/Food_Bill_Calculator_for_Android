package com.example.foobillcalculator

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foobillcalculator.data.BillDatabaseHelper
import com.example.foobillcalculator.data.BillRepository
import com.example.foobillcalculator.data.OcrTextNormalizer
import com.example.foobillcalculator.data.ReceiptParser
import com.example.foobillcalculator.data.TesseractReceiptOcr
import com.example.foobillcalculator.model.BillSnapshot
import com.example.foobillcalculator.model.BillUiState
import com.example.foobillcalculator.model.ReceiptScanState
import com.example.foobillcalculator.model.SharedCosts
import com.example.foobillcalculator.model.parseDecimalInput
import com.example.foobillcalculator.model.toSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BillCalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BillRepository(BillDatabaseHelper(application))
    private val _uiState = MutableStateFlow(BillUiState())

    val uiState: StateFlow<BillUiState> = _uiState.asStateFlow()

    init {
        mutate(databaseMessage = { snapshot -> "Локальная база: ${snapshot.people.size} участников" }) {
            repository.ensureSeedPeople()
        }
    }

    fun addPerson(name: String) {
        mutate(databaseMessage = { "Сохранено локально: ${name.trim()}" }) {
            repository.addPerson(name)
        }
    }

    fun togglePerson(name: String) {
        val selected = _uiState.value.snapshot.selectedPeople.contains(name)
        if (selected) {
            removePerson(name)
        } else {
            mutate {
                repository.addPerson(name)
            }
        }
    }

    fun selectAllPeople() {
        mutate {
            repository.selectAllPeople()
        }
    }

    fun clearPeople() {
        mutate {
            repository.clearSelectedPeople()
        }
    }

    fun removePerson(name: String) {
        mutate {
            repository.removeSelectedPerson(name)
        }
    }

    fun upsertDish(name: String, priceInput: String) {
        mutate {
            repository.upsertDish(name, parseDecimalInput(priceInput))
        }
    }

    fun removeDish(dishId: Long) {
        mutate {
            repository.removeDish(dishId)
        }
    }

    fun setSharedCost(field: SharedCostField, rawValue: String) {
        val value = parseDecimalInput(rawValue).coerceAtLeast(0.0)
        val current = _uiState.value.snapshot.costs
        val next = when (field) {
            SharedCostField.Bread -> current.copy(bread = value)
            SharedCostField.Tea -> current.copy(tea = value)
            SharedCostField.Cola -> current.copy(cola = value)
            SharedCostField.Service -> current.copy(service = value)
        }

        mutate {
            repository.setSharedCosts(next)
        }
    }

    fun toggleDish(person: String, dishId: Long) {
        mutate {
            repository.toggleDish(person, dishId)
        }
    }

    fun selectAllDishes(person: String) {
        mutate {
            repository.selectAllDishes(person)
        }
    }

    fun clearPersonDishes(person: String) {
        mutate {
            repository.clearPersonDishes(person)
        }
    }

    fun adjustPortion(person: String, dishId: Long, step: Double) {
        mutate {
            repository.adjustPortion(person, dishId, step)
        }
    }

    fun setPortion(person: String, dishId: Long, rawValue: String) {
        mutate {
            repository.setPortion(person, dishId, parseDecimalInput(rawValue))
        }
    }

    fun scanReceipt(uri: Uri) {
        val context = getApplication<Application>()
        val fileName = context.displayName(uri)
        val ocr = TesseractReceiptOcr(context)

        _uiState.update {
            it.copy(
                receiptScan = ReceiptScanState(
                    isScanning = true,
                    status = "Подготовка изображения",
                    fileName = fileName,
                ),
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _uiState.update { it.copy(receiptScan = it.receiptScan.copy(status = "Читаю чек: rus+eng OCR")) }

                val rawText = OcrTextNormalizer.normalize(ocr.recognize(uri)).trim()
                val candidates = ReceiptParser.parseItems(rawText)
                val serviceCharge = ReceiptParser.parseServiceCharge(rawText)

                repository.importReceiptCandidates(candidates, serviceCharge)
                val snapshot = repository.loadSnapshot()

                _uiState.update {
                    it.copy(
                        snapshot = snapshot,
                        summary = snapshot.toSummary(),
                        databaseReady = true,
                        databaseMessage = "Локальная база обновлена",
                        receiptScan = ReceiptScanState(
                            isScanning = false,
                            status = if (candidates.isNotEmpty()) {
                                "Добавлено блюд: ${candidates.size}"
                            } else {
                                "Блюда не найдены, проверьте OCR текст"
                            },
                            fileName = fileName,
                            rawText = rawText,
                            candidates = candidates,
                        ),
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        receiptScan = it.receiptScan.copy(
                            isScanning = false,
                            status = "",
                            error = "Не удалось распознать чек: ${error.localizedMessage ?: error::class.java.simpleName}",
                        ),
                    )
                }
            }
        }
    }

    fun resetBill() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.resetBill()
                val snapshot = repository.loadSnapshot()
                _uiState.update {
                    it.copy(
                        snapshot = snapshot,
                        summary = snapshot.toSummary(),
                        databaseReady = true,
                        databaseMessage = "Новый расчет готов",
                        receiptScan = ReceiptScanState(),
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        databaseReady = false,
                        databaseMessage = "Не удалось очистить расчет",
                    )
                }
            }
        }
    }

    fun setExporting(exporting: Boolean) {
        _uiState.update { it.copy(isExporting = exporting) }
    }

    override fun onCleared() {
        super.onCleared()
        repository.close()
    }

    private fun mutate(
        databaseMessage: ((BillSnapshot) -> String)? = null,
        action: () -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                action()
                val snapshot = repository.loadSnapshot()
                _uiState.update {
                    it.copy(
                        snapshot = snapshot,
                        summary = snapshot.toSummary(),
                        databaseReady = true,
                        databaseMessage = databaseMessage?.invoke(snapshot)
                            ?: "Локальная база обновлена",
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        databaseReady = false,
                        databaseMessage = "Локальная база недоступна",
                    )
                }
            }
        }
    }
}

enum class SharedCostField {
    Bread,
    Tea,
    Cola,
    Service,
}

private fun Application.displayName(uri: Uri): String {
    return contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        ?: uri.lastPathSegment
        ?: "receipt.jpg"
}
