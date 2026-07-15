package com.example.foobillcalculator

import com.example.foobillcalculator.data.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class ReceiptParserTest {
    @Test
    fun parsesReceiptWithQuantityAndTotalColumns() {
        val text = """
            Блюда Кол-во Сумма
            Дата 14.07.2026 12:05
            Шакароб 2,00 40,00
            Кавурдок 1,00 25,00
            шакароб 0,75 2,00 30,00
            картошка привозн. 1,00 15,00
            соус чесночный 2. 1,00 3,00
            5 Hanif burger 2. 1,00 26,00
            3 Бургер 4x сыра. 1,00 25,00
            КОМБО 2,00 20,00
            EBonaqua 1л 2,00 10,00
            EENpMHH'TQ 1,00 94,00
            Итого к оплате: 194,00
        """.trimIndent()

        val items = ReceiptParser.parseItems(text)

        assertEquals(9, items.size)
        assertTrue(items.any { it.name == "Шакароб" && it.quantity == 2.0 && it.price == 20.0 })
        assertTrue(items.any { it.name == "шакароб 0,75" && it.quantity == 2.0 && it.price == 15.0 })
        assertTrue(items.any { it.name == "Hanif burger 2" && it.total == 26.0 })
        assertTrue(items.none { it.name.contains("Дата", ignoreCase = true) })
        assertTrue(items.none { it.name.contains("EEN", ignoreCase = true) })
        assertTrue(items.any { it.name == "Bonaqua 1л" && it.price == 5.0 })
    }

    @Test
    fun parsesReceiptWithQuantityPriceAndTotalColumns() {
        val text = """
            Наименование Кол Цена Сумма
            Чой сиёх 2 2 4
            Нон (Фатир) 0,5 1 4 4
            Нон (Фатир) 1 1 8 8
            Фри 0,5п 6 5 30
            Гуляш 0,5п 1 14 14
            Котлети "Киевский" 2 14 28
            Гриль 1 кг 100 гр 0,25 3 13,75 41,25
            За обслуживание 12.93
            К оплате: 142,18
        """.trimIndent()

        val items = ReceiptParser.parseItems(text)
        val service = ReceiptParser.parseServiceCharge(text)

        assertEquals(7, items.size)
        assertTrue(items.toString(), items.any { it.name == "Чой сиёх" && it.quantity == 2.0 && it.price == 2.0 })
        assertTrue(items.toString(), items.any { it.name == "Гриль 1 кг 100 гр 0,25" && it.quantity == 3.0 && it.total == 41.25 })
        assertEquals(12.93, service, 0.001)
    }

    @Test
    fun parsesMojibakeOcrText() {
        val text = """
            Блюда Кол-во Сумма
            Шакароб 2,00 40,00
            Кавурдок 1,00 25,00
            Итого к оплате: 65,00
        """.trimIndent()
        val windows1251Broken = String(text.toByteArray(StandardCharsets.UTF_8), Charset.forName("windows-1251"))
        val isoBroken = String(text.toByteArray(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1)

        listOf(windows1251Broken, isoBroken).forEach { brokenText ->
            val items = ReceiptParser.parseItems(brokenText)

            assertEquals(brokenText, 2, items.size)
            assertTrue(items.any { it.name == "Шакароб" && it.price == 20.0 })
            assertTrue(items.any { it.name == "Кавурдок" && it.price == 25.0 })
        }
    }
}
