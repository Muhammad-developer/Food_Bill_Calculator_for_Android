package com.example.foodbill.feature.bill

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.foodbill.core.designsystem.component.AuroraBackground
import com.example.foodbill.core.designsystem.component.GlassIconButton
import com.example.foodbill.core.designsystem.component.SectionLabel
import com.example.foodbill.core.designsystem.motion.Motion
import com.example.foodbill.core.designsystem.theme.FoodBillTheme
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.feature.bill.camera.ReceiptCameraScreen
import com.example.foodbill.feature.bill.component.FloatingTabBar
import com.example.foodbill.feature.bill.component.FoodBillToastHost
import com.example.foodbill.feature.bill.component.LoadingSkeleton
import com.example.foodbill.feature.bill.component.ToastVisuals
import com.example.foodbill.feature.bill.tab.DishesTab
import com.example.foodbill.feature.bill.tab.PeopleTab
import com.example.foodbill.feature.bill.tab.SplitTab
import com.example.foodbill.feature.bill.tab.SummaryTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val IMAGE_MIME_TYPE = "image/*"
private const val PNG_MIME_TYPE = "image/png"
private const val CAMERA_ENTER_SCALE = 0.92f
private const val DATE_PATTERN = "d MMMM"

@Composable
fun BillRoute(viewModel: BillViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showCamera by rememberSaveable { mutableStateOf(false) }
    val cameraError = stringResource(R.string.bill_scanner_error_camera)
    val showError: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(ToastVisuals(message, success = false)) }
    }
    val copied = stringResource(R.string.bill_copied)

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { viewModel.onAction(BillAction.ScanReceipt(ContentUri(it.toString()))) }
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            showCamera = true
        } else {
            showError(cameraError)
            galleryPicker.launch(IMAGE_MIME_TYPE)
        }
    }

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    is BillEffect.ShareReport -> context.shareReport(
                        file = effect.file,
                        text = ShareText.build(context.resources, effect.summary, effect.wallet),
                    )
                    is BillEffect.ShowMessage -> launch {
                        snackbarHostState.showSnackbar(ToastVisuals(context.getString(effect.message), success = false))
                    }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        BillScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            onAction = viewModel::onAction,
            onCopy = { text ->
                context.copyToClipboard(text)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val toast = launch { snackbarHostState.showSnackbar(ToastVisuals(copied, success = true)) }
                    delay(Motion.TOAST_VISIBLE_MILLIS)
                    snackbarHostState.currentSnackbarData?.dismiss()
                    toast.cancel()
                }
            },
            onPickFromGallery = { galleryPicker.launch(IMAGE_MIME_TYPE) },
            onTakePhoto = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) showCamera = true else cameraPermission.launch(Manifest.permission.CAMERA)
            },
        )
        AnimatedVisibility(
            visible = showCamera,
            enter = scaleIn(Motion.open, initialScale = CAMERA_ENTER_SCALE) + fadeIn(Motion.open),
            exit = scaleOut(Motion.open, targetScale = CAMERA_ENTER_SCALE) + fadeOut(Motion.open),
        ) {
            ReceiptCameraScreen(
                onCaptured = { photo ->
                    showCamera = false
                    viewModel.onAction(BillAction.ScanReceipt(photo))
                },
                onPickFromGallery = {
                    showCamera = false
                    galleryPicker.launch(IMAGE_MIME_TYPE)
                },
                onClose = { showCamera = false },
                onError = {
                    showCamera = false
                    showError(cameraError)
                },
            )
        }
    }
}

@Composable
internal fun BillScreen(
    state: BillUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (BillAction) -> Unit,
    onCopy: (String) -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(BillTab.Dishes) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val tabStateHolder = rememberSaveableStateHolder()

    AuroraBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { FoodBillToastHost(snackbarHostState) },
            topBar = {
                BillHeader(
                    tab = selectedTab,
                    state = state,
                    onAction = onAction,
                    onReset = { confirmReset = true },
                    onPickFromGallery = onPickFromGallery,
                    onTakePhoto = onTakePhoto,
                )
            },
            bottomBar = {
                FloatingTabBar(
                    selected = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            },
        ) { innerPadding ->
            val modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
            if (state.storage == StorageStatus.Loading) {
                LoadingSkeleton(modifier)
            } else {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { tabTransition(initialState, targetState) },
                    label = "tab",
                ) { tab ->
                    tabStateHolder.SaveableStateProvider(tab.name) {
                        when (tab) {
                            BillTab.Dishes -> DishesTab(state, onAction, onPickFromGallery, onTakePhoto, modifier)
                            BillTab.People -> PeopleTab(state, onAction, modifier)
                            BillTab.Split -> SplitTab(state, onAction, onNavigate = { selectedTab = it }, modifier)
                            BillTab.Summary -> SummaryTab(state, onAction, onCopy, { confirmReset = true }, modifier)
                        }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        ResetDialog(
            onConfirm = {
                confirmReset = false
                onAction(BillAction.ResetBill)
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun BillHeader(
    tab: BillTab,
    state: BillUiState,
    onAction: (BillAction) -> Unit,
    onReset: () -> Unit,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
) {
    val today = remember { SimpleDateFormat(DATE_PATTERN, Locale.forLanguageTag("ru")).format(Date()) }
    val overline = when (tab) {
        BillTab.People -> stringResource(
            R.string.bill_header_people_overline,
            state.bill.participants.size,
            state.people.size,
        )
        BillTab.Split -> stringResource(R.string.bill_header_split_overline)
        BillTab.Dishes, BillTab.Summary -> stringResource(R.string.bill_header_date_overline, today)
    }
    val title = when (tab) {
        BillTab.Dishes -> stringResource(
            if (state.bill.dishes.isEmpty()) R.string.bill_header_dishes_new else R.string.bill_header_dishes,
        )
        BillTab.People -> stringResource(R.string.bill_header_people)
        BillTab.Split -> stringResource(R.string.bill_header_split)
        BillTab.Summary -> stringResource(R.string.bill_header_summary)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedContent(
            targetState = overline to title,
            modifier = Modifier.weight(1f),
            transitionSpec = { fadeIn(Motion.fade) togetherWith fadeOut(Motion.fade) },
            label = "header",
        ) { (overlineText, titleText) ->
            Column {
                SectionLabel(overlineText)
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = FoodBillTheme.colors.onHero,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        when (tab) {
            BillTab.Dishes -> {
                GlassIconButton(
                    icon = Icons.Default.PhotoLibrary,
                    contentDescription = stringResource(R.string.bill_scanner_gallery),
                    onClick = onPickFromGallery,
                )
                GlassIconButton(
                    icon = Icons.Default.DocumentScanner,
                    contentDescription = stringResource(R.string.bill_scanner_camera),
                    onClick = onTakePhoto,
                )
            }
            BillTab.Summary -> GlassIconButton(
                icon = Icons.Default.Share,
                contentDescription = stringResource(R.string.bill_action_share),
                onClick = { onAction(BillAction.ExportReport) },
                enabled = state.canExport,
            )
            BillTab.People, BillTab.Split -> GlassIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.bill_action_reset),
                onClick = onReset,
                enabled = state.canReset,
            )
        }
    }
}

private fun tabTransition(from: BillTab, to: BillTab): ContentTransform {
    val direction = if (to.ordinal > from.ordinal) 1 else -1
    val enter = slideInHorizontally(Motion.tabsOffset) { direction * it / TAB_SLIDE_DIVIDER } + fadeIn(Motion.fade)
    val exit = slideOutHorizontally(Motion.tabsOffset) { -direction * it / TAB_SLIDE_DIVIDER } + fadeOut(Motion.fade)
    return enter togetherWith exit
}

private const val TAB_SLIDE_DIVIDER = 30

@Composable
private fun ResetDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        title = { Text(stringResource(R.string.bill_reset_title), style = MaterialTheme.typography.headlineSmall) },
        text = { Text(stringResource(R.string.bill_reset_message), color = FoodBillTheme.colors.muted) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.bill_reset_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.bill_cancel)) }
        },
    )
}

private fun Context.shareReport(file: ContentUri, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = PNG_MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, Uri.parse(file.value))
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, getString(R.string.bill_share_chooser)))
}
