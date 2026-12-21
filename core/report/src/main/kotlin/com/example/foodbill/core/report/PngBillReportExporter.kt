package com.example.foodbill.core.report

import android.content.Context
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.example.foodbill.core.domain.coroutines.IoDispatcher
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.ContentUri
import com.example.foodbill.core.domain.repository.BillReportExporter
import com.example.foodbill.core.domain.wallet.Wallet
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

internal class PngBillReportExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
    private val renderer: BillReportRenderer,
) : BillReportExporter {

    override suspend fun export(summary: BillSummary, wallet: Wallet?): ContentUri = withContext(dispatcher) {
        val directory = File(context.cacheDir, DIRECTORY).apply { mkdirs() }
        directory.listFiles()?.forEach(File::delete)

        val file = File(directory, "$FILE_PREFIX${System.currentTimeMillis()}.png")
        val bitmap = renderer.render(summary, wallet)
        try {
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, QUALITY, it) }
        } finally {
            bitmap.recycle()
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
        ContentUri(uri.toString())
    }

    private companion object {
        const val DIRECTORY = "reports"
        const val FILE_PREFIX = "food-bill-"
        const val AUTHORITY_SUFFIX = ".fileprovider"
        const val QUALITY = 100
    }
}
