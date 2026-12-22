package com.example.foodbill.feature.bill.tab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.EmptyState
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.motion.staggerIn
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.BillUiState
import com.example.foodbill.feature.bill.R
import com.example.foodbill.feature.bill.ReceiptScanUiState
import com.example.foodbill.feature.bill.component.DishRow
import com.example.foodbill.feature.bill.component.EditDishDialog
import com.example.foodbill.feature.bill.component.HeroPanel
import com.example.foodbill.feature.bill.component.QuickDishBar
import com.example.foodbill.feature.bill.component.QuickDishSection
import com.example.foodbill.feature.bill.component.ReceiptScanCard
import com.example.foodbill.feature.bill.component.ScanHeroCard
import com.example.foodbill.feature.bill.component.SharedCostsSection
import com.example.foodbill.feature.bill.component.SwipeToDelete
import com.example.foodbill.feature.bill.component.UndoBar
import kotlinx.coroutines.delay

private val FloatingBarSpace = 120.dp
private const val BAR_FADE_STOP = 0.35f
private const val BAR_FADE_ALPHA = 0.94f
private const val UNDO_MILLIS = 4000L

@Composable
internal fun DishesTab(
    state: BillUiState,
    onAction: (BillAction) -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingDishId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingRemoval by remember { mutableStateOf<Long?>(null) }
    val commitRemoval: () -> Unit = {
        pendingRemoval?.let { onAction(BillAction.RemoveDish(it)) }
        pendingRemoval = null
    }
    val latestCommit by rememberUpdatedState(commitRemoval)
    LaunchedEffect(pendingRemoval) {
        if (pendingRemoval != null) {
            delay(UNDO_MILLIS)
            latestCommit()
        }
    }
    DisposableEffect(Unit) { onDispose { latestCommit() } }
    val dishes = state.bill.dishes.filter { it.id != pendingRemoval }
    val isEmpty = dishes.isEmpty()
    val scanIdle = state.receiptScan == ReceiptScanUiState.Idle
    val onAdd: (String) -> Unit = { onAction(BillAction.AddDishes(it)) }

    Box(modifier = modifier.fillMaxSize()) {
        TabList(bottomPadding = if (isEmpty) 16.dp else FloatingBarSpace) {
            if (isEmpty && scanIdle) {
                item(key = "scan-hero") { ScanHeroCard(
                    onPickFromGallery = onPickFromGallery,
                    onTakePhoto = onTakePhoto,
                ) }
            } else {
                if (!isEmpty) item(key = "hero") { HeroPanel(state = state) }
                if (!scanIdle) {
                    item(key = "scanner") {
                        ReceiptScanCard(
                            state = state.receiptScan,
                            onAction = onAction,
                            onPickFromGallery = onPickFromGallery,
                            onTakePhoto = onTakePhoto,
                        )
                    }
                }
            }
            if (isEmpty) {
                item(key = "quick") { QuickDishSection(onAdd = onAdd, modifier = Modifier.padding(top = 8.dp)) }
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        text = stringResource(R.string.bill_dishes_empty),
                    )
                }
            }
            itemsIndexed(dishes, key = { _, dish -> "dish-${dish.id}" }) { index, dish ->
                SwipeToDelete(
                    onDelete = {
                        commitRemoval()
                        pendingRemoval = dish.id
                    },
                    modifier = Modifier
                        .animateItem(fadeInSpec = Motion.items, placementSpec = Motion.itemsOffset)
                        .staggerIn(index),
                ) {
                    DishRow(dish = dish, onEdit = { editingDishId = dish.id })
                }
            }
            if (!isEmpty) {
                item(key = "shared-costs") {
                    SharedCostsSection(
                        costs = state.bill.sharedCosts,
                        perParticipant = state.summary.sharedPerParticipant,
                        onAction = onAction,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        BAR_FADE_STOP to MaterialTheme.colorScheme.background.copy(alpha = BAR_FADE_ALPHA),
                        1f to MaterialTheme.colorScheme.background,
                    ),
                )
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val removedName = state.bill.dishes.firstOrNull { it.id == pendingRemoval }?.displayName
            UndoBar(
                text = removedName?.let { stringResource(R.string.bill_dish_removed, it) },
                onUndo = { pendingRemoval = null },
            )
            if (!isEmpty) QuickDishBar(onAdd = onAdd)
        }
    }

    dishes.firstOrNull { it.id == editingDishId }?.let { dish ->
        EditDishDialog(
            dish = dish,
            onConfirm = { name, price ->
                editingDishId = null
                onAction(BillAction.UpdateDish(dish.id, name, price))
            },
            onRemove = {
                editingDishId = null
                onAction(BillAction.RemoveDish(dish.id))
            },
            onDismiss = { editingDishId = null },
        )
    }
}
