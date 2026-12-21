package com.example.foodbill.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

object FoodBillFonts {
    val display: FontFamily = FontFamily.SansSerif
    val text: FontFamily = FontFamily.Default
}

private fun display(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = FoodBillFonts.display,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
)

private fun text(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = FoodBillFonts.text,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
)

internal val FoodBillTypography = Typography(
    displayLarge = display(44, 48, FontWeight.SemiBold, -0.02),
    displayMedium = display(36, 40, FontWeight.SemiBold, -0.02),
    displaySmall = display(28, 34, FontWeight.SemiBold, -0.01),
    headlineLarge = display(26, 32, FontWeight.Medium, -0.01),
    headlineMedium = display(22, 28, FontWeight.Medium, -0.01),
    headlineSmall = display(20, 26, FontWeight.SemiBold, -0.005),
    titleLarge = text(17, 24, FontWeight.SemiBold),
    titleMedium = display(16, 22, FontWeight.Medium, -0.005),
    titleSmall = display(13, 18, FontWeight.Medium),
    bodyLarge = text(15, 22, FontWeight.Normal),
    bodyMedium = text(15, 22, FontWeight.SemiBold),
    bodySmall = text(12, 16, FontWeight.Normal),
    labelLarge = text(15, 20, FontWeight.SemiBold),
    labelMedium = text(13, 18, FontWeight.Medium),
    labelSmall = text(11, 14, FontWeight.SemiBold, 0.08),
)
