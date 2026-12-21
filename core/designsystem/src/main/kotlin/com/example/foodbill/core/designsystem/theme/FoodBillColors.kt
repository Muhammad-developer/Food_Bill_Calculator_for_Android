package com.example.foodbill.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class FoodBillColors(
    val hero: Color,
    val onHero: Color,
    val accent: Color,
    val accentAlt: Color,
    val price: Color,
    val success: Color,
    val muted: Color,
    val glass: Color,
    val glassStrong: Color,
    val stroke: Color,
    val onAccent: Color,
    val danger: Color,
    val participants: List<Color>,
) {
    fun participant(index: Int): Color = participants[Math.floorMod(index, participants.size)]
}

@Immutable
data class FoodBillBrushes(
    val gold: Brush,
    val aurora: Brush,
    val auroraSoft: Brush,
)

private const val SOFT_ALPHA = 0.18f

internal val DefaultFoodBillColors = FoodBillColors(
    hero = Palette.HeroSurface,
    onHero = Palette.Text,
    accent = Palette.Accent,
    accentAlt = Palette.Violet,
    price = Palette.Money,
    success = Palette.Accent,
    muted = Palette.TextMuted,
    glass = Palette.Glass,
    glassStrong = Palette.GlassStrong,
    stroke = Palette.Stroke,
    onAccent = Palette.OnAccent,
    danger = Palette.Danger,
    participants = listOf(
        Palette.Accent,
        Palette.Violet,
        Palette.Money,
        Palette.Slate,
        Palette.Coral,
        Palette.Sky,
        Palette.Rose,
    ),
)

internal val DefaultFoodBillBrushes = FoodBillBrushes(
    gold = Brush.linearGradient(listOf(Palette.MoneyLight, Palette.Money, Palette.MoneyDeep)),
    aurora = Brush.horizontalGradient(listOf(Palette.Accent, Palette.Violet)),
    auroraSoft = Brush.horizontalGradient(
        listOf(Palette.Accent.copy(alpha = SOFT_ALPHA), Palette.Violet.copy(alpha = SOFT_ALPHA)),
    ),
)

internal val LocalFoodBillColors = staticCompositionLocalOf { DefaultFoodBillColors }
internal val LocalFoodBillBrushes = staticCompositionLocalOf { DefaultFoodBillBrushes }
