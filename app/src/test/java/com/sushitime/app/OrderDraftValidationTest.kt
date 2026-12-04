package com.sushitime.app

import com.sushitime.app.data.FulfillmentMethod
import com.sushitime.app.data.OrderDraft
import com.sushitime.app.data.OrderDraftValidation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderDraftValidationTest {
    @Test
    fun deliveryRequiresNameInternationalPhoneAndAddress() {
        val empty = OrderDraft()
        assertFalse(OrderDraftValidation.canReview(empty))
        assertTrue(OrderDraftValidation.validationMessage(empty) != null)

        val complete = OrderDraft(
            customerName = "Анна",
            phone = "+49 151 2345 6789",
            address = "Berlin, Musterstraße 12"
        )
        assertTrue(OrderDraftValidation.canReview(complete))
        assertNull(OrderDraftValidation.validationMessage(complete))
    }

    @Test
    fun pickupDoesNotRequireDeliveryAddress() {
        val pickup = OrderDraft(
            customerName = "Анна",
            phone = "+49 151 2345 6789",
            fulfillmentMethod = FulfillmentMethod.PICKUP
        )
        assertTrue(OrderDraftValidation.canReview(pickup))
        assertNull(OrderDraftValidation.validationMessage(pickup))
    }

    @Test
    fun invalidPhoneIsRejected() {
        assertFalse(OrderDraftValidation.isValidPhone("0151 123456"))
        assertFalse(OrderDraftValidation.isValidPhone("+49 123"))
        assertFalse(
            OrderDraftValidation.canReview(
                OrderDraft(
                    customerName = "Анна",
                    phone = "+49 123",
                    address = "Berlin, Musterstraße 12"
                )
            )
        )
    }

    @Test
    fun blankOrShortNameIsRejected() {
        assertFalse(OrderDraftValidation.isValidName("A"))
        assertFalse(OrderDraftValidation.isValidName("  "))
        assertTrue(OrderDraftValidation.isValidName("Александр"))
    }

    @Test
    fun deliveryAddressMustContainAtLeastFiveCharacters() {
        assertFalse(OrderDraftValidation.isValidAddress("Дом"))
        assertTrue(OrderDraftValidation.isValidAddress("Main street 10"))
    }
}
