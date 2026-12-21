package com.example.foodbill.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.domain.model.Money

@Composable
fun AnimatedMoneyText(
    money: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
    brush: Brush? = null,
    fontWeight: FontWeight? = null,
    withCurrency: Boolean = true,
) {
    val text = if (withCurrency) money.formatted() else money.toDecimalString()
    val textStyle = style
        .merge(TextStyle(fontWeight = fontWeight ?: style.fontWeight))
        .let { if (brush != null) it.merge(TextStyle(brush = brush)) else it.merge(TextStyle(color = color)) }
    val previous = remember { MoneyHolder(money) }
    val goingUp = money >= previous.value
    SideEffect { previous.value = money }

    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        text.forEachIndexed { index, char ->
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val direction = if (goingUp) 1 else -1
                        (slideInVertically(Motion.ticker) { direction * it } + fadeIn(Motion.tickerFade)) togetherWith
                            (slideOutVertically(Motion.ticker) { -direction * it } + fadeOut(Motion.tickerFade)) using
                            SizeTransform(clip = true)
                    },
                    label = "digit",
                ) { digit ->
                    Text(text = digit.toString(), style = textStyle, maxLines = 1)
                }
            }
        }
    }
}

private class MoneyHolder(var value: Money)
