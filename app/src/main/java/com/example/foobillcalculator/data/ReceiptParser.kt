package com.example.foobillcalculator.data

import com.example.foobillcalculator.model.ReceiptCandidate
import kotlin.math.abs
import kotlin.math.max

object ReceiptParser {
    private val numberRegex = Regex("""\d+(?:[.,]\d+)?""")
    private val noiseRegex = Regex(
        pattern = "(кассир|касса|чек|фиск|инн|терминал|налич|карта|оплат|итого|принято|сдача|адрес|тел|заказ|кабина|официант|открыто|спасибо|дата|зал)",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val headerRegex = Regex(
        pattern = "(наименование|блюда|кол|цена|сумма)",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val footerRegex = Regex(
        pattern = "(итого|оплат|принято|сдача|спасибо|кассир|обслуж|зал/кабина|к\\s*оплате)",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val serviceRegex = Regex("(обслуж|service|сервис)", RegexOption.IGNORE_CASE)
    private val knownUppercaseItems = setOf("КОМБО")

    fun parseItems(text: String): List<ReceiptCandidate> {
        val seen = linkedSetOf<String>()

        return tableLines(OcrTextNormalizer.normalize(text))
            .mapNotNull(::parseLine)
            .filter { candidate ->
                val key = candidate.name.lowercase()
                seen.add(key)
            }
            .toList()
    }

    fun parseServiceCharge(text: String): Double {
        return OcrTextNormalizer.normalize(text)
            .lineSequence()
            .map(::normalizeLine)
            .filter { serviceRegex.containsMatchIn(it) }
            .map { line -> numberRegex.findAll(line).map { it.value.toMoney() }.maxOrNull() ?: 0.0 }
            .maxOrNull()
            ?.roundMoney()
            ?: 0.0
    }

    private fun tableLines(text: String): List<String> {
        val lines = text
            .lineSequence()
            .map(::normalizeLine)
            .filter { it.isNotBlank() }
            .toList()

        val headerIndex = lines.indexOfFirst { line ->
            headerRegex.containsMatchIn(line) && numberRegex.findAll(line).count() < 4
        }

        if (headerIndex == -1) {
            return lines
        }

        return lines
            .drop(headerIndex + 1)
            .takeWhile { line -> !footerRegex.containsMatchIn(line) }
            .filterNot { line -> line.all { char -> char == '-' || char == '.' || char == '_' || char.isWhitespace() } }
    }

    private fun parseLine(line: String): ReceiptCandidate? {
        if (serviceRegex.containsMatchIn(line)) return null
        if (noiseRegex.containsMatchIn(line)) return null
        if (headerRegex.containsMatchIn(line) && numberRegex.findAll(line).count() < 2) return null

        val tokens = numberRegex.findAll(line)
            .map { match ->
                NumberToken(
                    raw = match.value,
                    value = match.value.toMoney(),
                    start = match.range.first,
                    end = match.range.last + 1,
                )
            }
            .filter { it.value > 0.0 }
            .toList()

        if (tokens.size < 2) return null

        val columns = pickColumns(tokens) ?: return null
        val itemName = cleanName(line.substring(0, columns.quantityToken.start))

        if (!isValidItemName(itemName)) return null
        if (columns.price <= 0.0 || columns.total <= 0.0 || columns.quantity <= 0.0) return null
        if (columns.price < 0.5 && columns.total < 1.0) return null

        return ReceiptCandidate(
            name = itemName,
            quantity = columns.quantity.roundQuantity(),
            price = columns.price.roundMoney(),
            total = columns.total.roundMoney(),
        )
    }

    private fun pickColumns(tokens: List<NumberToken>): Columns? {
        if (tokens.size >= 3) {
            val quantityToken = tokens[tokens.lastIndex - 2]
            val priceToken = tokens[tokens.lastIndex - 1]
            val totalToken = tokens.last()
            val quantity = quantityToken.value
            val price = priceToken.value
            val total = totalToken.value
            val expected = quantity * price
            val allowedDiff = max(1.0, total * 0.08)

            if (quantity in 0.01..99.0 && price > 0.0 && total > 0.0 && abs(expected - total) <= allowedDiff) {
                return Columns(
                    quantityToken = quantityToken,
                    quantity = quantity,
                    price = price,
                    total = total,
                )
            }
        }

        val quantityToken = tokens[tokens.lastIndex - 1]
        val totalToken = tokens.last()
        val quantity = quantityToken.value
        val total = totalToken.value

        if (quantity in 0.01..99.0 && total > 0.0) {
            return Columns(
                quantityToken = quantityToken,
                quantity = quantity,
                price = total / quantity,
                total = total,
            )
        }

        return null
    }

    private fun normalizeLine(line: String): String {
        return line
            .replace('×', 'x')
            .replace('—', '-')
            .replace('–', '-')
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    private fun cleanName(value: String): String {
        return value
            .replace(Regex("""^\s*\d+\s+(?=\p{L})"""), "")
            .replace(Regex("""^[EЕ]{1,2}(?=[A-ZА-Я]?[a-zа-я])"""), "")
            .replace(Regex("""^[^\p{L}]+"""), "")
            .replace(Regex("""[^\p{L}\p{N}\s'"().,xX-]+"""), " ")
            .replace("\\s+".toRegex(), " ")
            .trim(' ', '.', '-', ',')
    }

    private fun isValidItemName(name: String): Boolean {
        if (name.length < 2 || name.none(Char::isLetter)) return false
        if (noiseRegex.containsMatchIn(name) || footerRegex.containsMatchIn(name)) return false

        val letters = name.filter(Char::isLetter)
        if (letters.length < 2) return false

        val normalizedUpper = name.uppercase()
        if (knownUppercaseItems.any { normalizedUpper == it }) return true

        val uppercaseCount = letters.count { it.isUpperCase() }
        val hasLowercase = letters.any { it.isLowerCase() }
        val hasSpace = name.any(Char::isWhitespace)

        if (!hasLowercase && letters.length > 4) return false
        if (!hasSpace && letters.length > 6 && uppercaseCount.toDouble() / letters.length > 0.75) return false

        return true
    }

    private fun String.toMoney(): Double {
        val normalized = replace(',', '.')
            .replace(Regex("""[^\d.]"""), "")
        val firstDot = normalized.indexOf('.')
        val singleDecimal = if (firstDot == -1) {
            normalized
        } else {
            normalized.take(firstDot + 1) + normalized.drop(firstDot + 1).replace(".", "")
        }

        return singleDecimal.toDoubleOrNull() ?: 0.0
    }

    private fun Double.roundMoney(): Double = kotlin.math.round(this * 100.0) / 100.0

    private fun Double.roundQuantity(): Double = kotlin.math.round(this * 100.0) / 100.0

    private data class NumberToken(
        val raw: String,
        val value: Double,
        val start: Int,
        val end: Int,
    )

    private data class Columns(
        val quantityToken: NumberToken,
        val quantity: Double,
        val price: Double,
        val total: Double,
    )
}
