package com.example.foodbill.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.theme.FoodBillTheme

@Composable
fun CountBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier
            .glass(CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = FoodBillTheme.colors.onHero,
    )
}

@Composable
fun GlassChip(text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val base = modifier.glass(CircleShape, strong = true)
    Text(
        text = text,
        modifier = (if (onClick != null) base.pressable(onClick) else base)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = FoodBillTheme.colors.onHero,
    )
}
