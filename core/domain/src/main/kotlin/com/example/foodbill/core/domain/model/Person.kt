package com.example.foodbill.core.domain.model

data class Person(
    val id: Long,
    val name: String,
) {
    companion object {
        private val whitespace = Regex("""\s+""")

        fun normalizeName(raw: String): String? =
            raw.replace(whitespace, " ").trim().takeIf(String::isNotEmpty)
    }
}
