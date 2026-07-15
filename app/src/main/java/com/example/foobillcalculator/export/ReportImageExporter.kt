package com.example.foobillcalculator.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.FileProvider
import com.example.foobillcalculator.model.BillSummary
import com.example.foobillcalculator.model.formatMoney
import com.example.foobillcalculator.model.formatPortion
import com.example.foobillcalculator.model.initials
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

object ReportImageExporter {
    fun createShareIntent(context: Context, summary: BillSummary): Intent {
        val bitmap = render(summary)
        val directory = File(context.cacheDir, "reports").apply { mkdirs() }
        directory.listFiles()
            ?.filter { it.name.startsWith("food-bill-") && it.extension == "png" }
            ?.forEach { it.delete() }
        val date = SimpleDateFormat("yyyy-MM-dd-HHmmss-SSS", Locale.US).format(Date())
        val file = File(directory, "food-bill-$date.png")

        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        return Intent.createChooser(shareIntent, "Поделиться отчетом")
    }

    private fun render(summary: BillSummary): Bitmap {
        val width = 1080
        val horizontalPadding = 56f
        val rowHeights = summary.participants.map { participant ->
            118 + max(1, participant.dishes.size) * 36 + if (participant.sharedShare > 0.0) 34 else 0
        }
        val height = (330 + rowHeights.sum() + 140).coerceAtLeast(720)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            isFakeBoldText = true
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Dark
            textSize = 31f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Body
            textSize = 28f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Muted
            textSize = 24f
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Green
            textSize = 29f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawColor(Color.WHITE)
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), 230f), 0f, 0f, Paint().apply { color = Dark })
        canvas.drawText("Общий чек", horizontalPadding, 78f, titlePaint)
        canvas.drawText("${summary.participantCount} участников", horizontalPadding, 124f, mutedPaint.apply { color = Color.rgb(219, 229, 222) })
        canvas.drawText(formatMoney(summary.overallTotal), width - horizontalPadding, 92f, Paint(titlePaint).apply {
            color = Gold
            textAlign = Paint.Align.RIGHT
        })
        canvas.drawText("Блюда: ${formatMoney(summary.dishesTotal)}", horizontalPadding, 186f, Paint(bodyPaint).apply { color = Color.WHITE })
        canvas.drawText("Общие: ${formatMoney(summary.sharedTotal)}", width - horizontalPadding, 186f, Paint(bodyPaint).apply {
            color = Color.WHITE
            textAlign = Paint.Align.RIGHT
        })

        var y = 288f
        canvas.drawText("Отчет по участникам", horizontalPadding, y, headingPaint)
        y += 34f

        if (summary.participants.isEmpty()) {
            canvas.drawText("Нет выбранных участников", horizontalPadding, y + 46f, mutedPaint.apply { color = Muted })
        } else {
            summary.participants.forEachIndexed { index, participant ->
                val rowHeight = rowHeights[index].toFloat()
                val top = y
                val bottom = y + rowHeight
                val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (index % 2 == 0) Soft else Color.WHITE }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Border
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }

                canvas.drawRoundRect(RectF(horizontalPadding, top, width - horizontalPadding, bottom), 18f, 18f, cardPaint)
                canvas.drawRoundRect(RectF(horizontalPadding, top, width - horizontalPadding, bottom), 18f, 18f, borderPaint)

                val avatarRect = RectF(horizontalPadding + 22f, top + 22f, horizontalPadding + 82f, top + 82f)
                canvas.drawRoundRect(avatarRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Green })
                canvas.drawText(initials(participant.name), avatarRect.centerX(), avatarRect.centerY() + 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 24f
                    isFakeBoldText = true
                    textAlign = Paint.Align.CENTER
                })

                drawLine(canvas, participant.name, horizontalPadding + 102f, top + 48f, headingPaint, width - 330f)
                canvas.drawText(formatMoney(participant.total), width - horizontalPadding - 22f, top + 52f, amountPaint)
                canvas.drawText("${participant.dishes.size} позиций", horizontalPadding + 102f, top + 82f, mutedPaint.apply { color = Muted })

                var itemY = top + 124f
                if (participant.dishes.isEmpty()) {
                    canvas.drawText("Без блюд", horizontalPadding + 26f, itemY, mutedPaint)
                    itemY += 34f
                } else {
                    participant.dishes.forEach { line ->
                        drawLine(canvas, line.dish.name, horizontalPadding + 26f, itemY, bodyPaint, width - 390f)
                        canvas.drawText(
                            "${formatMoney(line.dish.price)} x ${formatPortion(line.portion)}",
                            width - horizontalPadding - 24f,
                            itemY,
                            Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT },
                        )
                        itemY += 36f
                    }
                }

                if (participant.sharedShare > 0.0) {
                    canvas.drawText("Общие расходы", horizontalPadding + 26f, itemY, mutedPaint)
                    canvas.drawText(formatMoney(participant.sharedShare), width - horizontalPadding - 24f, itemY, Paint(mutedPaint).apply {
                        textAlign = Paint.Align.RIGHT
                    })
                }

                y = bottom + 18f
            }
        }

        val footerTop = height - 104f
        canvas.drawRoundRect(RectF(horizontalPadding, footerTop, width - horizontalPadding, height - 42f), 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Dark })
        canvas.drawText("Итого к оплате", horizontalPadding + 24f, footerTop + 41f, Paint(bodyPaint).apply { color = Color.WHITE })
        canvas.drawText(formatMoney(summary.overallTotal), width - horizontalPadding - 24f, footerTop + 43f, Paint(amountPaint).apply { color = Gold })

        return bitmap
    }

    private fun drawLine(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint, maxWidth: Float) {
        var current = text
        while (paint.measureText(current) > maxWidth && current.length > 1) {
            current = current.dropLast(1)
        }
        if (current.length < text.length && current.length > 1) {
            current = current.dropLast(1) + "..."
        }
        canvas.drawText(current, x, y, paint)
    }

    private val Dark = Color.rgb(24, 31, 29)
    private val Green = Color.rgb(26, 101, 80)
    private val Gold = Color.rgb(226, 185, 86)
    private val Body = Color.rgb(33, 43, 39)
    private val Muted = Color.rgb(100, 112, 106)
    private val Soft = Color.rgb(248, 250, 247)
    private val Border = Color.rgb(226, 232, 228)
}
