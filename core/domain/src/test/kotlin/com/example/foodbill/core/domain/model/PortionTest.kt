package com.example.foodbill.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PortionTest {

    @Test
    fun `non positive values fall back to default portion`() {
        assertEquals(Portion.Default, Portion.of(0.0))
        assertEquals(Portion.Default, Portion.of(-2.0))
        assertEquals(Portion.Default, Portion.of(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `small values are raised to minimum portion`() {
        assertEquals(0.25, Portion.of(0.1).value, 0.0)
    }

    @Test
    fun `decreasing never goes below a half`() {
        assertEquals(Portion.Half, Portion.Half.decreased())
        assertFalse(Portion.Half.canDecrease)
        assertEquals(Portion.of(0.25), Portion.of(0.25).decreased())
    }

    @Test
    fun `steps change portion by a half`() {
        assertEquals(1.5, Portion.Default.increased().value, 0.0)
        assertEquals(0.5, Portion.Default.decreased().value, 0.0)
    }
}
