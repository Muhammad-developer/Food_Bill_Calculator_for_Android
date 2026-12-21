package com.example.foodbill.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    @Test
    fun `fromMajor rounds to minor units`() {
        assertEquals(Money(1235), Money.fromMajor(12.345))
        assertEquals(Money.Zero, Money.fromMajor(Double.NaN))
    }

    @Test
    fun `splitEvenly distributes remainder without losing minor units`() {
        val shares = Money(1000).splitEvenly(3)

        assertEquals(listOf(Money(334), Money(333), Money(333)), shares)
        assertEquals(Money(1000), shares.sum())
    }

    @Test
    fun `splitEvenly returns empty list for no parts`() {
        assertEquals(emptyList<Money>(), Money(1000).splitEvenly(0))
    }

    @Test
    fun `times applies portion with rounding`() {
        assertEquals(Money(750), Money(1000) * Portion.of(0.75))
        assertEquals(Money(1667), Money(3333) * Portion.of(0.5))
    }

    @Test
    fun `toDecimalString keeps two fraction digits`() {
        assertEquals("12.50", Money(1250).toDecimalString())
        assertEquals("0.05", Money(5).toDecimalString())
    }
}
