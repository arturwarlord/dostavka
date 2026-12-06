package com.sushitime.admin.data

import android.content.Context
import com.sushitime.admin.BuildConfig
import com.sushitime.admin.security.AdminAuthStorage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class AdminBackend(context: Context) {
    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
    ) {
        install(Auth) {
            flowType = FlowType.PKCE
            val authStorage = AdminAuthStorage(context.applicationContext)
            sessionManager = authStorage
            codeVerifierCache = authStorage
        }
        install(Postgrest)
        install(Storage)
    }

    val repository = AdminRepository(client)

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.startsWith("https://") &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.startsWith("sb_publishable_")
}

class AdminRepository(private val client: SupabaseClient) {
    private companion object {
        const val ADMIN_LOGIN = "admin"
        const val ADMIN_PASSWORD = "12345"
        const val ADMIN_AUTH_EMAIL = "sushi-time-admin@mippqlesmzltfrnwzovp.supabase.co"
        const val ADMIN_AUTH_PASSWORD_PREFIX = "SushiTimeAdmin#"
    }

    suspend fun awaitInitialization() = client.auth.awaitInitialization()
    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id
    fun currentEmail(): String? = client.auth.currentUserOrNull()?.email

    /**
     * The admin screen accepts a fixed username/password. They map to a dedicated
     * Supabase Auth account so all catalog/order RLS policies remain enforced.
     * The internal email is never shown or requested in the Android UI.
     */
    suspend fun loginWithAdminCredentials(username: String, password: String): AdminMembership {
        require(username.trim() == ADMIN_LOGIN && password == ADMIN_PASSWORD) {
            "Неверный логин или пароль."
        }

        client.auth.loginWith(Email) {
            email = ADMIN_AUTH_EMAIL
            this.password = ADMIN_AUTH_PASSWORD_PREFIX + password
        }

        val membership = loadMembership()
        if (membership == null || !membership.isActive) {
            client.auth.signOut()
            throw IllegalStateException("Для этой учётной записи не выданы права администратора.")
        }
        return membership
    }

    suspend fun loadMembership(): AdminMembership? =
        client.from("admin_users").select().decodeList<AdminMembership>().firstOrNull()

    suspend fun loadOrders(): List<AdminOrder> =
        client.from("orders").select().decodeList<AdminOrder>()
            .sortedByDescending { it.createdAt }

    suspend fun loadOrderItems(orderId: String): List<AdminOrderItem> =
        client.from("order_items").select {
            filter { eq("order_id", orderId) }
        }.decodeList<AdminOrderItem>()

    suspend fun updateOrderStatus(orderId: String, status: String) {
        client.from("orders").update({
            set("status", status)
        }) {
            filter { eq("id", orderId) }
        }
    }

    suspend fun loadCategories(): List<AdminCategory> =
        client.from("categories").select().decodeList<AdminCategory>()
            .sortedBy { it.sortOrder }

    suspend fun loadProducts(): List<AdminProduct> =
        client.from("products").select().decodeList<AdminProduct>()
            .sortedBy { it.sortOrder }

    suspend fun saveCategory(category: AdminCategory) {
        client.from("categories").upsert(category) { onConflict = "id" }
        // Hiding a category also hides its products so the customer catalog never
        // receives an available product whose parent category is inactive.
        if (!category.isActive) {
            client.from("products").update({
                set("is_available", false)
            }) {
                filter { eq("category_id", category.id) }
            }
        }
    }

    suspend fun saveProduct(product: AdminProduct) {
        client.from("products").upsert(product) { onConflict = "id" }
    }

    /**
     * Uploads a product photo to the public catalog bucket.
     * Storage RLS checks the authenticated owner's/manager's admin membership.
     */
    suspend fun uploadProductImage(
        productId: String,
        bytes: ByteArray,
        mimeType: String
    ): String {
        require(bytes.isNotEmpty()) { "Выбери изображение." }
        require(bytes.size <= 5 * 1024 * 1024) { "Размер изображения не должен превышать 5 МБ." }
        val extension = when (mimeType.lowercase()) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> throw IllegalArgumentException("Поддерживаются только JPG, PNG и WebP.")
        }
        val safeId = productId.lowercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .take(80).ifBlank { "product" }
        val path = "products/$safeId/${UUID.randomUUID()}.$extension"
        client.storage["sushi-product-images"].upload(path, bytes) {
            upsert = false
            contentType = ContentType.parse(mimeType)
        }
        return path
    }

    suspend fun updateProductAvailability(productId: String, available: Boolean) {
        client.from("products").update({
            set("is_available", available)
        }) {
            filter { eq("id", productId) }
        }
    }

    suspend fun signOut() {
        client.auth.signOut()
    }
}

@Serializable
data class AdminMembership(
    @SerialName("user_id") val userId: String,
    val role: String,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class AdminOrder(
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
    @SerialName("courier_comment") val courierComment: String = "",
    @SerialName("restaurant_comment") val restaurantComment: String = "",
    @SerialName("payment_preference") val paymentPreference: String,
    val currency: String = "RUB",
    @SerialName("items_subtotal_minor") val itemsSubtotalMinor: Long,
    @SerialName("delivery_fee_minor") val deliveryFeeMinor: Long? = null,
    @SerialName("total_minor") val totalMinor: Long? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class AdminOrderItem(
    val id: String,
    @SerialName("order_id") val orderId: String,
    @SerialName("product_name") val productName: String,
    @SerialName("unit_price_minor") val unitPriceMinor: Long,
    val quantity: Int,
    @SerialName("line_total_minor") val lineTotalMinor: Long
)

@Serializable
data class AdminCategory(
    val id: String,
    val name: String,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class AdminProduct(
    val id: String,
    val name: String,
    val description: String = "",
    @SerialName("category_id") val categoryId: String,
    @SerialName("price_minor") val priceMinor: Long,
    val currency: String = "RUB",
    @SerialName("weight_label") val weightLabel: String = "",
    @SerialName("portion_label") val portionLabel: String = "",
    val emoji: String = "🍣",
    @SerialName("image_storage_path") val imageStoragePath: String? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_available") val isAvailable: Boolean = true
)
