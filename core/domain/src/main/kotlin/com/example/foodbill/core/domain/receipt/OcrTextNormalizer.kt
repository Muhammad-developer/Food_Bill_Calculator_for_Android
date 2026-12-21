package com.example.foodbill.core.domain.receipt

import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale

internal object OcrTextNormalizer {
    private val sourceCharsets: List<Charset> = listOf(
        Charset.forName("windows-1251"),
        StandardCharsets.ISO_8859_1,
        Charset.forName("windows-1252"),
    )
    private val receiptWords = listOf(
        "блюда", "наименование", "кол", "цена", "сумма", "итого", "оплат", "чек", "дата",
        "кассир", "заказ", "обслуж", "шакароб", "бургер", "комбо", "нон", "фри", "гуляш",
    )
    private val mojibakeChars = setOf('Ð', 'Ñ', 'Â', 'ð', 'ñ', 'Р', 'С', 'Ђ', 'Ѓ', 'Њ', 'Ћ', 'Ќ', 'Џ', '\uFFFD')
    private val cyrillicRange = '\u0400'..'\u04FF'

    private const val RECEIPT_WORD_WEIGHT = 80
    private const val CYRILLIC_WEIGHT = 3
    private const val REPLACEMENT_PENALTY = 100
    private const val MOJIBAKE_PENALTY = 8

    fun normalize(text: String): String =
        (listOf(text) + sourceCharsets.map { text.redecodedFrom(it) })
            .distinct()
            .maxBy(::score)

    private fun String.redecodedFrom(charset: Charset): String =
        runCatching { String(toByteArray(charset), StandardCharsets.UTF_8) }.getOrDefault(this)

    private fun score(value: String): Int {
        val lower = value.lowercase(Locale.ROOT)
        val wordScore = receiptWords.count(lower::contains) * RECEIPT_WORD_WEIGHT
        val cyrillic = value.count { it in cyrillicRange }
        val latin = value.count { it in 'A'..'Z' || it in 'a'..'z' }
        val replacements = value.count { it == '\uFFFD' }
        val mojibake = value.count { it in mojibakeChars }

        return wordScore + cyrillic * CYRILLIC_WEIGHT + latin -
            replacements * REPLACEMENT_PENALTY - mojibake * MOJIBAKE_PENALTY
    }
}
