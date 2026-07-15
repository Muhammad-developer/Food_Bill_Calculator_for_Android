package com.example.foobillcalculator.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.io.FileNotFoundException
import kotlin.math.max
import kotlin.math.roundToInt

class TesseractReceiptOcr(private val context: Context) {
    fun recognize(uri: Uri): String {
        val dataPath = prepareTessData()
        val source = decodeBitmap(uri)
        val prepared = prepareBitmap(source)
        val api = TessBaseAPI()

        return try {
            initTesseract(api, dataPath)
            api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
            api.setVariable("preserve_interword_spaces", "1")
            api.setVariable("user_defined_dpi", "300")
            api.setImage(prepared)
            api.utF8Text.orEmpty().ifBlank {
                error("OCR вернул пустой текст")
            }
        } finally {
            api.end()
            if (prepared !== source) prepared.recycle()
            source.recycle()
        }
    }

    private fun initTesseract(api: TessBaseAPI, dataPath: File) {
        val tessData = File(dataPath, "tessdata")
        listOf("rus.traineddata", "eng.traineddata").forEach { fileName ->
            val file = File(tessData, fileName)
            if (!file.exists() || file.length() == 0L) {
                throw FileNotFoundException("Нет OCR модели: ${file.absolutePath}")
            }
        }

        val path = dataPath.absolutePath + File.separator
        val initialized = api.init(path, "rus+eng") ||
            api.init(path, "rus") ||
            api.init(path, "eng")

        check(initialized) {
            "Tesseract не смог открыть tessdata: $path"
        }
    }

    private fun prepareTessData(): File {
        val dataPath = File(context.filesDir, "tesseract")
        val tessData = File(dataPath, "tessdata").apply { mkdirs() }

        listOf("rus.traineddata", "eng.traineddata").forEach { fileName ->
            val target = File(tessData, fileName)
            val assetPath = "tessdata/$fileName"
            val assetLength = context.assets.open(assetPath).use { it.available().toLong() }

            if (!target.exists() || target.length() != assetLength) {
                context.assets.open(assetPath).use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }

        return dataPath
    }

    private fun decodeBitmap(uri: Uri): Bitmap {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri).use { input ->
            BitmapFactory.decodeStream(input, null, options)
        }

        val longest = max(options.outWidth, options.outHeight).coerceAtLeast(1)
        val sampleSize = generateSequence(1) { it * 2 }
            .first { longest / it <= MAX_SOURCE_SIDE }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        return context.contentResolver.openInputStream(uri).use { input ->
            BitmapFactory.decodeStream(input, null, decodeOptions)
                ?: error("Cannot decode receipt image")
        }
    }

    private fun prepareBitmap(source: Bitmap): Bitmap {
        val longest = max(source.width, source.height).coerceAtLeast(1)
        val scale = (TARGET_SIDE / longest.toFloat()).coerceAtMost(1.8f).coerceAtLeast(1f)
        val width = (source.width * scale).roundToInt()
        val height = (source.height * scale).roundToInt()
        val scaled = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(scaled)
        val matrix = Matrix().apply { setScale(scale, scale) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(source, matrix, paint)

        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)

        for (index in pixels.indices) {
            val color = pixels[index]
            val red = Color.red(color)
            val green = Color.green(color)
            val blue = Color.blue(color)
            val gray = (red * 0.299 + green * 0.587 + blue * 0.114).roundToInt()
            val contrasted = ((gray - 128) * 1.35 + 128).roundToInt().coerceIn(0, 255)
            pixels[index] = Color.rgb(contrasted, contrasted, contrasted)
        }

        scaled.setPixels(pixels, 0, width, 0, 0, width, height)
        return scaled
    }

    companion object {
        private const val MAX_SOURCE_SIDE = 3200
        private const val TARGET_SIDE = 2600f
    }
}
