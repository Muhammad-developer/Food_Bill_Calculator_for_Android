package com.example.foodbill.core.domain.input

import com.example.foodbill.core.domain.model.DecimalInput
import com.example.foodbill.core.domain.model.DishDraft
import com.example.foodbill.core.domain.model.Money

object QuickDishParser {
    private const val NUMBER = """\d+(?:[.,]\d+)?"""
    private val separators = Regex("""[\n;]+""")
    private val priceTimesCount = Regex("""^(.*\D)\s+($NUMBER)\s*(?:смн\.?|с\.?)?\s*[xхXХ×*]\s*($NUMBER)$""")
    private val trailingPrice = Regex("""^(.*\D)\s+($NUMBER)\s*(?:смн\.?|с\.?)?$""")
    private val leadingPrice = Regex("""^($NUMBER)\s*(?:смн\.?|с\.?)?\s+(\D.*)$""")
    private val nameTrim = charArrayOf(' ', '-', '—', '–', ':', ',', '.')

    fun parse(input: String): List<DishDraft> =
        input.split(separators)
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter(String::isNotEmpty)
            .mapNotNull(::parseLine)

    private fun parseLine(line: String): DishDraft? =
        priceTimesCount.matchEntire(line)?.let { multiplied(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }
            ?: trailingPrice.matchEntire(line)?.let { draft(it.groupValues[1], it.groupValues[2]) }
            ?: leadingPrice.matchEntire(line)?.let { draft(it.groupValues[2], it.groupValues[1]) }

    private fun multiplied(name: String, first: String, second: String): DishDraft? {
        val a = DecimalInput.parse(first) ?: return null
        val b = DecimalInput.parse(second) ?: return null
        val (price, count) = when {
            b.isWholeCount() -> a to b.toInt()
            a.isWholeCount() -> b to a.toInt()
            else -> return null
        }
        val title = name.trim(*nameTrim).let { if (count > 1) "$it ×$count" else it }
        return DishDraft(title, Money.fromMajor(price * count)).takeIf { it.isValid }
    }

    private fun draft(name: String, price: String): DishDraft? =
        DishDraft(name.trim(*nameTrim), Money.fromMajor(DecimalInput.parse(price) ?: 0.0)).takeIf { it.isValid }

    private fun Double.isWholeCount(): Boolean = this >= 1 && this <= MAX_COUNT && this % 1.0 == 0.0

    private const val MAX_COUNT = 99
}
