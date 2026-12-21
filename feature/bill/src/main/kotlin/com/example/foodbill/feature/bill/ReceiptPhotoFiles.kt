package com.example.foodbill.feature.bill

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

internal object ReceiptPhotoFiles {
    private const val DIRECTORY = "receipts"
    private const val AUTHORITY_SUFFIX = ".fileprovider"

    fun createFile(context: Context): File {
        val directory = File(context.cacheDir, DIRECTORY).apply { mkdirs() }
        directory.listFiles()?.forEach(File::delete)
        return File(directory, "receipt-${System.currentTimeMillis()}.jpg")
    }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
}
