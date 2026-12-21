package com.example.foodbill.core.domain.wallet

object WalletParser {
    private const val MIN_DIGITS = 6
    private const val COUNTRY_CODE = "992"
    private const val LOCAL_PHONE_LENGTH = 9
    private val numberRegex = Regex("""\+?\d[\d\s()-]*\d""")

    fun parse(raw: String): Wallet? {
        val match = numberRegex.findAll(raw).maxByOrNull { it.value.count(Char::isDigit) } ?: return null
        val digits = match.value.filter(Char::isDigit).let(::stripCountryCode)
        if (digits.length < MIN_DIGITS) return null

        val label = raw.removeRange(match.range).trim().trim(':', '-', '—', ',', '.').trim().takeIf(String::isNotEmpty)
        val provider = label?.let(WalletProvider::find)
        return Wallet(provider = provider, label = if (provider == null) label else null, number = digits)
    }

    private fun stripCountryCode(digits: String): String =
        if (digits.length == COUNTRY_CODE.length + LOCAL_PHONE_LENGTH && digits.startsWith(COUNTRY_CODE)) {
            digits.drop(COUNTRY_CODE.length)
        } else {
            digits
        }
}
