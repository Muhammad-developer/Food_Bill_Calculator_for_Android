package com.example.foodbill.core.domain.wallet

enum class WalletProvider(val title: String, val shortLabel: String, internal val aliases: Set<String>) {
    EskhataOnline("Эсхата Онлайн", "ЭО", setOf("эо", "eo", "эсхата", "эсхата онлайн", "eskhata", "eskhata online")),
    DushanbeCity("Душанбе Сити", "ДС", setOf("дс", "dc", "ds", "душанбе сити", "dushanbe city", "dc wallet")),
    Alif("Алиф", "АЛ", setOf("алиф", "alif", "алиф моби", "alif mobi")),
    KortiMilli("Корти Милли", "КМ", setOf("км", "km", "корти милли", "korti milli")),
    Humo("Хумо", "ХУ", setOf("хумо", "humo")),
    Imon("Имон", "ИМ", setOf("имон", "imon", "imon international")),
    Amonatbonk("Амонатбонк", "АБ", setOf("аб", "амонат", "амонатбонк", "amonatbonk")),
    Oriyonbonk("Ориёнбонк", "ОБ", setOf("об", "ориён", "ориёнбонк", "орион", "oriyonbonk")),
    Spitamen("Спитамен Банк", "СП", setOf("сп", "спитамен", "spitamen")),
    Arvand("Арванд", "АР", setOf("арванд", "arvand")),
    Ibt("Международный банк Таджикистана", "МБТ", setOf("мбт", "ibt")),
    ;

    companion object {
        val featured: List<WalletProvider> = listOf(EskhataOnline, DushanbeCity, Alif, Spitamen)

        fun find(label: String): WalletProvider? {
            val key = label.lowercase().replace(Regex("""[^\p{L}\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
            if (key.isEmpty()) return null
            return entries.firstOrNull { key in it.aliases || key == it.title.lowercase() }
        }
    }
}
