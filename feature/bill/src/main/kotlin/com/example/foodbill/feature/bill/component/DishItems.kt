package com.example.foodbill.feature.bill.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.GlassTextField
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.pressable
import com.example.foodbill.core.designsystem.format.toInputText
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.DecimalInput
import com.example.foodbill.core.domain.model.Dish
import com.example.foodbill.feature.bill.R

private val countSuffix = Regex("""\s*×\s*(\d+)$""")
private val RowShape = RoundedCornerShape(20.dp)

@Composable
internal fun DishRow(
    dish: Dish,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodBillTheme.colors
    val count = countSuffix.find(dish.name)?.groupValues?.get(1) ?: "1"
    val title = dish.name.replace(countSuffix, "")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(RowShape)
            .pressable(onEdit)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.bill_dish_count, count),
                style = MaterialTheme.typography.titleSmall,
                color = colors.accent,
            )
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onHero,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(text = dish.price.toDecimalString(), style = MaterialTheme.typography.titleMedium, color = colors.price)
    }
}

@Composable
internal fun EditDishDialog(
    dish: Dish,
    onConfirm: (name: String, price: String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(dish.id) { mutableStateOf(dish.name) }
    var price by rememberSaveable(dish.id) { mutableStateOf(dish.price.toInputText()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        title = { Text(stringResource(R.string.bill_dish_edit), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = stringResource(R.string.bill_dish_name),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                GlassTextField(
                    value = price,
                    onValueChange = { price = it },
                    placeholder = stringResource(R.string.bill_dish_price),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, price) }, enabled = isValidDish(name, price)) {
                Text(stringResource(R.string.bill_save))
            }
        },
        dismissButton = {
            Row(modifier = Modifier.padding(end = 4.dp)) {
                TextButton(onClick = onRemove) {
                    Text(stringResource(R.string.bill_dish_remove), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.bill_cancel)) }
            }
        },
    )
}

private fun isValidDish(name: String, price: String): Boolean =
    name.isNotBlank() && (DecimalInput.parse(price) ?: 0.0) > 0.0
