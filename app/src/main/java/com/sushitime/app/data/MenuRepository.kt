package com.sushitime.app.data

data class Food(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val weight: String,
    val pieces: String,
    val emoji: String,
    val imageUrl: String? = null
)

enum class MenuSortOrder(val label: String) {
    POPULAR("Популярное"),
    PRICE_ASC("Сначала дешевле"),
    PRICE_DESC("Сначала дороже"),
    NAME_ASC("По названию")
}

object MenuRepository {
    val categories = listOf("Все", "Роллы", "Суши", "Пицца", "Вок", "Сеты", "Напитки")

    val products = listOf(
        Food("philadelphia", "Филадельфия", "Лосось, сливочный сыр, огурец", "Роллы", 490, "250 г", "8 шт.", "🍣"),
        Food("dragon", "Дракон", "Угорь, сливочный сыр, огурец, унаги", "Роллы", 650, "280 г", "8 шт.", "🍱"),
        Food("california", "Калифорния", "Краб, авокадо, огурец, икра тобико", "Роллы", 450, "240 г", "8 шт.", "🍥"),
        Food("baked", "Запечённый ролл", "Лосось, сырный соус, нори", "Роллы", 520, "270 г", "8 шт.", "🍣"),
        Food("pepperoni", "Пепперони", "Моцарелла, пепперони, томатный соус", "Пицца", 590, "550 г", "30 см", "🍕"),
        Food("wok", "Вок с курицей", "Лапша, овощи, курица, соус", "Вок", 420, "350 г", "1 порц.", "🍜"),
        Food("nigiri", "Нигири с лососем", "Рис, свежий лосось", "Суши", 190, "70 г", "2 шт.", "🍣"),
        Food("set", "Сет Фирменный", "Ассорти популярных роллов", "Сеты", 1490, "900 г", "32 шт.", "🍱")
    )

    fun sortProducts(products: List<Food>, order: MenuSortOrder): List<Food> =
        when (order) {
            MenuSortOrder.POPULAR -> products
            MenuSortOrder.PRICE_ASC -> products.sortedBy { it.price }
            MenuSortOrder.PRICE_DESC -> products.sortedByDescending { it.price }
            MenuSortOrder.NAME_ASC -> products.sortedBy { it.name.lowercase() }
        }
}
