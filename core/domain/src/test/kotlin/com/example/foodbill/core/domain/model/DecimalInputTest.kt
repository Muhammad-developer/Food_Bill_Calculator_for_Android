package com.example.foodbill.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DecimalInputTest {

    @Test
    fun `parses comma separated decimals and lookalike letters`() {
        assertEquals(12.5, DecimalInput.parse("12,5")!!, 0.0)
        assertEquals(10.0, DecimalInput.parse("1О смн")!!, 0.0)
    }

    @Test
    fun `returns null for blank input`() {
        assertNull(DecimalInput.parse(""))
        assertNull(DecimalInput.parse("abc"))
    }

    @Test
    fun `converts to money and portion`() {
        assertEquals(Money(1250), DecimalInput.toMoney("12.5"))
        assertEquals(Money.Zero, DecimalInput.toMoney(""))
        assertEquals(Portion.Default, DecimalInput.toPortion(""))
    }
}
