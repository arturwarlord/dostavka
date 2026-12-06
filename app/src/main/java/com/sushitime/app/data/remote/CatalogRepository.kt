package com.sushitime.app.data.remote

import com.sushitime.app.data.Food
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CatalogCategoryDto(
    val id: String,
    val name: String,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
internal data class CatalogProductDto(
    val id: String,
    val name: String,
    val description: String = "",
    @SerialName("category_id") val categoryId: String,
    @SerialName("price_minor") val priceMinor: Long,
    val currency: String = "RUB",
    @SerialName("weight_label") val weightLabel: String = "",
    @SerialName("portion_label") val portionLabel: String = "",
    val emoji: String = "",
    @SerialName("image_storage_path") val imageStoragePath: String? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_available") val isAvailable: Boolean = true
)

data class CatalogSnapshot(
    val products: List<Food>,
    val categories: List<String>
)

/**
 * Reads only the public catalog. No write operation is exposed to the Android client.
 * RLS limits results to active categories and available products.
 */
class CatalogRepository(
    private val supabaseClient: SupabaseClient
) {
    suspend fun loadCatalog(): CatalogSnapshot {
        val categories = supabaseClient
            .from("categories")
            .select()
            .decodeList<CatalogCategoryDto>()

        val products = supabaseClient
            .from("products")
            .select()
            .decodeList<CatalogProductDto>()

        return mapCatalog(categories, products) { path ->
            supabaseClient.storage["sushi-product-images"].publicUrl(path)
        }
    }
}

internal fun mapCatalog(
    categories: List<CatalogCategoryDto>,
    products: List<CatalogProductDto>,
    imageUrlResolver: (String) -> String = { it }
): CatalogSnapshot {
    val activeCategories = categories
        .filter { it.isActive }
        .sortedBy { it.sortOrder }

    require(activeCategories.isNotEmpty()) { "Supabase catalog has no active categories." }

    val categoryNames = activeCategories.associate { it.id to it.name }
    val availableProducts = products
        .filter { it.isAvailable }
        .sortedBy { it.sortOrder }

    require(availableProducts.isNotEmpty()) { "Supabase catalog has no available products." }

    val mappedProducts = availableProducts.map { product ->
        val categoryName = requireNotNull(categoryNames[product.categoryId]) {
            "Product ${product.id} points to an inactive or missing category."
        }
        require(product.currency == "RUB") {
            "Unsupported catalog currency: ${product.currency}"
        }
        require(product.priceMinor > 0L && product.priceMinor % 100L == 0L) {
            "Product ${product.id} price must be a positive whole-ruble amount in kopecks."
        }

        val rubles = product.priceMinor / 100L
        require(rubles <= Int.MAX_VALUE.toLong()) { "Product ${product.id} price is too large." }

        Food(
            id = product.id,
            name = product.name,
            description = product.description,
            category = categoryName,
            price = rubles.toInt(),
            weight = product.weightLabel,
            pieces = product.portionLabel,
            emoji = product.emoji,
            imageUrl = product.imageStoragePath?.takeIf { it.isNotBlank() }?.let(imageUrlResolver)
        )
    }

    return CatalogSnapshot(
        products = mappedProducts,
        categories = listOf("Все") + activeCategories.map { it.name }
    )
}
