package com.example.foodbill.core.designsystem.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

object Motion {
    const val FADE_MILLIS = 180
    const val PRESS_MILLIS = 100
    const val COPY_MORPH_MILLIS = 200
    const val SCRIM_MILLIS = 200
    const val ROW_HIGHLIGHT_MILLIS = 220
    const val EXPAND_MILLIS = 250
    const val RING_MILLIS = 300
    const val SHAKE_MILLIS = 300
    const val OPEN_MILLIS = 450
    const val TICKER_MILLIS = 600
    const val SHIMMER_MILLIS = 1200
    const val BEAM_MILLIS = 1400
    const val TOAST_VISIBLE_MILLIS = 2000L
    const val STAGGER_MILLIS = 60L
    const val TAB_SLIDE_DP = 12
    const val ITEM_SLIDE_DP = 24

    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    val tabs = spring<Float>(dampingRatio = 0.75f, stiffness = 380f)
    val tabsOffset = spring(dampingRatio = 0.75f, stiffness = 380f, visibilityThreshold = IntOffset.VisibilityThreshold)
    val tabsSize = spring(dampingRatio = 0.75f, stiffness = 380f, visibilityThreshold = IntSize.VisibilityThreshold)
    val items = spring<Float>(dampingRatio = 0.8f, stiffness = 400f)
    val itemsOffset = spring(dampingRatio = 0.8f, stiffness = 400f, visibilityThreshold = IntOffset.VisibilityThreshold)
    val pressRelease = spring<Float>(dampingRatio = 0.6f, stiffness = 800f)
    val bump = spring<Float>(dampingRatio = 0.5f, stiffness = 600f)
    val avatarBump = spring<Float>(dampingRatio = 0.5f, stiffness = 700f)
    val sheet = spring<Float>(dampingRatio = 0.85f, stiffness = 400f)

    val fade = tween<Float>(FADE_MILLIS)
    val press = tween<Float>(PRESS_MILLIS)
    val ring = tween<Float>(RING_MILLIS, easing = LinearOutSlowInEasing)
    val ticker = tween<IntOffset>(TICKER_MILLIS, easing = FastOutSlowInEasing)
    val tickerFade = tween<Float>(TICKER_MILLIS, easing = FastOutSlowInEasing)
    val open = tween<Float>(OPEN_MILLIS, easing = Emphasized)
    val expand = tween<IntSize>(EXPAND_MILLIS, easing = FastOutSlowInEasing)
}
