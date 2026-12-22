package com.example.foodbill.core.domain.receipt

import com.example.foodbill.core.domain.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class ReceiptTextParserTest {

    private val parser = ReceiptTextParser()

    @Test
    fun `parses receipt with quantity and total columns`() {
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

        val items = parser.parse(text).items

        assertEquals(9, items.size)
        assertTrue(items.any { it.name == "Шакароб" && it.quantity == 2.0 && it.price == Money.fromMajor(20.0) })
        assertTrue(items.any { it.name == "шакароб 0,75" && it.quantity == 2.0 && it.price == Money.fromMajor(15.0) })
        assertTrue(items.any { it.name == "Hanif burger 2" && it.total == Money.fromMajor(26.0) })
        assertTrue(items.none { it.name.contains("Дата", ignoreCase = true) })
        assertTrue(items.none { it.name.contains("EEN", ignoreCase = true) })
        assertTrue(items.any { it.name == "Bonaqua 1л" && it.price == Money.fromMajor(5.0) })
    }

    @Test
    fun `parses receipt with quantity price and total columns`() {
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

        val receipt = parser.parse(text)

        assertEquals(7, receipt.items.size)
        assertTrue(receipt.items.any { it.name == "Чой сиёх" && it.quantity == 2.0 && it.price == Money(200) })
        assertTrue(
            receipt.items.any { it.name == "Гриль 1 кг 100 гр 0,25" && it.quantity == 3.0 && it.total == Money(4125) },
        )
        assertEquals(Money(1293), receipt.serviceCharge)
    }

    @Test
    fun `repairs mojibake before parsing`() {
        val text = """
            Блюда Кол-во Сумма
            Шакароб 2,00 40,00
            Кавурдок 1,00 25,00
            Итого к оплате: 65,00
        """.trimIndent()
        val broken = listOf(
            String(text.toByteArray(StandardCharsets.UTF_8), Charset.forName("windows-1251")),
            String(text.toByteArray(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1),
        )

        broken.forEach { brokenText ->
            val receipt = parser.parse(brokenText)

            assertEquals(brokenText, 2, receipt.items.size)
            assertTrue(receipt.items.any { it.name == "Шакароб" && it.price == Money.fromMajor(20.0) })
            assertTrue(receipt.items.any { it.name == "Кавурдок" && it.price == Money.fromMajor(25.0) })
            assertTrue(receipt.text.startsWith("Блюда"))
        }
    }

    @Test
    fun `joins item names wrapped onto their own line`() {
        val text = """
            Наименование Кол Цена Сумма
            Шашлык из баранины
            2 x 35,00 70,00
            Салат свежий 1 12,00 12,00
            Итого: 82,00
        """.trimIndent()

        val receipt = parser.parse(text)

        assertEquals(listOf("Шашлык из баранины", "Салат свежий"), receipt.items.map { it.name })
        assertEquals(Money.fromMajor(35.0), receipt.items.first().price)
        assertEquals(Money.fromMajor(82.0), receipt.total)
    }

    @Test
    fun `fixes letters misread as digits inside amounts`() {
        val text = """
            Наименование Кол Цена Сумма
            Плов 2 1O,OO 2O,OO
            Самбуса 3 5,OO l5,OO
            Cola 0.5l 1 8,00 8,00
            Итого: 43,00
        """.trimIndent()

        val items = parser.parse(text).items

        assertTrue(items.toString(), items.any { it.name == "Плов" && it.total == Money.fromMajor(20.0) })
        assertTrue(items.toString(), items.any { it.name == "Самбуса" && it.total == Money.fromMajor(15.0) })
        assertTrue(items.toString(), items.any { it.name == "Cola 0.5l" && it.total == Money.fromMajor(8.0) })
    }

    @Test
    fun `total is absent when receipt has no total line`() {
        assertEquals(null, parser.parse("Чой 2 2 4").total)
    }

    @Test
    fun `table receipt with misread digits is reconciled with its subtotal`() {
        val text = """
            Чайхона Тестовая
            Заказ:               №7
            Наименование           Кол ЦенаСумма
            Сомса 0,5n                      2      7       14
            Шурбо (гов)                 1 21      21
            Суп домашний 0,5п         1 12,5 12,5
            Нон                           1      6        5
            Чой сабз                       1 3        3
            Оши палов 0,5п               3 11 33
            Кабоб гр 150г                1 40      46
            Пельмени "Тест"           2 15       30
            |                     Кассир: Тест,
            Зал/ Кабина                               159.5
            За обслуживание                        15.95
            Оплачено                                 175,45
        """.trimIndent()

        val receipt = parser.parse(text)

        assertEquals(8, receipt.items.size)
        assertEquals(Money.fromMajor(15.95), receipt.serviceCharge)
        assertEquals(Money.fromMajor(175.45), receipt.total)
        assertEquals(Money.fromMajor(159.5), receipt.items.map { it.total }.reduce(Money::plus))
        assertTrue(receipt.items.any { it.name == "Сомса 0,5п" && it.quantity == 2.0 && it.total == Money(1400) })
        assertTrue(receipt.items.any { it.name.startsWith("Суп домашний") && it.total == Money(1250) })
        assertTrue(receipt.items.any { it.name == "Нон" && it.total == Money(600) })
        assertTrue(receipt.items.any { it.name.startsWith("Кабоб") && it.total == Money(4000) })
        assertTrue(
            receipt.items.any { it.name.startsWith("Пельмени") && it.quantity == 2.0 && it.total == Money(3000) },
        )
        assertTrue(receipt.items.none { it.name.contains("Кассир") || it.name.contains("Зал") })
    }

    @Test
    fun `summary amount split by a space keeps its decimals`() {
        val text = """
            Наименование Кол Цена Сумма
            Плов 1 40 40
            Чай 2 5 10
            Зал/Кабина 50 0
            Оплачено 55 0
        """.trimIndent()

        val receipt = parser.parse(text)

        assertEquals(2, receipt.items.size)
        assertEquals(Money.fromMajor(55.0), receipt.total)
        assertEquals(Money.fromMajor(5.0), receipt.serviceCharge)
    }
}
