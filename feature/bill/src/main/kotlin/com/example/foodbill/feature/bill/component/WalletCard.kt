package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.BouncyOutlinedButton
import com.example.foodbill.core.designsystem.component.ButtonIconLabel
import com.example.foodbill.core.designsystem.component.GlassIconButton
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.glow
import com.example.foodbill.core.designsystem.component.pressable
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.wallet.Wallet
import com.example.foodbill.feature.bill.R
import kotlinx.coroutines.delay

private val CardShape = RoundedCornerShape(24.dp)

@Composable
internal fun WalletCard(
    wallet: Wallet?,
    onSave: (String) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by rememberSaveable { mutableStateOf(false) }

    AnimatedContent(
        targetState = wallet,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = { fadeIn(Motion.fade) togetherWith fadeOut(Motion.fade) },
        label = "wallet",
    ) { current ->
        if (current == null) {
            BouncyOutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { editing = true }) {
                ButtonIconLabel(Icons.Default.Add, stringResource(R.string.bill_wallet_add))
            }
        } else {
            WalletRow(
                wallet = current,
                onCopy = { onCopy(current.number) },
                onEdit = { editing = true },
            )
        }
    }

    if (editing) {
        WalletSheet(
            wallet = wallet,
            onSave = {
                editing = false
                onSave(it)
            },
            onDismiss = { editing = false },
        )
    }
}

@Composable
internal fun WalletRow(
    wallet: Wallet,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
) {
    val colors = FoodBillTheme.colors
    var copies by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copies) {
        if (copies > 0) {
            copied = true
            delay(Motion.TOAST_VISIBLE_MILLIS)
            copied = false
        }
    }
    val border by animateColorAsState(
        targetValue = if (copied) colors.accent else colors.stroke,
        animationSpec = tween(Motion.COPY_MORPH_MILLIS + Motion.FADE_MILLIS),
        label = "walletBorder",
    )
    val copy = {
        copies++
        onCopy()
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(CardShape, borderColor = border)
            .let { base -> if (onEdit != null) base.pressable(onEdit) else base }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BankBadge(wallet.badge)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = wallet.title ?: stringResource(R.string.bill_wallet_title),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = wallet.formattedNumber,
                modifier = Modifier.pressable(copy),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onHero,
                maxLines = 1,
            )
        }
        AnimatedContent(
            targetState = copied,
            transitionSpec = {
                (scaleIn(tween(Motion.COPY_MORPH_MILLIS)) + fadeIn(tween(Motion.COPY_MORPH_MILLIS))) togetherWith
                    (scaleOut(tween(Motion.COPY_MORPH_MILLIS)) + fadeOut(tween(Motion.COPY_MORPH_MILLIS)))
            },
            label = "copyIcon",
        ) { done ->
            GlassIconButton(
                icon = if (done) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = stringResource(R.string.bill_wallet_copy),
                onClick = copy,
                highlighted = done,
            )
        }
    }
}

@Composable
internal fun BankBadge(label: String, modifier: Modifier = Modifier) {
    val colors = FoodBillTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(44.dp)
            .glow(colors.accentAlt, shape, 12.dp)
            .background(colors.accentAlt, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (label.isEmpty()) {
            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = colors.onHero)
        } else {
            Text(label, style = MaterialTheme.typography.titleSmall, color = colors.onHero)
        }
    }
}
