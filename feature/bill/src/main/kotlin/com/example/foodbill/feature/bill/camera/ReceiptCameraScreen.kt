package com.example.foodbill.feature.bill.camera

import androidx.activity.compose.BackHandler
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foodbill.core.designsystem.component.GlassIconButton
import com.example.foodbill.core.designsystem.component.glass
import com.example.foodbill.core.designsystem.component.glow
import com.example.foodbill.core.designsystem.component.pressable
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.feature.bill.R
import com.example.foodbill.feature.bill.ReceiptPhotoFiles
import kotlinx.coroutines.launch

private const val RECEIPT_ASPECT = 0.62f
private const val FLASH_ALPHA = 0.8f
private const val CORNER_FRACTION = 0.12f
private const val BEAM_GLOW_ALPHA = 0.3f

@Composable
internal fun ReceiptCameraScreen(
    onCaptured: (ContentUri) -> Unit,
    onPickFromGallery: () -> Unit,
    onClose: () -> Unit,
    onError: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val camera = remember { ReceiptCamera(context) }
    var progress by remember { mutableFloatStateOf(0f) }
    var tooDark by remember { mutableStateOf(false) }
    var autoCapture by remember { mutableStateOf(true) }
    var torch by remember { mutableStateOf(false) }
    var capturing by remember { mutableStateOf(false) }
    val flash = remember { Animatable(0f) }

    val capture: () -> Unit = {
        if (!capturing) {
            capturing = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                flash.snapTo(FLASH_ALPHA)
                flash.animateTo(0f, tween(Motion.OPEN_MILLIS))
            }
            val file = ReceiptPhotoFiles.createFile(context)
            camera.capture(
                file = file,
                onSaved = { onCaptured(ContentUri(ReceiptPhotoFiles.uriFor(context, file).toString())) },
                onError = {
                    capturing = false
                    camera.resetSteadiness()
                    onError()
                },
            )
        }
    }

    DisposableEffect(camera) { onDispose { camera.release() } }
    LaunchedEffect(torch) { camera.setTorch(torch) }
    LaunchedEffect(autoCapture, progress >= 1f) {
        if (autoCapture && progress >= 1f) capture()
    }
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PreviewView(viewContext).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    camera.bind(
                        lifecycleOwner = lifecycleOwner,
                        previewView = this,
                        onReadiness = { readiness ->
                            progress = readiness.progress
                            tooDark = readiness.tooDark
                        },
                        onError = onError,
                    )
                }
            },
        )
        ScanFrame(
            progress = progress,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.74f)
                .aspectRatio(RECEIPT_ASPECT),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassIconButton(Icons.Default.Close, stringResource(R.string.bill_camera_close), onClick = onClose)
                Spacer(Modifier.weight(1f))
                AutoChip(enabled = autoCapture, onClick = { autoCapture = !autoCapture })
                GlassIconButton(
                    icon = if (torch) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = stringResource(R.string.bill_camera_torch),
                    onClick = { torch = !torch },
                    highlighted = torch,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(
                    when {
                        tooDark -> R.string.bill_camera_hint_dark
                        autoCapture -> R.string.bill_camera_hint_auto
                        else -> R.string.bill_camera_hint_manual
                    },
                ),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .glass(CircleShape, strong = true)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelMedium,
                color = FoodBillTheme.colors.onHero,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassIconButton(
                    icon = Icons.Default.PhotoLibrary,
                    contentDescription = stringResource(R.string.bill_scanner_gallery),
                    onClick = onPickFromGallery,
                    size = 52.dp,
                )
                ShutterButton(progress = if (autoCapture) progress else 0f, enabled = !capturing, onClick = capture)
                Spacer(Modifier.size(52.dp))
            }
        }
        if (flash.value > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flash.value)),
            )
        }
    }
}

@Composable
private fun AutoChip(enabled: Boolean, onClick: () -> Unit) {
    val colors = FoodBillTheme.colors
    Row(
        modifier = Modifier
            .then(
                if (enabled) {
                    Modifier.background(FoodBillTheme.brushes.aurora, CircleShape)
                } else {
                    Modifier.glass(CircleShape, strong = true)
                },
            )
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            Icons.Default.Bolt,
            contentDescription = null,
            tint = if (enabled) colors.onAccent else colors.onHero,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.bill_camera_auto),
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) colors.onAccent else colors.onHero,
        )
    }
}

@Composable
private fun ShutterButton(progress: Float, enabled: Boolean, onClick: () -> Unit) {
    val colors = FoodBillTheme.colors
    val ring by animateFloatAsState(progress, Motion.ring, label = "shutterRing")
    Box(
        modifier = Modifier
            .size(84.dp)
            .pressable(onClick, enabled),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.3f), style = Stroke(stroke))
            drawArc(
                brush = Brush.sweepGradient(listOf(colors.accent, colors.accentAlt, colors.accent)),
                startAngle = -90f,
                sweepAngle = 360f * ring,
                useCenter = false,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Box(
            Modifier
                .size(64.dp)
                .glow(colors.accent, CircleShape, 16.dp)
                .background(Color.White, CircleShape)
                .border(2.dp, colors.accent.copy(alpha = ring), CircleShape),
        )
    }
}

@Composable
private fun ScanFrame(progress: Float, modifier: Modifier = Modifier) {
    val colors = FoodBillTheme.colors
    val transition = rememberInfiniteTransition(label = "cameraBeam")
    val beam by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.BEAM_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cameraBeamPosition",
    )
    val frameColor = if (progress > 0f) colors.accent else Color.White
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx()
            val corner = size.minDimension * CORNER_FRACTION
            val radius = CornerRadius(24.dp.toPx())
            drawRoundRect(color = Color.White.copy(alpha = 0.12f), cornerRadius = radius, style = Stroke(1.dp.toPx()))
            listOf(
                Offset(0f, 0f) to Offset(1f, 1f),
                Offset(size.width, 0f) to Offset(-1f, 1f),
                Offset(0f, size.height) to Offset(1f, -1f),
                Offset(size.width, size.height) to Offset(-1f, -1f),
            ).forEach { (origin, direction) ->
                drawLine(frameColor, origin, origin + Offset(direction.x * corner, 0f), stroke, StrokeCap.Round)
                drawLine(frameColor, origin, origin + Offset(0f, direction.y * corner), stroke, StrokeCap.Round)
            }
            val y = size.height * beam
            val glow = 28.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, colors.accent.copy(alpha = BEAM_GLOW_ALPHA), Color.Transparent),
                    startY = y - glow,
                    endY = y + glow,
                ),
                topLeft = Offset(0f, y - glow),
                size = Size(size.width, glow * 2),
            )
            drawLine(colors.accent, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
        }
        AnimatedVisibility(
            visible = progress > 0f,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                Modifier
                    .padding(bottom = 12.dp)
                    .size(width = 120.dp, height = 4.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(FoodBillTheme.brushes.aurora, CircleShape),
                )
            }
        }
    }
}
