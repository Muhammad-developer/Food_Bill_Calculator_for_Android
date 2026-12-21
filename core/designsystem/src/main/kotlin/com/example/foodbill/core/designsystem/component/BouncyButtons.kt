package com.example.foodbill.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.motion.pressScale
import com.example.foodbill.core.designsystem.theme.FoodBillTheme

private const val DISABLED_ALPHA = 0.4f
private val ButtonHeight = 52.dp

@Composable
fun BouncyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = FoodBillTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = ButtonHeight)
            .pressScale(interactionSource)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .let { if (enabled) it.glow(colors.accent, CircleShape, 20.dp) else it }
            .background(FoodBillTheme.brushes.aurora, CircleShape),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = colors.onAccent,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = colors.onAccent,
        ),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
    ) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
    }
}

@Composable
fun BouncyOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = FoodBillTheme.colors.onHero,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = ButtonHeight)
            .pressScale(interactionSource)
            .glass(CircleShape, strong = true),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = contentColor.copy(alpha = DISABLED_ALPHA),
        ),
        interactionSource = interactionSource,
    ) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
    }
}

@Composable
fun AccentTextButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = ButtonHeight), enabled = enabled) {
        ButtonIconLabel(icon, text)
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    highlighted: Boolean = false,
) {
    val colors = FoodBillTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val base = modifier
        .size(size)
        .alpha(if (enabled) 1f else DISABLED_ALPHA)
        .pressScale(interactionSource)
    Box(
        modifier = (
            if (highlighted) {
                base.glow(colors.accent, CircleShape, 16.dp).background(FoodBillTheme.brushes.aurora, CircleShape)
            } else {
                base.glass(CircleShape, strong = true)
            }
            ).clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = false),
            enabled = enabled,
            onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (highlighted) colors.onAccent else colors.onHero,
            modifier = Modifier.size(size * 0.45f),
        )
    }
}

@Composable
fun ButtonText(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge)
}
