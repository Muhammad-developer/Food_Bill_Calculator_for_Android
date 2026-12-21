package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.BouncyButton
import com.example.foodbill.core.designsystem.component.ButtonIconLabel
import com.example.foodbill.core.designsystem.component.GlassChip
import com.example.foodbill.core.designsystem.component.GlassTextField
import com.example.foodbill.core.designsystem.component.SectionLabel
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.pressable
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.input.AmountKeypad
import com.example.foodbill.core.domain.input.QuickDishParser
import com.example.foodbill.feature.bill.R

private val KeyShape = RoundedCornerShape(18.dp)
private const val BACKSPACE = "back"
private val KeyHeight = 54.dp
private val keypadRows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf(AmountKeypad.DOT.toString(), "0", BACKSPACE),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickAddSheet(onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    val line = "${name.trim()} ${amount.trimEnd(AmountKeypad.TIMES)}".trim()
    val draft = QuickDishParser.parse(line).singleOrNull()
    val press: (String) -> Unit = { key ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        amount = if (key == BACKSPACE) AmountKeypad.erase(amount) else AmountKeypad.type(amount, key.single())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel(stringResource(R.string.bill_quick_input_label))
            GlassTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = stringResource(R.string.bill_dish_name),
                leadingIcon = Icons.Default.Restaurant,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                stringArrayResource(R.array.bill_quick_suggestions).forEach { suggestion ->
                    GlassChip(text = suggestion, onClick = { name = suggestion })
                }
            }
            AmountDisplay(amount = amount, total = draft?.price?.toDecimalString())
            Keypad(onKey = press)
            BouncyButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = draft != null,
                onClick = {
                    onAdd(line)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    name = ""
                    amount = ""
                },
            ) {
                ButtonIconLabel(Icons.Default.Add, stringResource(R.string.bill_dish_add))
            }
        }
    }
}

@Composable
private fun AmountDisplay(amount: String, total: String?) {
    val colors = FoodBillTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp), strong = true)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = amount.ifEmpty { stringResource(R.string.bill_quick_amount_placeholder) },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium,
            color = if (amount.isEmpty()) colors.muted else colors.onHero,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        AnimatedContent(
            targetState = total,
            transitionSpec = { fadeIn(Motion.fade) togetherWith fadeOut(Motion.fade) },
            label = "quickTotal",
        ) { value ->
            if (value != null) {
                Text(
                    text = stringResource(R.string.bill_quick_input_total, value),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.price,
                )
            }
        }
    }
}

@Composable
private fun Keypad(onKey: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keypadRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    if (key == BACKSPACE) {
                        BackspaceKey(onClick = { onKey(key) })
                    } else {
                        Key(label = key, accent = key == AmountKeypad.DOT.toString(), onClick = { onKey(key) })
                    }
                }
            }
        }
        Row {
            Key(
                label = stringResource(R.string.bill_quick_times),
                accent = true,
                onClick = { onKey(AmountKeypad.TIMES.toString()) },
            )
        }
    }
}

@Composable
private fun RowScope.Key(label: String, onClick: () -> Unit, accent: Boolean = false) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(KeyHeight)
            .glass(KeyShape, strong = accent)
            .pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall,
            color = if (accent) FoodBillTheme.colors.accent else FoodBillTheme.colors.onHero,
        )
    }
}

@Composable
private fun RowScope.BackspaceKey(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(KeyHeight)
            .glass(KeyShape)
            .pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Backspace,
            contentDescription = stringResource(R.string.bill_quick_backspace),
            tint = FoodBillTheme.colors.onHero,
        )
    }
}
