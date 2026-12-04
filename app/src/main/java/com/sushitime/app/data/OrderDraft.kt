package com.sushitime.app.data

enum class FulfillmentMethod(val title: String) {
    DELIVERY("Доставка"),
    PICKUP("Самовывоз")
}

enum class PaymentPreference(val title: String) {
    CASH_ON_RECEIPT("Наличными при получении"),
    CARD_ON_RECEIPT("Картой при получении")
}

/**
 * UI draft only. It is not a submitted order and is not synced to a server.
 * Personal checkout fields stay in memory; the order note may be persisted locally.
 */
data class OrderDraft(
    val customerName: String = "",
    val phone: String = "",
    val fulfillmentMethod: FulfillmentMethod = FulfillmentMethod.DELIVERY,
    val address: String = "",
    val apartment: String = "",
    val entrance: String = "",
    val floor: String = "",
    val intercom: String = "",
    val courierComment: String = "",
    val orderComment: String = "",
    val paymentPreference: PaymentPreference = PaymentPreference.CASH_ON_RECEIPT
)

object OrderDraftValidation {
    fun isValidName(value: String): Boolean {
        val name = value.trim()
        return name.length in 2..60 && name.any(Char::isLetter)
    }

    fun isValidPhone(value: String): Boolean {
        val normalized = AuthValidation.normalizePhone(value)
        val digits = normalized.filter(Char::isDigit)
        return normalized.startsWith("+") && digits.length in 10..15
    }

    fun isValidAddress(value: String): Boolean = value.trim().length >= 5

    fun canReview(draft: OrderDraft): Boolean =
        isValidName(draft.customerName) &&
            isValidPhone(draft.phone) &&
            (draft.fulfillmentMethod == FulfillmentMethod.PICKUP || isValidAddress(draft.address))

    fun validationMessage(draft: OrderDraft): String? = when {
        !isValidName(draft.customerName) -> "Укажи имя получателя (от 2 до 60 символов)."
        !isValidPhone(draft.phone) -> "Проверь номер телефона: нужен международный формат и 10–15 цифр."
        draft.fulfillmentMethod == FulfillmentMethod.DELIVERY && !isValidAddress(draft.address) ->
            "Укажи полный адрес доставки."
        else -> null
    }
}
