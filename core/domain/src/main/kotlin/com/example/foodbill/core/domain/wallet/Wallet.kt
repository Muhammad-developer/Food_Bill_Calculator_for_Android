package com.example.foodbill.core.domain.wallet

import com.example.foodbill.core.domain.format.DisplayFormat

data class Wallet(
    val provider: WalletProvider?,
    val label: String?,
    val number: String,
) {
    val title: String? get() = provider?.title ?: label

    val badge: String get() = provider?.shortLabel ?: label?.let(DisplayFormat::initials).orEmpty()

    fun toInput(): String = listOfNotNull(title, number).joinToString(" ")

    val formattedNumber: String
        get() = when (number.length) {
            PHONE_LENGTH -> listOf(number.take(2), number.substring(2, 5), number.substring(5, 7), number.takeLast(2))
                .joinToString(" ")
            CARD_LENGTH -> number.chunked(CARD_GROUP).joinToString(" ")
            else -> number
        }

    private companion object {
        const val PHONE_LENGTH = 9
        const val CARD_LENGTH = 16
        const val CARD_GROUP = 4
    }
}
