package com.example.foodbill.core.domain.format

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayFormatTest {

    @Test
    fun `quantity drops trailing zeros and uses comma`() {
        assertEquals("1", DisplayFormat.quantity(1.0))
        assertEquals("0,25", DisplayFormat.quantity(0.25))
        assertEquals("10", DisplayFormat.quantity(10.0))
        assertEquals("1,33", DisplayFormat.quantity(1.333))
    }

    @Test
    fun `initials take first letters of two words`() {
        assertEquals("МВ", DisplayFormat.initials("Мухаммад  Вафоев"))
        assertEquals("С", DisplayFormat.initials("Сохибчон"))
        assertEquals("", DisplayFormat.initials("  "))
    }
}
