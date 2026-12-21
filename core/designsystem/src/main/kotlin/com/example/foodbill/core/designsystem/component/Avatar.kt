package com.example.foodbill.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.format.DisplayFormat

enum class AvatarSize(val dimension: Dp) {
    Small(36.dp),
    Medium(44.dp),
    Large(52.dp),
}

@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.Medium,
    highlighted: Boolean = true,
) {
    val colors = FoodBillTheme.colors
    val base = modifier
        .size(size.dimension)
        .let { if (highlighted) it.glow(colors.accent, CircleShape, 12.dp) else it }
        .clip(CircleShape)
    Box(
        modifier = if (highlighted) {
            base.background(FoodBillTheme.brushes.aurora, CircleShape)
        } else {
            base.background(colors.glassStrong, CircleShape).border(1.dp, colors.stroke, CircleShape)
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = DisplayFormat.initials(name),
            color = if (highlighted) colors.onAccent else colors.muted,
            style = if (size == AvatarSize.Small) {
                MaterialTheme.typography.labelMedium
            } else {
                MaterialTheme.typography.titleSmall
            },
        )
    }
}
