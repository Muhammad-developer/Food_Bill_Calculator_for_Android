package com.example.foodbill.core.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val MAX_STAGGERED_ITEMS = 8
private const val BUMP_SCALE = 1.08f
private const val SHAKE_DP = 6f
private const val SHIMMER_ALPHA = 0.08f

@Composable
fun Modifier.staggerIn(index: Int): Modifier {
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            delay(index.coerceIn(0, MAX_STAGGERED_ITEMS) * Motion.STAGGER_MILLIS)
            progress.animateTo(1f, Motion.items)
            shown = true
        }
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * Motion.ITEM_SLIDE_DP.dp.toPx()
    }
}

@Composable
fun Modifier.bumpOn(key: Any?): Modifier {
    val scale = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(key) }
    LaunchedEffect(key) {
        if (previous != key) {
            previous = key
            scale.animateTo(BUMP_SCALE, Motion.bump)
            scale.animateTo(1f, Motion.bump)
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
fun Modifier.shakeOn(key: Any?): Modifier {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(key) {
        if (key != null) {
            offset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = Motion.SHAKE_MILLIS
                    val step = Motion.SHAKE_MILLIS / 6
                    SHAKE_DP at step
                    -SHAKE_DP at step * 2
                    SHAKE_DP at step * 3
                    -SHAKE_DP at step * 4
                    SHAKE_DP at step * 5
                },
            )
        }
    }
    return graphicsLayer { translationX = offset.value.dp.toPx() }
}

@Composable
fun Modifier.shimmer(): Modifier {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val position by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(Motion.SHIMMER_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerPosition",
    )
    return drawWithContent {
        drawContent()
        val x = size.width * position
        drawRect(
            Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = SHIMMER_ALPHA), Color.Transparent),
                start = Offset(x - size.width / 2, 0f),
                end = Offset(x + size.width / 2, size.height),
            ),
        )
    }
}
