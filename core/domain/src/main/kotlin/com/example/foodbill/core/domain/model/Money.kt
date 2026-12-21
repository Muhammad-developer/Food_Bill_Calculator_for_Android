package com.example.foodbill.core.domain.model

import java.math.BigDecimal
import kotlin.math.roundToLong

@JvmInline
value class Money(val minorUnits: Long) : Comparable<Money> {

    val isPositive: Boolean get() = minorUnits > 0

    operator fun plus(other: Money): Money = Money(minorUnits + other.minorUnits)

    operator fun minus(other: Money): Money = Money(minorUnits - other.minorUnits)

    operator fun times(portion: Portion): Money = Money((minorUnits * portion.value).roundToLong())

    fun dividedBy(parts: Int): Money =
        if (parts > 0) Money((minorUnits.toDouble() / parts).roundToLong()) else Zero

    fun splitEvenly(parts: Int): List<Money> {
        if (parts <= 0) return emptyList()
        val base = minorUnits / parts
        val remainder = minorUnits % parts
        return List(parts) { index -> Money(base + if (index < remainder) 1 else 0) }
    }

    fun coerceAtLeastZero(): Money = if (minorUnits < 0) Zero else this

    fun toDecimalString(): String = BigDecimal.valueOf(minorUnits, SCALE).toPlainString()

    override fun compareTo(other: Money): Int = minorUnits.compareTo(other.minorUnits)

    companion object {
        private const val SCALE = 2
        private const val MINOR_UNITS_PER_MAJOR = 100

        val Zero = Money(0)

        fun fromMajor(amount: Double): Money =
            if (amount.isFinite()) Money((amount * MINOR_UNITS_PER_MAJOR).roundToLong()) else Zero
    }
}

fun Iterable<Money>.sum(): Money = fold(Money.Zero, Money::plus)
