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

        val printedService = parseServiceCharge(lines)
        val total = parseTotal(lines)
        val printedSubtotal = parseSubtotal(lines)
        val serviceCharge = printedService.takeIf { it.isPositive }
            ?: total?.let { paid -> printedSubtotal?.let { paid - it } }?.takeIf { it.isPositive }
            ?: Money.Zero
        val subtotal = printedSubtotal ?: total?.let { it - serviceCharge }?.takeIf { it.isPositive }
        return ParsedReceipt(
            text = text,
            items = reconcile(parseRows(lines), subtotal),
            serviceCharge = serviceCharge,
            total = total,
        )
    }

    private fun parseRows(lines: List<String>): List<Row> {
        val seenNames = mutableSetOf<String>()
        val table = tableLines(lines)
        val priceColumn = lines.any { headerRegex.containsMatchIn(it) && priceHeaderRegex.containsMatchIn(it) }
        val rows = mutableListOf<Row>()
        var index = 0
        while (index < table.size) {
            val line = table[index]
            val next = table.getOrNull(index + 1)
            val row = parseLine(line, priceColumn)
                ?: next?.takeIf { isNameOnly(line) && isNumbersOnly(it) }?.let { parseLine("$line $it", priceColumn) }
                    ?.also { index++ }
            if (row != null && seenNames.add(row.name.lowercase())) rows += row
            index++
        }
        return rows
    }

    private fun reconcile(rows: List<Row>, subtotal: Money?): List<ReceiptItem> {
        val ambiguous = rows.indices.filter { rows[it].alternative != null }
        val chosen = rows.map { it.total }.toMutableList()
        val target = subtotal?.minorUnits
        if (target != null && ambiguous.size in 1..MAX_RECONCILED_ROWS) {
            val fixedSum = rows.indices.filterNot { it in ambiguous }.sumOf { rows[it].total.minorUnits }
            val combination = (0 until (1 shl ambiguous.size)).firstOrNull { mask ->
                fixedSum + ambiguous.withIndex().sumOf { (bit, row) ->
                    val candidate = if (mask and (1 shl bit) != 0) rows[row].alternative!! else rows[row].total
                    candidate.minorUnits
                } == target
            }
            combination?.let { mask ->
                ambiguous.forEachIndexed { bit, row ->
                    if (mask and (1 shl bit) != 0) chosen[row] = rows[row].alternative!!
                }
            }
        }
        return rows.mapIndexed { index, row ->
            val total = chosen[index]
            ReceiptItem(
                name = row.name,
                quantity = row.quantity,
                price = Money.fromMajor(total.minorUnits / MINOR_PER_MAJOR / row.quantity),
                total = total,
            )
        }
    }

    private fun isNameOnly(line: String): Boolean =
        line.any(Char::isLetter) && numberRegex.findAll(line).count() < 2 &&
            !noiseRegex.containsMatchIn(line) && !serviceRegex.containsMatchIn(line)

    private fun isNumbersOnly(line: String): Boolean =
        numberRegex.findAll(line).count() >= 2 && line.replace(unitRegex, "").none(Char::isLetter)

    private fun parseServiceCharge(lines: List<String>): Money =
        Money.fromMajor(summaryAmount(lines, serviceRegex) ?: 0.0)

    private fun parseTotal(lines: List<String>): Money? =
        summaryAmount(lines, totalRegex, exclude = serviceRegex)?.takeIf { it > 0.0 }?.let(Money::fromMajor)

    private fun parseSubtotal(lines: List<String>): Money? =
        summaryAmount(lines, subtotalRegex, exclude = serviceRegex)?.takeIf { it > 0.0 }?.let(Money::fromMajor)

    private fun summaryAmount(lines: List<String>, label: Regex, exclude: Regex? = null): Double? =
        lines.indices
            .filter { label.containsMatchIn(lines[it]) && exclude?.containsMatchIn(lines[it]) != true }
            .mapNotNull { index ->
                trailingAmount(lines[index])
                    ?: lines.getOrNull(index + 1)?.takeIf { it.none(Char::isLetter) }?.let(::trailingAmount)
            }
            .maxOrNull()

    private fun trailingAmount(line: String): Double? {
        splitDecimalRegex.find(line)?.let { return "${it.groupValues[1]}.${it.groupValues[2]}".toAmount() }
        return numberRegex.findAll(line).lastOrNull()?.value?.toAmount()?.takeIf { it > 0.0 }
    }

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

    private fun parseLine(line: String, priceColumn: Boolean): Row? {
        if (serviceRegex.containsMatchIn(line) || noiseRegex.containsMatchIn(line)) return null
        if (headerRegex.containsMatchIn(line) && numberRegex.findAll(line).count() < 2) return null

        val tokens = numberRegex.findAll(line)
            .map { NumberToken(value = it.value.toAmount(), start = it.range.first, text = it.value) }
            .filter { it.value > 0.0 }
            .toList()
        if (tokens.size < 2) return null

        val columns = pickColumns(tokens, priceColumn) ?: return null
        val name = cleanName(LookalikeLetters.toCyrillic(line.substring(0, columns.quantityStart)))

        if (!isValidItemName(name)) return null
        if (columns.price < MIN_ITEM_PRICE && columns.total < MIN_ITEM_TOTAL) return null

        val total = Money.fromMajor(columns.total)
        val computed = Money.fromMajor(columns.quantity * columns.price)
        return when {
            columns.twoColumns || computed == total -> Row(name, columns.quantity.roundToHundredths(), total, null)
            sameDigits(columns.totalText, computed) -> Row(name, columns.quantity.roundToHundredths(), computed, null)
            else -> Row(name, columns.quantity.roundToHundredths(), computed, total)
        }
    }

    private fun pickColumns(tokens: List<NumberToken>, priceColumn: Boolean): Columns? {
        if (tokens.size >= 3) {
            val (quantity, price, total) = tokens.takeLast(3)
            val consistent = abs(quantity.value * price.value - total.value) <= max(1.0, total.value * TOTAL_TOLERANCE)
            if (quantity.value in quantityRange && price.value > 0.0 && (priceColumn || consistent)) {
                return Columns(quantity.start, quantity.value, price.value, total.value, total.text, twoColumns = false)
            }
        }

        val (quantity, total) = tokens.takeLast(2)
        if (quantity.value !in quantityRange) return null
        return Columns(
            quantity.start,
            quantity.value,
            total.value / quantity.value,
            total.value,
            total.text,
            twoColumns = true,
        )
    }

    private fun sameDigits(text: String, amount: Money): Boolean {
        val digits = text.filter(Char::isDigit).trimStart('0')
        val expected = amount.toDecimalString().filter(Char::isDigit).trimEnd('0').trimStart('0')
        return digits.isNotEmpty() && digits.trimEnd('0') == expected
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

    private data class NumberToken(val value: Double, val start: Int, val text: String)

    private data class Columns(
        val quantityStart: Int,
        val quantity: Double,
        val price: Double,
        val total: Double,
        val totalText: String,
        val twoColumns: Boolean,
    )

    private data class Row(val name: String, val quantity: Double, val total: Money, val alternative: Money?)

    private companion object {
        const val HEADER_MAX_NUMBERS = 4
        const val TOTAL_TOLERANCE = 0.08
        const val MAX_RECONCILED_ROWS = 12
        const val MINOR_PER_MAJOR = 100.0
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
        val priceHeaderRegex = Regex("цена", RegexOption.IGNORE_CASE)
        val footerRegex = Regex(
            "(итого|оплат|принято|сдача|спасибо|кассир|обслуж|зал/кабина|к\\s*оплате)",
            RegexOption.IGNORE_CASE,
        )
        val serviceRegex = Regex("(обслуж|service|сервис)", RegexOption.IGNORE_CASE)
        val totalRegex = Regex("(итого|к\\s*оплате|оплачено|всего|total)", RegexOption.IGNORE_CASE)
        val subtotalRegex = Regex("(зал\\s*/|подытог|сумма\\s+заказа|без\\s+обслуж)", RegexOption.IGNORE_CASE)
        val splitDecimalRegex = Regex("""(?<![\d.,])(\d+)\s(\d{1,2})\s*\W?$""")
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
