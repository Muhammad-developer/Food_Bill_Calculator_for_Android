package com.example.foodbill.core.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.exifinterface.media.ExifInterface
import com.example.foodbill.core.domain.model.ReceiptScanException
import com.example.foodbill.core.domain.model.ReceiptScanException.Reason
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStream
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

internal class ReceiptImageLoader @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun load(uri: Uri): Bitmap {
        val rotation = rotationDegrees(uri)
        repeat(DOWNSCALE_ATTEMPTS) { attempt ->
            try {
                return loadScaled(uri, rotation, maxSide = MAX_SOURCE_SIDE shr attempt)
            } catch (error: OutOfMemoryError) {
                if (attempt == DOWNSCALE_ATTEMPTS - 1) throw ReceiptScanException(Reason.UnreadableImage, error)
            }
        }
        throw ReceiptScanException(Reason.UnreadableImage)
    }

    private fun loadScaled(uri: Uri, rotation: Int, maxSide: Int): Bitmap {
        val source = decodeSampled(uri, maxSide)
        return try {
            enhance(source, rotation, maxSide.toFloat() * TARGET_TO_SOURCE_RATIO)
        } finally {
            source.recycle()
        }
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

    private fun enhance(source: Bitmap, rotation: Int, targetSide: Float): Bitmap {
        val swapsSides = rotation % FULL_TURN != 0 && rotation % HALF_TURN != 0
        val width = if (swapsSides) source.height else source.width
        val height = if (swapsSides) source.width else source.height
        val factor = (targetSide / max(width, height)).coerceIn(1f, MAX_UPSCALE)
        val result = createBitmap((width * factor).roundToInt(), (height * factor).roundToInt())

        val transform = Matrix().apply {
            postRotate(rotation.toFloat())
            when (rotation) {
                QUARTER_TURN -> postTranslate(source.height.toFloat(), 0f)
                HALF_TURN -> postTranslate(source.width.toFloat(), source.height.toFloat())
                THREE_QUARTER_TURN -> postTranslate(0f, source.width.toFloat())
            }
            postScale(factor, factor)
        }
        Canvas(result).apply {
            drawColor(Color.WHITE)
            drawBitmap(source, transform, grayscalePaint)
        }
        return result
    }

    private fun open(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw ReceiptScanException(Reason.UnreadableImage)

    private companion object {
        const val MAX_SOURCE_SIDE = 3200
        const val TARGET_TO_SOURCE_RATIO = 0.8125f
        const val DOWNSCALE_ATTEMPTS = 3
        const val MAX_UPSCALE = 1.8f
        const val QUARTER_TURN = 90
        const val HALF_TURN = 180
        const val THREE_QUARTER_TURN = 270
        const val FULL_TURN = 360
        const val CONTRAST = 1.2f
        const val RED_LUMA = 0.299f
        const val GREEN_LUMA = 0.587f
        const val BLUE_LUMA = 0.114f
        const val MID_GRAY = 128f

        val grayscalePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            val gray = floatArrayOf(
                CONTRAST * RED_LUMA,
                CONTRAST * GREEN_LUMA,
                CONTRAST * BLUE_LUMA,
                0f,
                MID_GRAY * (1 - CONTRAST),
            )
            colorFilter = ColorMatrixColorFilter(
                ColorMatrix(gray + gray + gray + floatArrayOf(0f, 0f, 0f, 1f, 0f)),
            )
        }
    }
}
