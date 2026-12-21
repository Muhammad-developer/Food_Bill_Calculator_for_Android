package com.example.foodbill.core.domain.receipt

import com.example.foodbill.core.domain.model.Money
import com.example.foodbill.core.domain.model.ParsedReceipt
import com.example.foodbill.core.domain.model.ReceiptItem
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

class ReceiptTextParser @Inject constructor() {

    fun parse(rawText: String): ParsedReceipt {
        val text = OcrTextNormalizer.normalize(rawText).trim()
        val lines = text
            .lineSequence()
            .map(::normalizeLine)
            .filter(String::isNotBlank)
            .toList()

        return ParsedReceipt(
            text = text,
            items = parseItems(lines),
            serviceCharge = parseServiceCharge(lines),
            total = parseTotal(lines),
        )
    }

    private fun parseItems(lines: List<String>): List<ReceiptItem> {
        val seenNames = mutableSetOf<String>()
        val table = tableLines(lines)
        val items = mutableListOf<ReceiptItem>()
        var index = 0
        while (index < table.size) {
            val line = table[index]
            val next = table.getOrNull(index + 1)
            val item = parseLine(line)
                ?: next?.takeIf { isNameOnly(line) && isNumbersOnly(it) }?.let { parseLine("$line $it") }
                    ?.also { index++ }
            if (item != null && seenNames.add(item.name.lowercase())) items += item
            index++
        }
        return items
    }

    private fun isNameOnly(line: String): Boolean =
        line.any(Char::isLetter) && numberRegex.findAll(line).count() < 2 &&
            !noiseRegex.containsMatchIn(line) && !serviceRegex.containsMatchIn(line)

    private fun isNumbersOnly(line: String): Boolean =
        numberRegex.findAll(line).count() >= 2 && line.replace(unitRegex, "").none(Char::isLetter)

    private fun parseServiceCharge(lines: List<String>): Money =
        Money.fromMajor(maxAmount(lines.filter(serviceRegex::containsMatchIn)) ?: 0.0)

    private fun parseTotal(lines: List<String>): Money? =
        maxAmount(lines.filter { totalRegex.containsMatchIn(it) && !serviceRegex.containsMatchIn(it) })
            ?.takeIf { it > 0.0 }
            ?.let(Money::fromMajor)

    private fun maxAmount(lines: List<String>): Double? =
        lines.mapNotNull { line -> numberRegex.findAll(line).maxOfOrNull { it.value.toAmount() } }.maxOrNull()

    private fun tableLines(lines: List<String>): List<String> {
        val headerIndex = lines.indexOfFirst { line ->
            headerRegex.containsMatchIn(line) && numberRegex.findAll(line).count() < HEADER_MAX_NUMBERS
        }
        if (headerIndex == -1) return lines

        return lines
            .drop(headerIndex + 1)
            .takeWhile { !footerRegex.containsMatchIn(it) }
            .filterNot { line -> line.all { it == '-' || it == '.' || it == '_' || it.isWhitespace() } }
    }

    private fun parseLine(line: String): ReceiptItem? {
        if (serviceRegex.containsMatchIn(line) || noiseRegex.containsMatchIn(line)) return null
        if (headerRegex.containsMatchIn(line) && numberRegex.findAll(line).count() < 2) return null

        val tokens = numberRegex.findAll(line)
            .map { NumberToken(value = it.value.toAmount(), start = it.range.first) }
            .filter { it.value > 0.0 }
            .toList()
        if (tokens.size < 2) return null

        val columns = pickColumns(tokens) ?: return null
        val name = cleanName(line.substring(0, columns.quantityStart))

        if (!isValidItemName(name)) return null
        if (columns.price < MIN_ITEM_PRICE && columns.total < MIN_ITEM_TOTAL) return null

        return ReceiptItem(
            name = name,
            quantity = columns.quantity.roundToHundredths(),
            price = Money.fromMajor(columns.price),
            total = Money.fromMajor(columns.total),
        )
    }

    private fun pickColumns(tokens: List<NumberToken>): Columns? {
        if (tokens.size >= 3) {
            val (quantity, price, total) = tokens.takeLast(3)
            val allowedDiff = max(1.0, total.value * TOTAL_TOLERANCE)
            if (quantity.value in quantityRange && abs(quantity.value * price.value - total.value) <= allowedDiff) {
                return Columns(quantity.start, quantity.value, price.value, total.value)
            }
        }

        val (quantity, total) = tokens.takeLast(2)
        if (quantity.value !in quantityRange) return null
        return Columns(quantity.start, quantity.value, total.value / quantity.value, total.value)
    }

    private fun normalizeLine(line: String): String =
        line.replace(misreadAmountRegex, ::repairAmount)
            .replace('×', 'x')
            .replace('—', '-')
            .replace('–', '-')
            .replace(whitespaceRegex, " ")
            .trim()

    private fun repairAmount(match: MatchResult): String =
        if (match.value.any(Char::isDigit)) {
            match.value.map { digitLookalikes[it] ?: it }.joinToString("")
        } else {
            match.value
        }

    private fun cleanName(value: String): String =
        value.replace(leadingIndexRegex, "")
            .replace(leadingOcrNoiseRegex, "")
            .replace(leadingNonLetterRegex, "")
            .replace(disallowedCharsRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim(' ', '.', '-', ',')

    private fun isValidItemName(name: String): Boolean {
        if (noiseRegex.containsMatchIn(name) || footerRegex.containsMatchIn(name)) return false

        val letters = name.filter(Char::isLetter)
        if (name.length < 2 || letters.length < 2) return false
        if (name.uppercase() in knownUppercaseItems) return true

        val uppercaseRatio = letters.count(Char::isUpperCase).toDouble() / letters.length
        val hasLowercase = letters.any(Char::isLowerCase)
        val hasSpace = name.any(Char::isWhitespace)

        if (!hasLowercase && letters.length > SHOUTING_MAX_LETTERS) return false
        if (!hasSpace && letters.length > GLUED_MAX_LETTERS && uppercaseRatio > GLUED_UPPERCASE_RATIO) return false
        return true
    }

    private fun String.toAmount(): Double {
        val digits = replace(',', '.').replace(nonAmountRegex, "")
        val dot = digits.indexOf('.')
        val singleDot = if (dot == -1) digits else digits.take(dot + 1) + digits.drop(dot + 1).replace(".", "")
        return singleDot.toDoubleOrNull() ?: 0.0
    }

    private fun Double.roundToHundredths(): Double = (this * 100).roundToLong() / 100.0

    private data class NumberToken(val value: Double, val start: Int)

    private data class Columns(
        val quantityStart: Int,
        val quantity: Double,
        val price: Double,
        val total: Double,
    )

    private companion object {
        const val HEADER_MAX_NUMBERS = 4
        const val TOTAL_TOLERANCE = 0.08
        const val MIN_ITEM_PRICE = 0.5
        const val MIN_ITEM_TOTAL = 1.0
        const val SHOUTING_MAX_LETTERS = 4
        const val GLUED_MAX_LETTERS = 6
        const val GLUED_UPPERCASE_RATIO = 0.75

        val quantityRange = 0.01..99.0
        val knownUppercaseItems = setOf("КОМБО")

        val numberRegex = Regex("""\d+(?:[.,]\d+)?""")
        val whitespaceRegex = Regex("""\s+""")
        val nonAmountRegex = Regex("""[^\d.]""")
        val leadingIndexRegex = Regex("""^\s*\d+\s+(?=\p{L})""")
        val leadingOcrNoiseRegex = Regex("""^[EЕ]{1,2}(?=[A-ZА-Я]?[a-zа-я])""")
        val leadingNonLetterRegex = Regex("""^[^\p{L}]+""")
        val disallowedCharsRegex = Regex("""[^\p{L}\p{N}\s'"().,xX-]+""")
        val noiseRegex = Regex(
            "(кассир|касса|чек|фиск|инн|терминал|налич|карта|оплат|итого|принято|сдача|адрес|тел|заказ|" +
                "кабина|официант|открыто|спасибо|дата|зал)",
            RegexOption.IGNORE_CASE,
        )
        val headerRegex = Regex("(наименование|блюда|кол|цена|сумма)", RegexOption.IGNORE_CASE)
        val footerRegex = Regex(
            "(итого|оплат|принято|сдача|спасибо|кассир|обслуж|зал/кабина|к\\s*оплате)",
            RegexOption.IGNORE_CASE,
        )
        val serviceRegex = Regex("(обслуж|service|сервис)", RegexOption.IGNORE_CASE)
        val totalRegex = Regex("(итого|к\\s*оплате|всего|total)", RegexOption.IGNORE_CASE)
        val unitRegex = Regex("""(шт|кг|гр|порц|[xхXХ*=])""", RegexOption.IGNORE_CASE)
        val misreadAmountRegex = Regex("""(?<!\S)[\dOoОоlI|]+[.,][\dOoОо]{2}(?!\S)""")
        val digitLookalikes = mapOf(
            'O' to '0',
            'o' to '0',
            'О' to '0',
            'о' to '0',
            'l' to '1',
            'I' to '1',
            '|' to '1',
        )
    }
}
