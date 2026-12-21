package com.example.foodbill.core.domain.model

object DecimalInput {
    private val lookalikes = mapOf(
        'О' to '0',
        'о' to '0',
        'O' to '0',
        'o' to '0',
        'I' to '1',
        'l' to '1',
        ',' to '.',
    )
    private val nonNumeric = Regex("""[^\d.-]""")

    fun parse(raw: String): Double? =
        raw.map { lookalikes[it] ?: it }
            .joinToString("")
            .replace(nonNumeric, "")
            .toDoubleOrNull()
            ?.takeIf(Double::isFinite)

    fun toMoney(raw: String): Money = Money.fromMajor(parse(raw) ?: 0.0)

    fun toPortion(raw: String): Portion = Portion.of(parse(raw) ?: 0.0)
}
