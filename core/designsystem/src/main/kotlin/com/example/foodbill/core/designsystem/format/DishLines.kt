package com.example.foodbill.core.designsystem.format

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import com.example.foodbill.core.designsystem.R
import com.example.foodbill.core.domain.format.DisplayFormat
import com.example.foodbill.core.domain.model.AssignedDish

fun AssignedDish.describe(resources: Resources): String = when {
    dish.isCountable -> resources.getString(
        R.string.designsystem_dish_portions,
        dish.name,
        DisplayFormat.quantity(portion.value),
        dish.quantity,
    )
    eaterCount > 1 -> resources.getString(R.string.designsystem_dish_shared, dish.name, eaterCount)
    else -> dish.name
}

@Composable
@ReadOnlyComposable
fun AssignedDish.describe(): String = describe(LocalContext.current.resources)
