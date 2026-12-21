package com.example.foodbill.core.domain.format

import java.math.BigDecimal
import java.math.RoundingMode

object DisplayFormat {
    private const val FRACTION_DIGITS = 2
    private val whitespace = Regex("""\s+""")

    fun quantity(value: Double): String =
        BigDecimal.valueOf(value)
            .setScale(FRACTION_DIGITS, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')

    fun initials(name: String): String =
        name.split(whitespace)
            .filter(String::isNotBlank)
            .take(2)
            .joinToString("") { it.first().uppercase() }
}
