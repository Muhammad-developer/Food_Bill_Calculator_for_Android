package com.example.foodbill.core.ocr

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class TessDataInstaller @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    @Synchronized
    fun install(): File {
        val root = File(context.filesDir, ROOT_DIRECTORY)
        val marker = File(root, INSTALLED_MARKER)
        if (marker.isFile) return root

        val tessData = File(root, TESSDATA_DIRECTORY).apply { mkdirs() }
        LANGUAGES.forEach { language -> copyModel(tessData, "$language$MODEL_EXTENSION") }
        marker.createNewFile()
        return root
    }

    private fun copyModel(directory: File, fileName: String) {
        val target = File(directory, fileName)
        val temporary = File(directory, "$fileName.tmp")
        context.assets.open("$TESSDATA_DIRECTORY/$fileName").use { input ->
            temporary.outputStream().use(input::copyTo)
        }
        target.delete()
        check(temporary.renameTo(target)) { "Cannot install OCR model $fileName" }
    }

    companion object {
        val LANGUAGES = listOf("rus", "eng")
        private const val ROOT_DIRECTORY = "tesseract"
        private const val TESSDATA_DIRECTORY = "tessdata"
        private const val MODEL_EXTENSION = ".traineddata"
        private const val INSTALLED_MARKER = ".installed-v1"
    }
}
