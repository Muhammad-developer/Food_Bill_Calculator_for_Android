package com.example.foodbill.core.domain.receipt

internal object LookalikeLetters {
    private val latinToCyrillic = mapOf(
        'A' to 'А', 'B' to 'В', 'C' to 'С', 'E' to 'Е', 'H' to 'Н', 'K' to 'К', 'M' to 'М', 'O' to 'О',
        'P' to 'Р', 'T' to 'Т', 'X' to 'Х', 'Y' to 'У', 'a' to 'а', 'c' to 'с', 'e' to 'е', 'o' to 'о',
        'p' to 'р', 'x' to 'х', 'y' to 'у', 'n' to 'п', 'r' to 'г', 'u' to 'и',
    )
    private val wordRegex = Regex("""\p{L}+""")
    private val cyrillicRange = '\u0400'..'\u04FF'

    fun toCyrillic(text: String): String {
        if (text.none { it in cyrillicRange }) return text
        return wordRegex.replace(text) { match ->
            val word = match.value
            if (word.all { it in latinToCyrillic }) word.map { latinToCyrillic.getValue(it) }.joinToString("") else word
        }
    }
}
