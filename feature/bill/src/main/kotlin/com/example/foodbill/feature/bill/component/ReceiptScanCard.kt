package com.example.foodbill.feature.bill.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodbill.core.designsystem.component.BouncyButton
import com.example.foodbill.core.designsystem.component.BouncyOutlinedButton
import com.example.foodbill.core.designsystem.component.ButtonIconLabel
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.glow
import com.example.foodbill.core.designsystem.format.formatted
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.motion.shakeOn
import com.example.foodbill.core.designsystem.motion.staggerIn
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.format.DisplayFormat
import com.example.foodbill.core.domain.model.ReceiptImport
import com.example.foodbill.core.domain.model.ReceiptItem
import com.example.foodbill.core.domain.model.ReceiptScanException
import com.example.foodbill.feature.bill.BillAction
import com.example.foodbill.feature.bill.R
import com.example.foodbill.feature.bill.ReceiptScanUiState
import com.example.foodbill.feature.bill.ScanError

private const val PREVIEW_ITEM_COUNT = 5
private const val PERCENT = 100f
private const val SLIDE_FRACTION = 6
private const val HERO_TINT_ALPHA = 0.3f
private const val BEAM_ALPHA = 0.9f

@Composable
internal fun ScanHeroCard(onPickFromGallery: () -> Unit, onTakePhoto: () -> Unit, modifier: Modifier = Modifier) {
    val colors = FoodBillTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glow(colors.accentAlt, shape, 32.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
            .background(
                Brush.verticalGradient(listOf(colors.accentAlt.copy(alpha = HERO_TINT_ALPHA), Color.Transparent)),
                shape,
            )
            .glass(shape, borderColor = colors.glassStrong)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .glow(colors.accent, RoundedCornerShape(18.dp), 16.dp)
                .background(FoodBillTheme.brushes.aurora, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.DocumentScanner, contentDescription = null, tint = colors.onAccent)
        }
        Text(
            text = stringResource(R.string.bill_scanner_title),
            style = MaterialTheme.typography.displayMedium,
            color = colors.onHero,
        )
        Text(
            text = stringResource(R.string.bill_scanner_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.muted,
        )
        SourceButtons(onPickFromGallery, onTakePhoto)
    }
}

@Composable
internal fun ReceiptScanCard(
    state: ReceiptScanUiState,
    onAction: (BillAction) -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val failure = (state as? ReceiptScanUiState.Failed)?.error
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shakeOn(failure)
            .glass(MaterialTheme.shapes.medium)
            .padding(16.dp),
    ) {
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = {
                (fadeIn(Motion.fade) + slideInVertically(Motion.itemsOffset) { it / SLIDE_FRACTION }) togetherWith
                    fadeOut(Motion.fade) using SizeTransform(clip = false)
            },
            label = "scan",
        ) { current ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (current) {
                    ReceiptScanUiState.Idle -> SourceButtons(onPickFromGallery, onTakePhoto)
                    is ReceiptScanUiState.Scanning -> ScanProgress(
                        current,
                        onCancel = { onAction(BillAction.CancelScan) },
                    )
                    is ReceiptScanUiState.Completed -> {
                        ScanResult(current.result)
                        ScanAgainButtons(onAction, onPickFromGallery, onTakePhoto)
                    }
                    is ReceiptScanUiState.Failed -> {
                        StatusLine(
                            text = stringResource(R.string.bill_scanner_failed_reason, current.error.message()),
                            tone = StatusTone.Error,
                        )
                        current.sourceName?.let { SourceName(it) }
                        Text(
                            text = stringResource(R.string.bill_scanner_tips),
                            style = MaterialTheme.typography.bodySmall,
                            color = FoodBillTheme.colors.muted,
                        )
                        ScanAgainButtons(onAction, onPickFromGallery, onTakePhoto)
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceButtons(onPickFromGallery: () -> Unit, onTakePhoto: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BouncyButton(modifier = Modifier.weight(1f), onClick = onTakePhoto) {
            ButtonIconLabel(Icons.Default.PhotoCamera, stringResource(R.string.bill_scanner_camera))
        }
        BouncyOutlinedButton(modifier = Modifier.weight(1f), onClick = onPickFromGallery) {
            ButtonIconLabel(Icons.Default.PhotoLibrary, stringResource(R.string.bill_scanner_gallery))
        }
    }
}

@Composable
private fun ScanAgainButtons(onAction: (BillAction) -> Unit, onPickFromGallery: () -> Unit, onTakePhoto: () -> Unit) {
    var choosingSource by rememberSaveable { mutableStateOf(false) }
    if (choosingSource) {
        SourceButtons(onPickFromGallery, onTakePhoto)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BouncyOutlinedButton(modifier = Modifier.weight(1f), onClick = { choosingSource = true }) {
                Text(stringResource(R.string.bill_scanner_again))
            }
            TextButton(modifier = Modifier.weight(1f), onClick = { onAction(BillAction.DismissScanResult) }) {
                Text(stringResource(R.string.bill_scanner_close))
            }
        }
    }
}

@Composable
private fun ScanProgress(state: ReceiptScanUiState.Scanning, onCancel: () -> Unit) {
    val colors = FoodBillTheme.colors
    val progress by animateFloatAsState(state.percent / PERCENT, Motion.ring, label = "progress")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .scannerBeam(colors.accent),
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(72.dp),
                color = colors.accent,
                trackColor = colors.glassStrong,
                strokeWidth = 6.dp,
                strokeCap = StrokeCap.Round,
            )
            Text(
                text = stringResource(R.string.bill_scanner_percent, state.percent),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onHero,
            )
        }
    }
    state.sourceName?.let { SourceName(it) }
    StatusLine(
        text = if (state.percent == 0) {
            stringResource(R.string.bill_scanner_preparing)
        } else {
            stringResource(R.string.bill_scanner_recognizing, state.percent)
        },
    )
    BouncyOutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = onCancel) {
        Text(stringResource(R.string.bill_scanner_cancel))
    }
}

@Composable
private fun Modifier.scannerBeam(color: Color): Modifier {
    val transition = rememberInfiniteTransition(label = "beam")
    val position by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.BEAM_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beamPosition",
    )
    return drawWithContent {
        drawContent()
        val y = size.height * position
        val glow = 24.dp.toPx()
        drawRect(
            Brush.verticalGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = 0.25f), Color.Transparent),
                startY = y - glow,
                endY = y + glow,
            ),
        )
        drawLine(
            color = color.copy(alpha = BEAM_ALPHA),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 2.dp.toPx(),
        )
    }
}

@Composable
private fun ScanResult(result: ReceiptImport) {
    SourceName(result.sourceName)
    if (result.items.isEmpty()) {
        StatusLine(stringResource(R.string.bill_scanner_nothing_found), tone = StatusTone.Error)
    } else {
        val matches = result.receiptTotal == result.itemsTotal + result.serviceCharge
        StatusLine(
            text = stringResource(R.string.bill_scanner_added, result.items.size),
            tone = if (matches) StatusTone.Ok else StatusTone.Warning,
        )
        TotalCheck(result)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            result.items.take(PREVIEW_ITEM_COUNT).forEachIndexed { index, item ->
                ReceiptItemRow(item, Modifier.staggerIn(index))
            }
        }
    }
    RecognizedText(result.rawText)
}

@Composable
private fun TotalCheck(result: ReceiptImport) {
    val receiptTotal = result.receiptTotal
    if (receiptTotal == null) {
        StatusLine(stringResource(R.string.bill_scanner_total_missing), tone = StatusTone.Warning)
        return
    }
    val itemsTotal = result.itemsTotal + result.serviceCharge
    if (itemsTotal == receiptTotal) {
        StatusLine(stringResource(R.string.bill_scanner_total_matches, receiptTotal.formatted()))
    } else {
        val difference = if (receiptTotal > itemsTotal) receiptTotal - itemsTotal else itemsTotal - receiptTotal
        StatusLine(
            text = stringResource(
                R.string.bill_scanner_total_mismatch,
                itemsTotal.formatted(),
                receiptTotal.formatted(),
                difference.formatted(),
            ),
            tone = StatusTone.Warning,
        )
    }
}

@Composable
private fun ReceiptItemRow(item: ReceiptItem, modifier: Modifier = Modifier) {
    val colors = FoodBillTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onHero,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(
                R.string.bill_price_times_quantity,
                item.price.toDecimalString(),
                DisplayFormat.quantity(item.quantity),
            ),
            style = MaterialTheme.typography.titleSmall,
            color = colors.price,
        )
    }
}

@Composable
private fun RecognizedText(text: String) {
    if (text.isBlank()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = FoodBillTheme.colors

    TextButton(onClick = { expanded = !expanded }) {
        Text(stringResource(if (expanded) R.string.bill_scanner_hide_text else R.string.bill_scanner_show_text))
    }
    if (expanded) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(14.dp))
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            color = colors.muted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun SourceName(name: String) {
    Text(
        text = name,
        style = MaterialTheme.typography.bodySmall,
        color = FoodBillTheme.colors.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private enum class StatusTone { Ok, Warning, Error }

@Composable
private fun StatusLine(text: String, tone: StatusTone = StatusTone.Ok) {
    val colors = FoodBillTheme.colors
    val tint = when (tone) {
        StatusTone.Ok -> colors.success
        StatusTone.Warning -> colors.price
        StatusTone.Error -> colors.danger
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = when (tone) {
                StatusTone.Ok -> Icons.Default.TaskAlt
                StatusTone.Warning -> Icons.Default.WarningAmber
                StatusTone.Error -> Icons.Default.ErrorOutline
            },
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (tone == StatusTone.Ok) colors.onHero else tint,
        )
    }
}

@Composable
private fun ScanError.message(): String = when (this) {
    is ScanError.Recognition -> when (reason) {
        ReceiptScanException.Reason.UnreadableImage -> stringResource(R.string.bill_scanner_error_image)
        ReceiptScanException.Reason.ModelUnavailable -> stringResource(R.string.bill_scanner_error_model)
        ReceiptScanException.Reason.EmptyText -> stringResource(R.string.bill_scanner_error_empty)
    }
    ScanError.Timeout -> stringResource(R.string.bill_scanner_error_timeout)
    ScanError.Unexpected -> stringResource(R.string.bill_scanner_error_unexpected)
}
