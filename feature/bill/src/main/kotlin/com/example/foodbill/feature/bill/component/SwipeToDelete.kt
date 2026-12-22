package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.feature.bill.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val DELETE_THRESHOLD = 0.4f
private const val MIN_BACKGROUND_ALPHA = 0.55f
private val FlingVelocity = 700.dp

@Composable
internal fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val currentOnDelete by rememberUpdatedState(onDelete)
    val flingVelocity = with(LocalDensity.current) { FlingVelocity.toPx() }
    var offset by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val threshold = width * DELETE_THRESHOLD
    val armed = width > 0f && -offset >= threshold
    val shape = RoundedCornerShape(20.dp)

    LaunchedEffect(armed) {
        if (armed) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Box(modifier = modifier.onSizeChanged { width = it.width.toFloat() }) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    if (offset < 0f) {
                        clipRect(left = size.width + offset) { this@drawWithContent.drawContent() }
                    }
                }
                .alpha(if (armed) 1f else MIN_BACKGROUND_ALPHA)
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
                .offset { IntOffset(offset.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        offset = (offset + delta).coerceIn(-width, 0f)
                    },
                    onDragStarted = { settleJob?.cancel() },
                    onDragStopped = { velocity ->
                        val delete = width > 0f && (-offset >= width * DELETE_THRESHOLD || velocity < -flingVelocity)
                        val target = if (delete) -width else 0f
                        settleJob?.cancel()
                        settleJob = scope.launch {
                            animate(
                                initialValue = offset,
                                targetValue = target,
                                initialVelocity = velocity,
                                animationSpec = Motion.items,
                            ) { value, _ -> offset = value }
                            if (delete) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnDelete()
                            }
                        }
                    },
                ),
        ) {
            content()
        }
    }
}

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
