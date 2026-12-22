package com.example.foodbill.core.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.exifinterface.media.ExifInterface
import com.example.foodbill.core.domain.model.ReceiptScanException
import com.example.foodbill.core.domain.model.ReceiptScanException.Reason
import com.example.foodbill.core.domain.receipt.image.GrayImage
import com.example.foodbill.core.domain.receipt.image.ReceiptImageCleaner
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStream
import javax.inject.Inject
import kotlin.math.max

internal class ReceiptImageLoader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val cleaner = ReceiptImageCleaner()

    fun load(uri: Uri): Bitmap {
        val rotation = rotationDegrees(uri)
        repeat(DOWNSCALE_ATTEMPTS) { attempt ->
            try {
                return loadCleaned(uri, rotation, maxSide = MAX_SOURCE_SIDE shr attempt)
            } catch (error: OutOfMemoryError) {
                if (attempt == DOWNSCALE_ATTEMPTS - 1) throw ReceiptScanException(Reason.UnreadableImage, error)
            }
        }
        throw ReceiptScanException(Reason.UnreadableImage)
    }

    private fun loadCleaned(uri: Uri, rotation: Int, maxSide: Int): Bitmap {
        val gray = decodeSampled(uri, maxSide).let { source ->
            try {
                upright(source, rotation).toGray()
            } finally {
                source.recycle()
            }
        }
        return cleaner.clean(gray).toBitmap()
    }

    private fun decodeSampled(uri: Uri, maxSide: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw ReceiptScanException(Reason.UnreadableImage)

        val longestSide = max(bounds.outWidth, bounds.outHeight)
        val options = BitmapFactory.Options().apply {
            inSampleSize = generateSequence(1) { it * 2 }.first { longestSide / it <= maxSide }
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return open(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw ReceiptScanException(Reason.UnreadableImage)
    }

    private fun rotationDegrees(uri: Uri): Int =
        runCatching { open(uri).use { ExifInterface(it).rotationDegrees } }.getOrDefault(0)

    private fun upright(source: Bitmap, rotation: Int): Bitmap {
        if (rotation % FULL_TURN == 0) return source.copy(Bitmap.Config.ARGB_8888, false)
        val swapsSides = rotation % HALF_TURN != 0
        val width = if (swapsSides) source.height else source.width
        val height = if (swapsSides) source.width else source.height
        val result = createBitmap(width, height)
        val transform = Matrix().apply {
            postRotate(rotation.toFloat())
            when (rotation) {
                QUARTER_TURN -> postTranslate(source.height.toFloat(), 0f)
                HALF_TURN -> postTranslate(source.width.toFloat(), source.height.toFloat())
                THREE_QUARTER_TURN -> postTranslate(0f, source.width.toFloat())
            }
        }
        Canvas(result).apply {
            drawColor(Color.WHITE)
            drawBitmap(source, transform, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return result
    }

    private fun Bitmap.toGray(): GrayImage = try {
        val argb = IntArray(width * height)
        getPixels(argb, 0, width, 0, 0, width, height)
        GrayImage.fromArgb(width, height, argb)
    } finally {
        recycle()
    }

    private fun GrayImage.toBitmap(): Bitmap {
        val argb = IntArray(pixels.size) { index ->
            val value = pixels[index].toInt() and GrayImage.BYTE_MASK
            Color.rgb(value, value, value)
        }
        return Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun open(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw ReceiptScanException(Reason.UnreadableImage)

    private companion object {
        const val MAX_SOURCE_SIDE = 2800
        const val DOWNSCALE_ATTEMPTS = 3
        const val QUARTER_TURN = 90
        const val HALF_TURN = 180
        const val THREE_QUARTER_TURN = 270
        const val FULL_TURN = 360
    }
}
