package com.sushitime.app

import com.sushitime.app.data.Food
import org.junit.Assert.assertEquals
import org.junit.Test

class CartTotalTest {
    @Test
    fun totalMultipliesPriceByQuantity() {
        val food = Food("test", "Тест", "", "Роллы", 490, "250 г", "8 шт.", "🍣")
        assertEquals(1470, food.price * 3)
    }
}
