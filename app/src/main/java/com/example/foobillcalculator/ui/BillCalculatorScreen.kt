package com.example.foobillcalculator.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.foobillcalculator.BillCalculatorViewModel
import com.example.foobillcalculator.SharedCostField
import com.example.foobillcalculator.export.ReportImageExporter
import com.example.foobillcalculator.model.BillSnapshot
import com.example.foobillcalculator.model.BillUiState
import com.example.foobillcalculator.model.Dish
import com.example.foobillcalculator.model.ParticipantTotal
import com.example.foobillcalculator.model.ReceiptCandidate
import com.example.foobillcalculator.model.SharedCosts
import com.example.foobillcalculator.model.formatInputNumber
import com.example.foobillcalculator.model.formatMoney
import com.example.foobillcalculator.model.formatPortion
import com.example.foobillcalculator.model.initials
import com.example.foobillcalculator.model.parseDecimalInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BillCalculatorRoute(
    viewModel: BillCalculatorViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.scanReceipt(uri)
    }

    BillCalculatorScreen(
        state = state,
        onAddPerson = viewModel::addPerson,
        onTogglePerson = viewModel::togglePerson,
        onSelectAllPeople = viewModel::selectAllPeople,
        onClearPeople = viewModel::clearPeople,
        onRemovePerson = viewModel::removePerson,
        onAddDish = viewModel::upsertDish,
        onRemoveDish = viewModel::removeDish,
        onSharedCostChange = viewModel::setSharedCost,
        onToggleDish = viewModel::toggleDish,
        onSelectAllDishes = viewModel::selectAllDishes,
        onClearPersonDishes = viewModel::clearPersonDishes,
        onAdjustPortion = viewModel::adjustPortion,
        onSetPortion = viewModel::setPortion,
        onPickReceipt = { receiptPicker.launch("image/*") },
        onResetBill = viewModel::resetBill,
        onExportReport = {
            scope.launch {
                viewModel.setExporting(true)
                runCatching {
                    withContext(Dispatchers.Default) {
                        ReportImageExporter.createShareIntent(context, state.summary)
                    }
                }.onSuccess { intent ->
                    context.startActivity(intent)
                }.onFailure {
                    Toast.makeText(context, "Не удалось создать PNG", Toast.LENGTH_SHORT).show()
                }
                viewModel.setExporting(false)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillCalculatorScreen(
    state: BillUiState,
    onAddPerson: (String) -> Unit,
    onTogglePerson: (String) -> Unit,
    onSelectAllPeople: () -> Unit,
    onClearPeople: () -> Unit,
    onRemovePerson: (String) -> Unit,
    onAddDish: (String, String) -> Unit,
    onRemoveDish: (Long) -> Unit,
    onSharedCostChange: (SharedCostField, String) -> Unit,
    onToggleDish: (String, Long) -> Unit,
    onSelectAllDishes: (String) -> Unit,
    onClearPersonDishes: (String) -> Unit,
    onAdjustPortion: (String, Long, Double) -> Unit,
    onSetPortion: (String, Long, String) -> Unit,
    onPickReceipt: () -> Unit,
    onResetBill: () -> Unit,
    onExportReport: () -> Unit,
) {
    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            BottomSummaryBar(
                state = state,
                onResetBill = onResetBill,
                onExportReport = onExportReport,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HeroPanel(state = state)
            }
            item {
                DishesPanel(
                    dishes = state.snapshot.dishes,
                    receiptState = state.receiptScan,
                    onAddDish = onAddDish,
                    onRemoveDish = onRemoveDish,
                    onPickReceipt = onPickReceipt,
                )
            }
            item {
                SharedCostsPanel(
                    costs = state.snapshot.costs,
                    perPersonShare = state.summary.perPersonShare,
                    onSharedCostChange = onSharedCostChange,
                )
            }
            item {
                PeoplePanel(
                    state = state,
                    onAddPerson = onAddPerson,
                    onTogglePerson = onTogglePerson,
                    onSelectAllPeople = onSelectAllPeople,
                    onClearPeople = onClearPeople,
                    onRemovePerson = onRemovePerson,
                )
            }
            if (state.snapshot.selectedPeople.isNotEmpty() && state.snapshot.dishes.isEmpty()) {
                item {
                    AssignmentsEmptyPanel(selectedCount = state.snapshot.selectedPeople.size)
                }
            }
            if (state.snapshot.selectedPeople.isNotEmpty() && state.snapshot.dishes.isNotEmpty()) {
                items(
                    items = state.snapshot.selectedPeople,
                    key = { person -> person },
                ) { person ->
                    ParticipantCard(
                        person = person,
                        snapshot = state.snapshot,
                        participantTotal = state.summary.participants.firstOrNull { it.name == person },
                        onToggleDish = onToggleDish,
                        onSelectAllDishes = onSelectAllDishes,
                        onClearPersonDishes = onClearPersonDishes,
                        onAdjustPortion = onAdjustPortion,
                        onSetPortion = onSetPortion,
                        onRemovePerson = onRemovePerson,
                    )
                }
            }
            item {
                ReportPanel(
                    state = state,
                    onResetBill = onResetBill,
                    onExportReport = onExportReport,
                )
            }
        }
    }
}

@Composable
private fun BottomSummaryBar(
    state: BillUiState,
    onResetBill: () -> Unit,
    onExportReport: () -> Unit,
) {
    Surface(
        color = Color.White,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatMoney(state.summary.overallTotal),
                    style = MaterialTheme.typography.titleLarge,
                    color = GreenSurface,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = "${state.summary.participantCount} участников · ${state.summary.dishCount} блюд",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onResetBill,
                enabled = state.snapshot.dishes.isNotEmpty() ||
                    state.snapshot.selectedPeople.isNotEmpty() ||
                    state.snapshot.costs.total > 0.0,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Новый")
            }
            Button(
                onClick = onExportReport,
                enabled = state.summary.participantCount > 0 && !state.isExporting,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (state.isExporting) "PNG" else "PNG")
            }
        }
    }
}

@Composable
private fun AssignmentsEmptyPanel(selectedCount: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SelectedSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Group, contentDescription = null, tint = GreenSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Распределение", fontWeight = FontWeight.Black)
                Text(
                    "$selectedCount участников выбрано",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("0 блюд", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroPanel(state: BillUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = DarkSurface,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, tint = AccentGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Командный обед",
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Разделение счета",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                }
                StatusBadge(
                    icon = if (state.databaseReady) Icons.Default.Check else Icons.Default.Clear,
                    text = state.databaseMessage,
                    tint = if (state.databaseReady) SuccessGreen else ErrorRed,
                )
            }

            Text(
                text = formatMoney(state.summary.overallTotal),
                style = MaterialTheme.typography.displaySmall,
                color = AccentGold,
                fontWeight = FontWeight.Black,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroMetric("${state.summary.participantCount} участников")
                HeroMetric("${state.summary.dishCount} блюд")
                HeroMetric("Средний чек: ${formatMoney(state.summary.averageTotal)}")
            }
        }
    }
}

@Composable
private fun HeroMetric(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.1f),
        contentColor = Color.White,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DishesPanel(
    dishes: List<Dish>,
    receiptState: com.example.foobillcalculator.model.ReceiptScanState,
    onAddDish: (String, String) -> Unit,
    onRemoveDish: (Long) -> Unit,
    onPickReceipt: () -> Unit,
) {
    var dishName by rememberSaveable { mutableStateOf("") }
    var dishPrice by rememberSaveable { mutableStateOf("") }

    SectionCard(
        title = "Блюда",
        icon = Icons.Default.Restaurant,
        trailing = "${dishes.size}",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    modifier = Modifier.weight(1.2f),
                    value = dishName,
                    onValueChange = { dishName = it },
                    label = { Text("Название") },
                    singleLine = true,
                )
                OutlinedTextField(
                    modifier = Modifier.weight(0.8f),
                    value = dishPrice,
                    onValueChange = { dishPrice = it },
                    label = { Text("Цена") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onAddDish(dishName, dishPrice)
                    dishName = ""
                    dishPrice = ""
                },
                enabled = dishName.isNotBlank() && parseDecimalInput(dishPrice) > 0.0,
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Добавить блюдо")
            }

            if (dishes.isEmpty()) {
                EmptyState(icon = Icons.Default.Receipt, text = "Чек пока пуст")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dishes.forEach { dish ->
                        DishListRow(dish = dish, onRemoveDish = onRemoveDish)
                    }
                }
            }

            ScannerPanel(
                receiptState = receiptState,
                onPickReceipt = onPickReceipt,
            )
        }
    }
}

@Composable
private fun DishListRow(
    dish: Dish,
    onRemoveDish: (Long) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = SoftSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SelectedSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Restaurant, contentDescription = null, tint = GreenSurface, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(dish.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Black)
                Text(formatMoney(dish.price), style = MaterialTheme.typography.bodySmall, color = Coral, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { onRemoveDish(dish.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Удалить блюдо", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ScannerPanel(
    receiptState: com.example.foobillcalculator.model.ReceiptScanState,
    onPickReceipt: () -> Unit,
) {
    var showRawText by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = SoftSurface,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Сканер чека", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = receiptState.fileName.ifBlank { "Импорт блюд с фото" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onPickReceipt,
                    enabled = !receiptState.isScanning,
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (receiptState.isScanning) "OCR" else "Фото")
                }
            }

            if (receiptState.status.isNotBlank() || receiptState.error.isNotBlank()) {
                Text(
                    text = receiptState.error.ifBlank { receiptState.status },
                    color = if (receiptState.error.isBlank()) SuccessGreen else ErrorRed,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (receiptState.candidates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    receiptState.candidates.take(5).forEach { candidate ->
                        ReceiptCandidateLine(candidate)
                    }
                }
            }

            if (receiptState.rawText.isNotBlank()) {
                TextButton(onClick = { showRawText = !showRawText }) {
                    Text(if (showRawText) "Скрыть OCR текст" else "Показать OCR текст")
                }
                if (showRawText) {
                    Text(
                        text = receiptState.rawText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .verticalScroll(rememberScrollState())
                            .background(DarkSurface, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptCandidateLine(candidate: ReceiptCandidate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(candidate.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = "${formatMoney(candidate.price)} x ${formatPortion(candidate.quantity)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SharedCostsPanel(
    costs: SharedCosts,
    perPersonShare: Double,
    onSharedCostChange: (SharedCostField, String) -> Unit,
) {
    SectionCard(
        title = "Общие расходы",
        icon = Icons.Default.Receipt,
        trailing = formatMoney(costs.total),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CostField(
                    modifier = Modifier.weight(1f),
                    label = "Хлеб",
                    value = costs.bread,
                    field = SharedCostField.Bread,
                    onSharedCostChange = onSharedCostChange,
                )
                CostField(
                    modifier = Modifier.weight(1f),
                    label = "Чай",
                    value = costs.tea,
                    field = SharedCostField.Tea,
                    onSharedCostChange = onSharedCostChange,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CostField(
                    modifier = Modifier.weight(1f),
                    label = "Кола",
                    value = costs.cola,
                    field = SharedCostField.Cola,
                    onSharedCostChange = onSharedCostChange,
                )
                CostField(
                    modifier = Modifier.weight(1f),
                    label = "Сервис",
                    value = costs.service,
                    field = SharedCostField.Service,
                    onSharedCostChange = onSharedCostChange,
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = DarkSurface,
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("На человека", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(formatMoney(perPersonShare), color = AccentGold, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun CostField(
    modifier: Modifier = Modifier,
    label: String,
    value: Double,
    field: SharedCostField,
    onSharedCostChange: (SharedCostField, String) -> Unit,
) {
    var text by rememberSaveable(label) { mutableStateOf(formatInputNumber(value)) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(value, isFocused) {
        if (!isFocused && parseDecimalInput(text) != value) {
            text = formatInputNumber(value)
        }
    }

    OutlinedTextField(
        modifier = modifier.onFocusChanged { focusState ->
            val wasFocused = isFocused
            isFocused = focusState.isFocused
            if (wasFocused && !focusState.isFocused) {
                onSharedCostChange(field, text)
            }
        },
        value = text,
        onValueChange = {
            text = it
            if (!it.endsWith(".") && !it.endsWith(",")) {
                onSharedCostChange(field, it)
            }
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        trailingIcon = if (text.isNotBlank()) {
            {
                IconButton(
                    onClick = {
                        text = ""
                        onSharedCostChange(field, "")
                    },
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Очистить $label")
                }
            }
        } else {
            null
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeoplePanel(
    state: BillUiState,
    onAddPerson: (String) -> Unit,
    onTogglePerson: (String) -> Unit,
    onSelectAllPeople: () -> Unit,
    onClearPeople: () -> Unit,
    onRemovePerson: (String) -> Unit,
) {
    var newPerson by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf("") }
    val selected = state.snapshot.selectedPeople.toSet()
    val filteredPeople = remember(state.snapshot.people, search) {
        state.snapshot.people
            .filter { it.contains(search.trim(), ignoreCase = true) }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Group, contentDescription = null, tint = GreenSurface)
                    Text("Участники", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
                CountPill("${state.summary.participantCount}/${state.snapshot.people.size}")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    onClick = onSelectAllPeople,
                    enabled = state.snapshot.people.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Все")
                }
                OutlinedButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    onClick = onClearPeople,
                    enabled = state.snapshot.selectedPeople.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Coral,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    ),
                ) {
                    Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Очистить")
                }
            }

            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = newPerson,
                onValueChange = { newPerson = it },
                label = { Text("Новый участник") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        enabled = newPerson.isNotBlank(),
                        onClick = {
                            onAddPerson(newPerson)
                            newPerson = ""
                        },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Добавить")
                    }
                },
            )

            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = search,
                onValueChange = { search = it },
                label = { Text("Поиск по базе") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (search.isNotBlank()) {
                    {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Очистить поиск")
                        }
                    }
                } else {
                    null
                },
            )

            if (state.snapshot.selectedPeople.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(state.snapshot.selectedPeople, key = { it }) { person ->
                        FilterChip(
                            selected = true,
                            onClick = { onRemovePerson(person) },
                            label = { Text(person, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filteredPeople.forEach { person ->
                    PersonOptionRow(
                        person = person,
                        selected = selected.contains(person),
                        onClick = { onTogglePerson(person) },
                    )
                }
            }

            Text(
                text = if (search.isBlank()) {
                    "Список листается: ${state.snapshot.people.size} участников"
                } else {
                    "Найдено: ${filteredPeople.size}"
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CountPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SoftSurface,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
            color = GreenSurface,
        )
    }
}

@Composable
private fun PersonOptionRow(
    person: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) SelectedSurface else SoftSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Avatar(person, compact = true)
            Text(
                text = person,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = GreenSurface, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ParticipantCard(
    person: String,
    snapshot: BillSnapshot,
    participantTotal: ParticipantTotal?,
    onToggleDish: (String, Long) -> Unit,
    onSelectAllDishes: (String) -> Unit,
    onClearPersonDishes: (String) -> Unit,
    onAdjustPortion: (String, Long, Double) -> Unit,
    onSetPortion: (String, Long, String) -> Unit,
    onRemovePerson: (String) -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Avatar(person)
                Column(modifier = Modifier.weight(1f)) {
                    Text(person, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${participantTotal?.dishes?.size ?: 0} блюд · ${formatMoney(participantTotal?.total ?: 0.0)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onRemovePerson(person) }) {
                    Icon(Icons.Default.Close, contentDescription = "Убрать участника")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectAllDishes(person) },
                    enabled = snapshot.dishes.isNotEmpty(),
                ) {
                    Text("Все блюда")
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onClearPersonDishes(person) },
                    enabled = participantTotal?.dishes?.isNotEmpty() == true,
                ) {
                    Text("Сбросить")
                }
            }

            if (snapshot.dishes.isEmpty()) {
                EmptyState(icon = Icons.Default.Restaurant, text = "Нет блюд")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.dishes.forEach { dish ->
                        DishAssignmentRow(
                            person = person,
                            dish = dish,
                            selected = snapshot.isSelected(person, dish.id),
                            portion = snapshot.portion(person, dish.id),
                            onToggleDish = onToggleDish,
                            onAdjustPortion = onAdjustPortion,
                            onSetPortion = onSetPortion,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DishAssignmentRow(
    person: String,
    dish: Dish,
    selected: Boolean,
    portion: Double,
    onToggleDish: (String, Long) -> Unit,
    onAdjustPortion: (String, Long, Double) -> Unit,
    onSetPortion: (String, Long, String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) SelectedSurface else SoftSurface,
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onToggleDish(person, dish.id) },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(dish.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    Text(formatMoney(dish.price), style = MaterialTheme.typography.bodySmall, color = Coral)
                }
            }
            if (selected) {
                PortionStepper(
                    portion = portion,
                    onMinus = { onAdjustPortion(person, dish.id, -0.25) },
                    onPlus = { onAdjustPortion(person, dish.id, 0.25) },
                    onTextChange = { onSetPortion(person, dish.id, it) },
                )
            }
        }
    }
}

@Composable
private fun PortionStepper(
    portion: Double,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onTextChange: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(formatPortion(portion)) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(portion, isFocused) {
        if (!isFocused && parseDecimalInput(text) != portion) {
            text = formatPortion(portion)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMinus, enabled = portion > 0.25) {
            Icon(Icons.Default.Remove, contentDescription = "Уменьшить")
        }
        OutlinedTextField(
            modifier = Modifier
                .width(96.dp)
                .onFocusChanged { focusState ->
                    val wasFocused = isFocused
                    isFocused = focusState.isFocused
                    if (wasFocused && !focusState.isFocused) {
                        onTextChange(text)
                    }
                },
            value = text,
            onValueChange = {
                text = it
                if (!it.endsWith(".") && !it.endsWith(",")) {
                    onTextChange(it)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        IconButton(onClick = onPlus) {
            Icon(Icons.Default.Add, contentDescription = "Увеличить")
        }
    }
}

@Composable
private fun ReportPanel(
    state: BillUiState,
    onResetBill: () -> Unit,
    onExportReport: () -> Unit,
) {
    SectionCard(
        title = "Отчет",
        icon = Icons.Default.Receipt,
        trailing = formatMoney(state.summary.overallTotal),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.summary.participants.isEmpty()) {
                EmptyState(icon = Icons.Default.Group, text = "Нет участников")
            } else {
                state.summary.participants.forEach { participant ->
                    ReportParticipantLine(participant)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = DarkSurface,
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryRow("Блюда", formatMoney(state.summary.dishesTotal), light = true)
                    SummaryRow("Общие расходы", formatMoney(state.summary.sharedTotal), light = true)
                    SummaryRow("Итого к оплате", formatMoney(state.summary.overallTotal), light = true, strong = true)
                }
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = onExportReport,
                enabled = state.summary.participantCount > 0 && !state.isExporting,
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (state.isExporting) "Готовлю PNG" else "Поделиться PNG")
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = onResetBill,
                enabled = state.snapshot.dishes.isNotEmpty() ||
                    state.snapshot.selectedPeople.isNotEmpty() ||
                    state.snapshot.costs.total > 0.0,
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Новый расчет")
            }
        }
    }
}

@Composable
private fun ReportParticipantLine(participant: ParticipantTotal) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SoftSurface, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Avatar(participant.name, compact = true)
            Column(modifier = Modifier.weight(1f)) {
                Text(participant.name, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${participant.dishes.size} позиций", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatMoney(participant.total), color = GreenSurface, fontWeight = FontWeight.Black)
        }

        participant.dishes.forEach { line ->
            SummaryRow(
                title = line.dish.name,
                value = "${formatMoney(line.dish.price)} x ${formatPortion(line.portion)}",
            )
        }

        if (participant.sharedShare > 0.0) {
            SummaryRow("Общие расходы", formatMoney(participant.sharedShare))
        }
    }
}

@Composable
private fun SummaryRow(
    title: String,
    value: String,
    light: Boolean = false,
    strong: Boolean = false,
) {
    val color = if (light) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = color.copy(alpha = if (strong) 1f else 0.76f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (strong) FontWeight.Black else FontWeight.Medium,
        )
        Text(
            text = value,
            color = if (light && strong) AccentGold else color,
            fontWeight = if (strong) FontWeight.Black else FontWeight.Bold,
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    trailing: String,
    content: @Composable () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, contentDescription = null, tint = GreenSurface)
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
                Text(trailing, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun EmptyState(icon: ImageVector, text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = SoftSurface,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Avatar(name: String, compact: Boolean = false) {
    Box(
        modifier = Modifier
            .size(if (compact) 32.dp else 42.dp)
            .clip(CircleShape)
            .background(GreenSurface),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials(name),
            color = Color.White,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
private fun StatusBadge(icon: ImageVector, text: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.1f),
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun BillSnapshot.isSelected(person: String, dishId: Long): Boolean {
    return portions[person]?.containsKey(dishId) == true
}

private fun BillSnapshot.portion(person: String, dishId: Long): Double {
    return portions[person]?.get(dishId) ?: 1.0
}

private val AppBackground = Color(0xFFF6F8FB)
private val DarkSurface = Color(0xFF13201F)
private val GreenSurface = Color(0xFF00796B)
private val SelectedSurface = Color(0xFFE3F4F1)
private val SoftSurface = Color(0xFFF8FAFC)
private val AccentGold = Color(0xFFF5B84B)
private val Coral = Color(0xFFE65F4D)
private val SuccessGreen = Color(0xFF00875A)
private val ErrorRed = Color(0xFFB3261E)
