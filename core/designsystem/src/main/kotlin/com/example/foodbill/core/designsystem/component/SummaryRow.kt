package com.example.foodbill.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.example.foodbill.core.designsystem.theme.FoodBillTheme

@Composable
fun SummaryRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    valueColor: Color = LocalContentColor.current,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = if (emphasized) LocalContentColor.current else FoodBillTheme.colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = if (emphasized) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelMedium,
        )
        Text(
            text = value,
            color = valueColor,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
        )
    }
}
