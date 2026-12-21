package com.example.foodbill.feature.bill.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.glow
import com.example.foodbill.core.designsystem.motion.shimmer
import com.example.foodbill.core.designsystem.theme.FoodBillTheme

private const val SKELETON_ROWS = 4

@Composable
internal fun FoodBillToastHost(hostState: SnackbarHostState) {
    SnackbarHost(hostState) { data ->
        val colors = FoodBillTheme.colors
        val success = (data.visuals as? ToastVisuals)?.success ?: false
        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .glow(colors.accent, CircleShape, 16.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                .glass(CircleShape, strong = true)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .then(
                        if (success) {
                            Modifier.background(FoodBillTheme.brushes.aurora, CircleShape)
                        } else {
                            Modifier.background(colors.danger, CircleShape)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (success) Icons.Default.Check else Icons.Default.PriorityHigh,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(data.visuals.message, style = MaterialTheme.typography.labelMedium, color = colors.onHero)
        }
    }
}

internal class ToastVisuals(
    override val message: String,
    val success: Boolean,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = if (success) SnackbarDuration.Indefinite else SnackbarDuration.Short
}

@Composable
internal fun LoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBlock(height = 168.dp, shapeRadius = 24.dp)
        repeat(SKELETON_ROWS) { SkeletonBlock(height = 64.dp, shapeRadius = 20.dp) }
        SkeletonBlock(height = 20.dp, shapeRadius = 10.dp, widthFraction = 0.5f)
    }
}

@Composable
private fun SkeletonBlock(height: Dp, shapeRadius: Dp, widthFraction: Float = 1f) {
    val shape = RoundedCornerShape(shapeRadius)
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .glass(shape)
            .shimmer(),
    )
}
