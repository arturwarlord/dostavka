package com.sushitime.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CatalogRepositoryTest {
    @Test
    fun mapsSupabaseCatalogIntoExistingFoodModel() {
        val result = mapCatalog(
            categories = listOf(
                CatalogCategoryDto(id = "rolls", name = "Роллы", sortOrder = 1),
                CatalogCategoryDto(id = "pizza", name = "Пицца", sortOrder = 2)
            ),
            products = listOf(
                CatalogProductDto(
                    id = "philadelphia",
                    name = "Филадельфия",
                    description = "Лосось и сыр",
                    categoryId = "rolls",
                    priceMinor = 49000,
                    weightLabel = "250 г",
                    portionLabel = "8 шт.",
                    emoji = "🍣"
                )
            )
        )

        assertEquals(listOf("Все", "Роллы", "Пицца"), result.categories)
        assertEquals(1, result.products.size)
        assertEquals("Роллы", result.products.single().category)
        assertEquals(490, result.products.single().price)
        assertEquals("Филадельфия", result.products.single().name)
    }

    @Test
    fun excludesInactiveCategoriesAndUnavailableProducts() {
        val result = mapCatalog(
            categories = listOf(
                CatalogCategoryDto(id = "rolls", name = "Роллы", isActive = true),
                CatalogCategoryDto(id = "drinks", name = "Напитки", isActive = false)
            ),
            products = listOf(
                CatalogProductDto(
                    id = "philadelphia",
                    name = "Филадельфия",
                    categoryId = "rolls",
                    priceMinor = 49000
                ),
                CatalogProductDto(
                    id = "water",
                    name = "Вода",
                    categoryId = "drinks",
                    priceMinor = 10000,
                    isAvailable = false
                )
            )
        )

        assertEquals(listOf("Все", "Роллы"), result.categories)
        assertEquals(listOf("philadelphia"), result.products.map { it.id })
    }

    @Test
    fun rejectsFractionalRublePricesToAvoidLosingKopecksInUi() {
        assertThrows(IllegalArgumentException::class.java) {
            mapCatalog(
                categories = listOf(CatalogCategoryDto(id = "rolls", name = "Роллы")),
                products = listOf(
                    CatalogProductDto(
                        id = "test",
                        name = "Тест",
                        categoryId = "rolls",
                        priceMinor = 49001
                    )
                )
            )
        }
    }
}
