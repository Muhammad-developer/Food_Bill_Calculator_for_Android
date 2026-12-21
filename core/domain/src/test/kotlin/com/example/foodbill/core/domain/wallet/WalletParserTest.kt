package com.example.foodbill.core.domain.wallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WalletParserTest {

    @Test
    fun `recognizes provider by short prefix`() {
        val wallet = WalletParser.parse("ЭО 921234567")!!

        assertEquals(WalletProvider.EskhataOnline, wallet.provider)
        assertEquals("Эсхата Онлайн", wallet.title)
        assertEquals("921234567", wallet.number)
        assertEquals("92 123 45 67", wallet.formattedNumber)
        assertEquals("ЭО", wallet.badge)
    }

    @Test
    fun `round trips through saved input`() {
        val wallet = WalletParser.parse("Спитамен 931112233")!!

        assertEquals(wallet, WalletParser.parse(wallet.toInput()))
        assertEquals("СП", wallet.badge)
        assertEquals("МБ", WalletParser.parse("Мой банк 900112233")!!.badge)
    }

    @Test
    fun `accepts separators, country code and other providers`() {
        assertEquals(WalletProvider.DushanbeCity, WalletParser.parse("дс: +992 92-123-45-67")!!.provider)
        assertEquals("921234567", WalletParser.parse("дс: +992 92-123-45-67")!!.number)
        assertEquals(WalletProvider.Alif, WalletParser.parse("Alif 931112233")!!.provider)
        assertEquals(WalletProvider.KortiMilli, WalletParser.parse("КМ 1234 5678 9012 3456")!!.provider)
        assertEquals("1234 5678 9012 3456", WalletParser.parse("КМ 1234 5678 9012 3456")!!.formattedNumber)
    }

    @Test
    fun `keeps unknown label and allows number only`() {
        val custom = WalletParser.parse("Мой банк 900112233")!!
        assertNull(custom.provider)
        assertEquals("Мой банк", custom.title)

        val bare = WalletParser.parse("900112233")!!
        assertNull(bare.title)
    }

    @Test
    fun `rejects input without enough digits`() {
        assertNull(WalletParser.parse("ЭО"))
        assertNull(WalletParser.parse("ДС 123"))
    }
}
