package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.feature.bill.R
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val DELETE_THRESHOLD = 0.4f

@Composable
internal fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val offset = remember { Animatable(0f) }
    val width = remember { WidthHolder() }
    val progress = if (width.value > 0) (-offset.value / (width.value * DELETE_THRESHOLD)).coerceIn(0f, 1f) else 0f
    val shape = RoundedCornerShape(20.dp)

    Box(modifier = modifier.onSizeChanged { width.value = it.width.toFloat() }) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .alpha(progress)
                .background(MaterialTheme.colorScheme.errorContainer, shape)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = FoodBillTheme.colors.danger)
            Text(
                text = stringResource(R.string.bill_dish_remove),
                style = MaterialTheme.typography.labelLarge,
                color = FoodBillTheme.colors.danger,
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch { offset.snapTo((offset.value + delta).coerceIn(-width.value, 0f)) }
                    },
                    onDragStopped = {
                        if (-offset.value >= width.value * DELETE_THRESHOLD) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            offset.animateTo(-width.value, Motion.items)
                            onDelete()
                        } else {
                            offset.animateTo(0f, Motion.items)
                        }
                    },
                ),
        ) {
            content()
        }
    }
}

private class WidthHolder(var value: Float = 0f)

@Composable
internal fun UndoBar(text: String?, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val visibleText = remember { TextHolder() }
    if (text != null) visibleText.value = text
    AnimatedVisibility(
        visible = text != null,
        modifier = modifier,
        enter = fadeIn(Motion.fade) + slideInVertically(Motion.itemsOffset) { it },
        exit = fadeOut(Motion.fade) + slideOutVertically(Motion.itemsOffset) { it },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                .glass(CircleShape, strong = true)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = visibleText.value,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = FoodBillTheme.colors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onUndo) { Text(stringResource(R.string.bill_dish_undo)) }
        }
    }
}

private class TextHolder(var value: String = "")
