package com.example.foodbill.core.designsystem.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.example.foodbill.core.designsystem.R
import com.example.foodbill.core.domain.format.DisplayFormat
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.Portion
import java.math.BigDecimal

private const val MONEY_SCALE = 2

@Composable
@ReadOnlyComposable
fun Money.formatted(): String = stringResource(R.string.designsystem_money_amount, toDecimalString())

fun Money.toInputText(): String =
    if (minorUnits == 0L) "" else BigDecimal.valueOf(minorUnits, MONEY_SCALE).stripTrailingZeros().toPlainString()

fun Portion.formatted(): String = DisplayFormat.quantity(value)
