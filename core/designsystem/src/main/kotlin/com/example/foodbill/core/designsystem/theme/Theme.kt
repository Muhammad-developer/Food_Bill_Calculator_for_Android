package com.example.foodbill.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val FoodBillColorScheme = darkColorScheme(
    primary = Palette.Accent,
    onPrimary = Palette.OnAccent,
    primaryContainer = Palette.AccentContainer,
    onPrimaryContainer = Palette.Accent,
    secondary = Palette.Violet,
    onSecondary = Palette.Text,
    secondaryContainer = Palette.VioletContainer,
    onSecondaryContainer = Palette.VioletLight,
    tertiary = Palette.Money,
    onTertiary = Palette.OnAccent,
    background = Palette.Background,
    onBackground = Palette.Text,
    surface = Palette.Surface,
    onSurface = Palette.Text,
    surfaceVariant = Palette.SurfaceHighest,
    onSurfaceVariant = Palette.TextMuted,
    surfaceContainerLowest = Palette.SurfaceLowest,
    surfaceContainerLow = Palette.SurfaceLow,
    surfaceContainer = Palette.SurfaceMid,
    surfaceContainerHigh = Palette.SurfaceHigh,
    surfaceContainerHighest = Palette.SurfaceHighest,
    inverseSurface = Palette.Text,
    inverseOnSurface = Palette.Background,
    inversePrimary = Palette.AccentContainer,
    outline = Palette.Outline,
    outlineVariant = Palette.OutlineVariant,
    error = Palette.Danger,
    onError = Palette.Background,
    errorContainer = Palette.DangerContainer,
    onErrorContainer = Palette.OnDangerContainer,
    scrim = Palette.SurfaceLowest,
)

private val FoodBillShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FoodBillTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalFoodBillColors provides DefaultFoodBillColors,
        LocalFoodBillBrushes provides DefaultFoodBillBrushes,
    ) {
        MaterialTheme(
            colorScheme = FoodBillColorScheme,
            typography = FoodBillTypography,
            shapes = FoodBillShapes,
        ) {
            CompositionLocalProvider(LocalContentColor provides Palette.Text, content = content)
        }
    }
}

object FoodBillTheme {
    val colors: FoodBillColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFoodBillColors.current

    val brushes: FoodBillBrushes
        @Composable
        @ReadOnlyComposable
        get() = LocalFoodBillBrushes.current
}
