package com.example.foodbill.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.foodbill.core.designsystem.motion.pressScale

@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return pressScale(interactionSource).clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        enabled = enabled,
        onClick = onClick,
    )
}
