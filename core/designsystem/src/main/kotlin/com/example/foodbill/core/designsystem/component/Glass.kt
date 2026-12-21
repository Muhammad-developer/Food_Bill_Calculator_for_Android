package com.example.foodbill.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.theme.FoodBillTheme

private const val GLOW_ALPHA = 0.35f
private const val AURORA_ALPHA = 0.22f
private const val AURORA_CYCLE_MILLIS = 12000

@Composable
fun Modifier.glass(shape: Shape, strong: Boolean = false, borderColor: Color? = null): Modifier {
    val colors = FoodBillTheme.colors
    return clip(shape)
        .background(if (strong) colors.glassStrong else colors.glass, shape)
        .border(1.dp, borderColor ?: colors.stroke, shape)
}

fun Modifier.glow(color: Color, shape: Shape, elevation: Dp = 24.dp): Modifier =
    shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = color.copy(alpha = GLOW_ALPHA),
        spotColor = color.copy(alpha = GLOW_ALPHA),
    )

@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = FoodBillTheme.colors
    val background = MaterialTheme.colorScheme.background
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(AURORA_CYCLE_MILLIS, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraDrift",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(background)
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(colors.accent.copy(alpha = AURORA_ALPHA), Color.Transparent),
                        center = Offset(size.width * (0.1f + 0.2f * drift), 0f),
                        radius = size.width * 0.9f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(colors.accentAlt.copy(alpha = AURORA_ALPHA), Color.Transparent),
                        center = Offset(size.width * (0.9f - 0.2f * drift), size.height * 0.18f),
                        radius = size.width,
                    ),
                )
            },
        content = content,
    )
}
