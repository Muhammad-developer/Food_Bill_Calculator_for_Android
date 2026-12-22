package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.GlassChip
import com.example.foodbill.core.designsystem.component.GlassIconButton
import com.example.foodbill.core.designsystem.component.GlassTextField
import com.example.foodbill.core.designsystem.component.SectionLabel
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.input.QuickDishParser
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.DishName
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.feature.bill.R

@Composable
internal fun QuickDishSection(onAdd: (String) -> Unit, modifier: Modifier = Modifier) {
    val entry = rememberQuickEntry()
    val submit = rememberSubmit(entry, onAdd)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(stringResource(R.string.bill_quick_input_label))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickField(entry, submit, Modifier.weight(1f))
            KeypadButton(onAdd)
        }
        Text(
            text = stringResource(R.string.bill_quick_input_hint),
            style = MaterialTheme.typography.bodySmall,
            color = FoodBillTheme.colors.muted,
        )
        DraftPreview(entry.drafts)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            stringArrayResource(R.array.bill_quick_suggestions).forEach { suggestion ->
                GlassChip(text = suggestion, onClick = { entry.insert(suggestion) })
            }
        }
    }
}

@Composable
internal fun QuickDishBar(onAdd: (String) -> Unit, modifier: Modifier = Modifier) {
    val entry = rememberQuickEntry()
    val submit = rememberSubmit(entry, onAdd)
    val shape = RoundedCornerShape(32.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .border(1.dp, FoodBillTheme.colors.stroke, shape)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DraftPreview(entry.drafts)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(onAdd)
            QuickField(entry, submit, Modifier.weight(1f))
            GlassIconButton(
                icon = Icons.Default.Add,
                contentDescription = stringResource(R.string.bill_dish_add),
                onClick = submit,
                enabled = entry.drafts.isNotEmpty(),
                size = 56.dp,
                highlighted = true,
            )
        }
    }
}

@Composable
private fun KeypadButton(onAdd: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    GlassIconButton(
        icon = Icons.Default.Dialpad,
        contentDescription = stringResource(R.string.bill_quick_keypad),
        onClick = { open = true },
        size = 56.dp,
    )
    if (open) QuickAddSheet(onAdd = onAdd, onDismiss = { open = false })
}

@Composable
private fun QuickField(entry: QuickEntry, onSubmit: () -> Unit, modifier: Modifier) {
    GlassTextField(
        value = entry.input,
        onValueChange = { entry.input = it },
        placeholder = stringResource(R.string.bill_quick_input_placeholder),
        modifier = modifier,
        leadingIcon = Icons.Default.Keyboard,
        singleLine = false,
        maxLines = MAX_INPUT_LINES,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
    )
}

@Composable
private fun DraftPreview(drafts: List<DishDraft>) {
    AnimatedVisibility(
        visible = drafts.isNotEmpty(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val total = drafts.fold(Money.Zero) { sum, draft -> sum + draft.price }
        val names = drafts.joinToString(", ") { DishName.compose(it.name, it.quantity) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glass(CircleShape, strong = true)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = names,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = FoodBillTheme.colors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.bill_quick_input_total, total.formatted()),
                style = MaterialTheme.typography.titleSmall,
                color = FoodBillTheme.colors.price,
            )
        }
    }
}

private const val MAX_INPUT_LINES = 4

@Stable
private class QuickEntry(inputState: MutableState<String>) {
    var input by inputState
    val drafts: List<DishDraft> by derivedStateOf { QuickDishParser.parse(input) }

    fun insert(name: String) {
        input = if (input.isBlank()) "$name " else "${input.trimEnd()}; $name "
    }
}

@Composable
private fun rememberQuickEntry(): QuickEntry {
    val inputState = rememberSaveable { mutableStateOf("") }
    return remember(inputState) { QuickEntry(inputState) }
}

@Composable
private fun rememberSubmit(entry: QuickEntry, onAdd: (String) -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return {
        if (entry.drafts.isNotEmpty()) {
            onAdd(entry.input)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            entry.input = ""
        }
    }
}
