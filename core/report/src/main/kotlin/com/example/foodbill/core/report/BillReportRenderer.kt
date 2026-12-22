package com.example.foodbill.core.report

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.example.foodbill.core.domain.format.DisplayFormat
import com.example.foodbill.core.domain.model.AssignedDish
import com.example.foodbill.core.domain.model.BillSummary
import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.ParticipantBill
import com.example.foodbill.core.domain.wallet.Wallet
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal class BillReportRenderer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val resources: Resources get() = context.resources

    fun render(summary: BillSummary, wallet: Wallet?): Bitmap {
        val rowHeights = summary.participants.map(::rowHeight)
        val listHeight = rowHeights.sumOf { it + ROW_SPACING }
        val walletHeight = if (wallet != null) WALLET_HEIGHT else 0
        val contentHeight = HEADER_HEIGHT + LIST_OFFSET + listHeight + walletHeight + FOOTER_SPACE
        val height = contentHeight.coerceAtLeast(MIN_HEIGHT)
        val bitmap = createBitmap(WIDTH, height)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Colors.BACKGROUND)
        drawHeader(canvas, summary)
        drawParticipants(canvas, summary.participants, rowHeights)
        wallet?.let { drawWallet(canvas, it, height) }
        drawFooter(canvas, summary, height)
        return bitmap
    }

    private fun rowHeight(participant: ParticipantBill): Int =
        ROW_BASE_HEIGHT + maxOf(1, participant.dishes.size) * LINE_HEIGHT +
            if (participant.sharedShare.isPositive) SHARED_LINE_HEIGHT else 0

    private fun drawHeader(canvas: Canvas, summary: BillSummary) {
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEADER_BAND_HEIGHT, Paints.fill(Colors.SURFACE))
        canvas.drawText(resources.getString(R.string.report_title), PADDING, 78f, Paints.title)
        canvas.drawText(
            resources.getString(R.string.report_participant_count, summary.participantCount),
            PADDING,
            124f,
            Paints.muted(Colors.ON_DARK_MUTED),
        )
        canvas.drawText(summary.total.formatted(), RIGHT_EDGE, 92f, Paints.titleAccent)
        canvas.drawText(
            resources.getString(R.string.report_dishes_total, summary.dishesTotal.formatted()),
            PADDING,
            186f,
            Paints.body(Color.WHITE),
        )
        canvas.drawText(
            resources.getString(R.string.report_shared_total, summary.sharedTotal.formatted()),
            RIGHT_EDGE,
            186f,
            Paints.body(Color.WHITE, Paint.Align.RIGHT),
        )
    }

    private fun drawParticipants(canvas: Canvas, participants: List<ParticipantBill>, rowHeights: List<Int>) {
        var top = HEADER_HEIGHT.toFloat()
        canvas.drawText(resources.getString(R.string.report_participants_heading), PADDING, top, Paints.heading)
        top += LIST_OFFSET

        if (participants.isEmpty()) {
            canvas.drawText(resources.getString(R.string.report_no_participants), PADDING, top + 46f, Paints.muted())
            return
        }

        participants.forEachIndexed { index, participant ->
            val bottom = top + rowHeights[index]
            drawParticipant(canvas, participant, RectF(PADDING, top, RIGHT_EDGE, bottom), striped = index % 2 == 0)
            top = bottom + ROW_SPACING
        }
    }

    private fun drawParticipant(canvas: Canvas, participant: ParticipantBill, bounds: RectF, striped: Boolean) {
        canvas.drawRoundRect(bounds, CORNER, CORNER, Paints.fill(if (striped) Colors.CARD_ALT else Colors.CARD))
        canvas.drawRoundRect(bounds, CORNER, CORNER, Paints.border)

        val avatar = RectF(bounds.left + 22f, bounds.top + 22f, bounds.left + 82f, bounds.top + 82f)
        canvas.drawRoundRect(avatar, 16f, 16f, Paints.fill(Colors.ACCENT))
        val initials = DisplayFormat.initials(participant.person.name)
        canvas.drawText(initials, avatar.centerX(), avatar.centerY() + 10f, Paints.avatar)

        val textStart = bounds.left + 102f
        val itemStart = bounds.left + 26f
        val valueEnd = bounds.right - 24f

        drawEllipsized(canvas, participant.person.name, textStart, bounds.top + 48f, Paints.heading, WIDTH - 330f)
        canvas.drawText(participant.total.formatted(), bounds.right - 22f, bounds.top + 52f, Paints.amount)
        canvas.drawText(
            resources.getString(R.string.report_position_count, participant.dishes.size),
            textStart,
            bounds.top + 82f,
            Paints.muted(),
        )

        var lineY = bounds.top + 124f
        if (participant.dishes.isEmpty()) {
            canvas.drawText(resources.getString(R.string.report_no_dishes), itemStart, lineY, Paints.muted())
            lineY += LINE_HEIGHT
        }
        participant.dishes.forEach { line ->
            drawEllipsized(canvas, describe(line), itemStart, lineY, Paints.body(Colors.TEXT), WIDTH - 390f)
            canvas.drawText(
                line.total.formatted(),
                valueEnd,
                lineY,
                Paints.muted(align = Paint.Align.RIGHT),
            )
            lineY += LINE_HEIGHT
        }
        if (participant.sharedShare.isPositive) {
            canvas.drawText(resources.getString(R.string.report_shared_costs), itemStart, lineY, Paints.muted())
            canvas.drawText(
                participant.sharedShare.formatted(),
                valueEnd,
                lineY,
                Paints.muted(align = Paint.Align.RIGHT),
            )
        }
    }

    private fun drawWallet(canvas: Canvas, wallet: Wallet, height: Int) {
        val top = height - FOOTER_SPACE + ROW_SPACING - WALLET_HEIGHT.toFloat()
        val bounds = RectF(PADDING, top, RIGHT_EDGE, top + WALLET_HEIGHT - ROW_SPACING)
        canvas.drawRoundRect(bounds, CORNER, CORNER, Paints.fill(Colors.CARD))
        canvas.drawRoundRect(bounds, CORNER, CORNER, Paints.border)
        val label = listOfNotNull(resources.getString(R.string.report_wallet), wallet.title).joinToString(" · ")
        canvas.drawText(label, PADDING + 24f, bounds.top + 40f, Paints.muted())
        canvas.drawText(wallet.formattedNumber, PADDING + 24f, bounds.top + 82f, Paints.walletNumber)
    }

    private fun drawFooter(canvas: Canvas, summary: BillSummary, height: Int) {
        val top = height - 104f
        canvas.drawRoundRect(RectF(PADDING, top, RIGHT_EDGE, height - 42f), CORNER, CORNER, Paints.fill(Colors.SURFACE))
        val label = if (summary.unassigned.isPositive) {
            resources.getString(R.string.report_total_unassigned, summary.unassigned.formatted())
        } else {
            resources.getString(R.string.report_total_due)
        }
        canvas.drawText(label, PADDING + 24f, top + 41f, Paints.body(Color.WHITE))
        canvas.drawText(summary.total.formatted(), RIGHT_EDGE - 24f, top + 43f, Paints.amountAccent)
    }

    private fun describe(line: AssignedDish): String = when {
        line.dish.isCountable -> resources.getString(
            R.string.report_dish_portions,
            line.dish.name,
            DisplayFormat.quantity(line.portion.value),
            line.dish.quantity,
        )
        line.eaterCount > 1 -> resources.getString(R.string.report_dish_shared, line.dish.name, line.eaterCount)
        else -> line.dish.name
    }

    private fun Money.formatted(): String = resources.getString(R.string.report_money_amount, toDecimalString())

    private fun drawEllipsized(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint, maxWidth: Float) {
        val count = paint.breakText(text, true, maxWidth, null)
        val visible = if (count < text.length) text.take((count - 1).coerceAtLeast(1)) + ELLIPSIS else text
        canvas.drawText(visible, x, y, paint)
    }

    private companion object {
        const val WIDTH = 1080
        const val PADDING = 56f
        const val RIGHT_EDGE = WIDTH - PADDING
        const val HEADER_BAND_HEIGHT = 230f
        const val HEADER_HEIGHT = 288
        const val LIST_OFFSET = 34
        const val FOOTER_SPACE = 130
        const val MIN_HEIGHT = 720
        const val ROW_BASE_HEIGHT = 118
        const val LINE_HEIGHT = 36
        const val SHARED_LINE_HEIGHT = 34
        const val ROW_SPACING = 18
        const val CORNER = 18f
        const val ELLIPSIS = "…"
        const val WALLET_HEIGHT = 128
    }
}

private object Colors {
    val BACKGROUND = Color.rgb(7, 9, 13)
    val SURFACE = Color.rgb(20, 26, 34)
    val CARD = Color.rgb(14, 18, 24)
    val CARD_ALT = Color.rgb(18, 23, 31)
    val ACCENT = Color.rgb(61, 245, 200)
    val ON_ACCENT = Color.rgb(4, 19, 15)
    val GOLD = Color.rgb(255, 209, 102)
    val TEXT = Color.rgb(244, 247, 251)
    val MUTED = Color.rgb(138, 148, 166)
    val BORDER = Color.rgb(31, 38, 48)
    val ON_DARK_MUTED = Color.rgb(138, 148, 166)
}

private object Paints {
    val title = text(Color.WHITE, 54f, bold = true)
    val titleAccent = text(Colors.GOLD, 54f, bold = true, align = Paint.Align.RIGHT)
    val heading = text(Colors.TEXT, 31f, bold = true)
    val amount = text(Colors.ACCENT, 29f, bold = true, align = Paint.Align.RIGHT)
    val amountAccent = text(Colors.GOLD, 29f, bold = true, align = Paint.Align.RIGHT)
    val avatar = text(Colors.ON_ACCENT, 24f, bold = true, align = Paint.Align.CENTER)
    val walletNumber = text(Colors.TEXT, 38f, bold = true)
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Colors.BORDER
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    fun body(color: Int, align: Paint.Align = Paint.Align.LEFT) = text(color, 28f, align = align)

    fun muted(color: Int = Colors.MUTED, align: Paint.Align = Paint.Align.LEFT) = text(color, 24f, align = align)

    fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun text(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            isFakeBoldText = bold
            textAlign = align
        }
}
