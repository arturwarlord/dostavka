package com.sushitime.app.data

object AuthValidation {
    fun normalizePhone(value: String): String {
        val trimmed = value.trim()
        val hasLeadingPlus = trimmed.startsWith("+")
        val digits = trimmed.filter(Char::isDigit).take(15)
        return if (hasLeadingPlus) "+$digits" else digits
    }

    fun isValidPhone(value: String): Boolean {
        val normalized = normalizePhone(value)
        val digits = normalized.filter(Char::isDigit)
        return normalized.startsWith("+") && digits.length in 10..15
    }

    fun normalizeEmail(value: String): String = value.trim().lowercase()

    fun isValidEmail(value: String): Boolean {
        val email = normalizeEmail(value)
        return email.length <= 254 &&
            Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$").matches(email)
    }

    fun isValidCode(value: String): Boolean =
        value.length in 6..12 && value.all(Char::isDigit)

    fun isValidName(value: String): Boolean {
        val name = value.trim()
        return name.length in 2..60 && name.any(Char::isLetter)
    }
}
