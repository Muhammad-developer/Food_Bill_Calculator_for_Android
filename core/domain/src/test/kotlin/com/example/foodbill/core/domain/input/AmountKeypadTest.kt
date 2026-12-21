package com.example.foodbill.core.domain.input

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountKeypadTest {

    private fun typed(keys: String): String = keys.fold("") { current, key -> AmountKeypad.type(current, key) }

    @Test
    fun `builds price and count`() {
        assertEquals("12×3", typed("12×3"))
        assertEquals("2.5×4", typed("2.5×4"))
    }

    @Test
    fun `ignores invalid keys`() {
        assertEquals("", typed("×"))
        assertEquals("0.5", typed(".5."))
        assertEquals("12×3", typed("12××.3"))
        assertEquals("12×5", typed("12×05"))
        assertEquals("7", typed("07"))
    }

    @Test
    fun `erases last key`() {
        assertEquals("12×", AmountKeypad.erase("12×3"))
        assertEquals("", AmountKeypad.erase(""))
    }
}
