package com.sushitime.app

import com.sushitime.app.data.AuthValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {
    @Test
    fun normalizesInternationalPhoneInput() {
        assertEquals("+4915123456789", AuthValidation.normalizePhone("+49 151 2345 6789"))
    }

    @Test
    fun rejectsPhoneWithoutCountryCodeOrTooFewDigits() {
        assertFalse(AuthValidation.isValidPhone("0151 123456"))
        assertFalse(AuthValidation.isValidPhone("+49 123"))
    }

    @Test
    fun acceptsValidInternationalPhoneNumber() {
        assertTrue(AuthValidation.isValidPhone("+49 151 2345 6789"))
        assertTrue(AuthValidation.isValidPhone("+7 999 123 45 67"))
    }

    @Test
    fun smsCodeMustContainExactlySixDigits() {
        assertTrue(AuthValidation.isValidCode("482619"))
        assertFalse(AuthValidation.isValidCode("48261"))
        assertFalse(AuthValidation.isValidCode("48261a"))
        assertFalse(AuthValidation.isValidCode("4826190"))
    }

    @Test
    fun nameMustContainAtLeastTwoCharactersAndALetter() {
        assertTrue(AuthValidation.isValidName("Анна"))
        assertFalse(AuthValidation.isValidName("A"))
        assertFalse(AuthValidation.isValidName("1234"))
        assertFalse(AuthValidation.isValidName(" ".repeat(3)))
    }
}
