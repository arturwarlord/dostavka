package com.sushitime.app.data.remote

import com.sushitime.app.data.Food
import com.sushitime.app.data.FulfillmentMethod
import com.sushitime.app.data.OrderDraft
import com.sushitime.app.data.PaymentPreference
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Sends an order through a server-side Postgres function. The server verifies
 * the signed-in user and recalculates every product price from the live catalog.
 */
class OrderRepository(private val client: SupabaseClient) {
    /**
     * RLS limits this query to the orders owned by the currently authenticated user.
     * The app deliberately does not send a user id from the client.
     */
    suspend fun loadMyOrders(): List<CustomerOrder> =
        client.from("orders").select().decodeList<CustomerOrder>()
            .sortedByDescending { it.createdAt }

    suspend fun loadMyOrderItems(orderId: String): List<CustomerOrderItem> =
        client.from("order_items").select {
            filter { eq("order_id", orderId) }
        }.decodeList<CustomerOrderItem>()

    suspend fun createOrder(
        requestId: String,
        draft: OrderDraft,
        items: List<Pair<Food, Int>>
    ): String {
        check(client.auth.currentUserOrNull()?.id != null) {
            "Войди или создай аккаунт по электронной почте, чтобы отправить заказ."
        }
        require(items.isNotEmpty()) { "Корзина пуста." }
        require(items.size <= 30) { "В одном заказе может быть не более 30 позиций." }

        val parameters = CreateOrderParams(
            requestId = requestId,
            fulfillmentMethod = when (draft.fulfillmentMethod) {
                FulfillmentMethod.DELIVERY -> "delivery"
                FulfillmentMethod.PICKUP -> "pickup"
            },
            recipientName = draft.customerName.trim(),
            recipientPhone = draft.phone.trim(),
            addressLine = draft.address.trim().ifBlank { null },
            apartment = draft.apartment.trim(),
            entrance = draft.entrance.trim(),
            floor = draft.floor.trim(),
            intercom = draft.intercom.trim(),
            courierComment = draft.courierComment.trim(),
            restaurantComment = draft.orderComment.trim(),
            paymentPreference = when (draft.paymentPreference) {
                PaymentPreference.CASH_ON_RECEIPT -> "cash_on_receipt"
                PaymentPreference.CARD_ON_RECEIPT -> "card_on_receipt"
            },
            items = items.map { (food, quantity) ->
                CreateOrderItemParams(productId = food.id, quantity = quantity)
            }
        )

        return client.postgrest.rpc("create_order", parameters).decodeAs<String>()
    }
}

@Serializable
private data class CreateOrderParams(
    @SerialName("p_request_id") val requestId: String,
    @SerialName("p_fulfillment_method") val fulfillmentMethod: String,
    @SerialName("p_recipient_name") val recipientName: String,
    @SerialName("p_recipient_phone") val recipientPhone: String,
    @SerialName("p_address_line") val addressLine: String?,
    @SerialName("p_apartment") val apartment: String,
    @SerialName("p_entrance") val entrance: String,
    @SerialName("p_floor") val floor: String,
    @SerialName("p_intercom") val intercom: String,
    @SerialName("p_courier_comment") val courierComment: String,
    @SerialName("p_restaurant_comment") val restaurantComment: String,
    @SerialName("p_payment_preference") val paymentPreference: String,
    @SerialName("p_items") val items: List<CreateOrderItemParams>
)

@Serializable
private data class CreateOrderItemParams(
    @SerialName("product_id") val productId: String,
    val quantity: Int
)

@Serializable
data class CustomerOrder(
    val id: String,
    val status: String,
    @SerialName("fulfillment_method") val fulfillmentMethod: String,
    @SerialName("recipient_name") val recipientName: String,
    @SerialName("recipient_phone") val recipientPhone: String,
    @SerialName("address_line") val addressLine: String? = null,
    val apartment: String = "",
    val entrance: String = "",
    val floor: String = "",
    val intercom: String = "",
    val currency: String = "RUB",
    @SerialName("items_subtotal_minor") val itemsSubtotalMinor: Long,
    @SerialName("delivery_fee_minor") val deliveryFeeMinor: Long? = null,
    @SerialName("total_minor") val totalMinor: Long? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class CustomerOrderItem(
    val id: String,
    @SerialName("order_id") val orderId: String,
    @SerialName("product_name") val productName: String,
    @SerialName("unit_price_minor") val unitPriceMinor: Long,
    val quantity: Int,
    @SerialName("line_total_minor") val lineTotalMinor: Long? = null
)
