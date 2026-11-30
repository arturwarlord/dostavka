package com.sushitime.app

import com.sushitime.app.data.MenuRepository
import com.sushitime.app.data.MenuSortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class MenuSortTest {
    @Test
    fun cheapestFirstSortsAscending() {
        val prices = MenuRepository.sortProducts(MenuRepository.products, MenuSortOrder.PRICE_ASC).map { it.price }
        assertEquals(prices.sorted(), prices)
    }

    @Test
    fun mostExpensiveFirstSortsDescending() {
        val prices = MenuRepository.sortProducts(MenuRepository.products, MenuSortOrder.PRICE_DESC).map { it.price }
        assertEquals(prices.sortedDescending(), prices)
    }

    @Test
    fun popularSortKeepsCuratedMenuOrder() {
        assertEquals(
            MenuRepository.products.map { it.id },
            MenuRepository.sortProducts(MenuRepository.products, MenuSortOrder.POPULAR).map { it.id }
        )
    }
}
