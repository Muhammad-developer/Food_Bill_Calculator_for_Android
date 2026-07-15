package com.example.foobillcalculator.model

import java.util.Locale

fun parseDecimalInput(value: String): Double {
    val normalized = value
        .replace('О', '0')
        .replace('о', '0')
        .replace('O', '0')
        .replace('o', '0')
        .replace('I', '1')
        .replace('l', '1')
        .replace(',', '.')
        .replace(Regex("""[^\d.-]"""), "")

    return normalized.toDoubleOrNull()?.safeMoney() ?: 0.0
}

fun formatMoney(value: Double): String {
    return String.format(Locale.US, "%.2f смн.", value.safeMoney())
}

fun formatPortion(value: Double): String {
    val rounded = kotlin.math.round(value.safeMoney() * 100.0) / 100.0
    val text = if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
    return text.replace('.', ',')
}

fun formatInputNumber(value: Double): String {
    val rounded = kotlin.math.round(value.safeMoney() * 100.0) / 100.0
    return if (rounded == 0.0) {
        ""
    } else if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}

fun initials(name: String): String {
    return name
        .split(Regex("""\s+"""))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString(separator = "") { part -> part.first().uppercase() }
}
