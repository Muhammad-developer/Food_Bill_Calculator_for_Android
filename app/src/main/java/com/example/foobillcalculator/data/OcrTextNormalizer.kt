package com.example.foobillcalculator.data

import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale

object OcrTextNormalizer {
    private val windows1251: Charset = Charset.forName("windows-1251")
    private val windows1252: Charset = Charset.forName("windows-1252")
    private val receiptWords = listOf(
        "блюда",
        "наименование",
        "кол",
        "цена",
        "сумма",
        "итого",
        "оплат",
        "чек",
        "дата",
        "кассир",
        "заказ",
        "обслуж",
        "шакароб",
        "бургер",
        "комбо",
        "нон",
        "фри",
        "гуляш",
    )

    fun normalize(text: String): String {
        val candidates = buildList {
            add(text)
            add(redecode(text, windows1251))
            add(redecode(text, StandardCharsets.ISO_8859_1))
            add(redecode(text, windows1252))
        }.distinct()

        return candidates.maxBy(::score)
    }

    private fun redecode(value: String, sourceCharset: Charset): String {
        return runCatching {
            String(value.toByteArray(sourceCharset), StandardCharsets.UTF_8)
        }.getOrDefault(value)
    }

    private fun score(value: String): Int {
        val lower = value.lowercase(Locale.ROOT)
        val cyrillicLetters = value.count { it in '\u0400'..'\u04FF' }
        val latinLetters = value.count { it in 'A'..'Z' || it in 'a'..'z' }
        val replacementChars = value.count { it == '\uFFFD' }
        val mojibakeMarkers = value.count { it in mojibakeChars }
        val wordScore = receiptWords.count { lower.contains(it) } * 80

        return wordScore + cyrillicLetters * 3 + latinLetters - replacementChars * 100 - mojibakeMarkers * 8
    }

    private val mojibakeChars = setOf(
        'Ð',
        'Ñ',
        'Â',
        'ð',
        'ñ',
        'Р',
        'С',
        'Ђ',
        'Ѓ',
        'Њ',
        'Ћ',
        'Ќ',
        'Џ',
        '�',
    )
}
