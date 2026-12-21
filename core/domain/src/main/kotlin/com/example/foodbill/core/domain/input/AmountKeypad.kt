package com.example.foodbill.core.domain.input

object AmountKeypad {
    const val TIMES = '×'
    const val DOT = '.'
    private const val MAX_LENGTH = 12

    fun type(current: String, key: Char): String {
        val countStarted = TIMES in current
        return when {
            current.length >= MAX_LENGTH -> current
            key == TIMES -> if (current.isEmpty() || countStarted || current.last() == DOT) current else current + TIMES
            key == DOT -> if (countStarted || DOT in current) current else current.ifEmpty { "0" } + DOT
            !key.isDigit() -> current
            countStarted && current.substringAfter(TIMES).isEmpty() && key == '0' -> current
            current == "0" -> key.toString()
            else -> current + key
        }
    }

    fun erase(current: String): String = current.dropLast(1)
}
