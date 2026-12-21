package com.example.foodbill.core.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import com.example.foodbill.core.domain.coroutines.DefaultDispatcher
import com.example.foodbill.core.domain.coroutines.IoDispatcher
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.model.ReceiptScanException
import com.example.foodbill.core.domain.model.ReceiptScanException.Reason
import com.example.foodbill.core.domain.repository.ReceiptScanner
import com.googlecode.tesseract.android.TessBaseAPI
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

internal class TesseractReceiptScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    private val tessDataInstaller: TessDataInstaller,
    private val imageLoader: ReceiptImageLoader,
) : ReceiptScanner {

    override suspend fun prepare() {
        withContext(ioDispatcher) { installModels() }
    }

    override suspend fun sourceName(image: ContentUri): String = withContext(ioDispatcher) {
        displayName(Uri.parse(image.value))
    }

    override suspend fun recognizeText(image: ContentUri, onProgress: (percent: Int) -> Unit): String {
        val dataPath = withContext(ioDispatcher) { installModels() }
        val bitmap = withContext(ioDispatcher) { imageLoader.load(Uri.parse(image.value)) }
        return try {
            withContext(defaultDispatcher) { recognize(dataPath, bitmap, onProgress) }
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun recognize(dataPath: File, bitmap: Bitmap, onProgress: (percent: Int) -> Unit): String {
        val job = currentCoroutineContext().job
        lateinit var api: TessBaseAPI
        api = TessBaseAPI { progress -> if (job.isActive) onProgress(progress.percent) else api.stop() }
        return try {
            initialize(api, dataPath)
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SINGLE_COLUMN)
            TESSERACT_VARIABLES.forEach { (name, value) -> api.setVariable(name, value) }
            api.setImage(bitmap)
            recognizeCancellable(api).ifBlank { throw ReceiptScanException(Reason.EmptyText) }
        } finally {
            api.recycle()
        }
    }

    private suspend fun recognizeCancellable(api: TessBaseAPI): String = coroutineScope {
        val finished = AtomicBoolean(false)
        val watchdog = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                if (!finished.get()) api.stop()
            }
        }
        try {
            ensureActive()
            api.getHOCRText(0)
            ensureActive()
            api.utF8Text.orEmpty()
        } finally {
            finished.set(true)
            watchdog.cancel()
        }
    }

    private fun installModels(): File =
        runCatching(tessDataInstaller::install).getOrElse { throw ReceiptScanException(Reason.ModelUnavailable, it) }

    private fun initialize(api: TessBaseAPI, dataPath: File) {
        val path = dataPath.absolutePath + File.separator
        val languages = listOf(TessDataInstaller.LANGUAGES.joinToString("+")) + TessDataInstaller.LANGUAGES
        if (languages.none { api.init(path, it, TessBaseAPI.OEM_LSTM_ONLY) }) {
            throw ReceiptScanException(Reason.ModelUnavailable)
        }
    }

    private fun displayName(uri: Uri): String =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull()
            ?: uri.lastPathSegment
            ?: DEFAULT_NAME

    private companion object {
        const val DEFAULT_NAME = "receipt.jpg"
        val TESSERACT_VARIABLES = mapOf(
            "preserve_interword_spaces" to "1",
            "user_defined_dpi" to "300",
            "thresholding_method" to "2",
        )
    }
}
