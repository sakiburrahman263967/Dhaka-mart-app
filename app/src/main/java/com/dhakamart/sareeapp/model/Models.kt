package com.dhakamart.sareeapp.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Product(
    val name: String,
    val slug: String,
    val url: String = "",
    @SerialName("price_tk") val priceTk: Long? = null,
    val sku: String = "",
    @SerialName("product_id") val productId: Long? = null,
    val tags: String = "",
    val barcode: String = "C128",
    val colour: String = "",
    val fabric: String = "",
    val category: String = "",
    @SerialName("category_slug") val categorySlug: String = "",
    val stock: String = "in_stock",
    val image: String = "",
    @SerialName("local_image") val localImage: String = "",
    val description: String = "",
    val verified: Boolean = false
) {
    val isInStock: Boolean
        get() = stock != "out_of_stock"

    val assetImagePath: String?
        get() = localImage.takeIf { it.isNotBlank() }?.let { "file:///android_asset/$it" }

    val displayImageModel: Any
        get() = assetImagePath ?: image.ifBlank { "file:///android_asset/brand/logo.png" }
}

@Serializable
data class Category(
    val name: String,
    val slug: String,
    @SerialName("product_count") val productCount: Int = 0
)

@Serializable
data class SearchResult(
    val data: List<Product> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 20,
    val pages: Int = 1,
    @SerialName("available_colours") val availableColours: List<String> = emptyList(),
    @SerialName("available_fabrics") val availableFabrics: List<String> = emptyList()
)

@Serializable
data class CartItem(
    val product: Product,
    val selectedColour: String,
    val quantity: Int
)

@Serializable
data class Address(
    val id: String,
    val label: String = "Home",
    val fullName: String,
    val phone: String,
    val streetAddress: String,
    val cityDistrict: String,
    val isDefault: Boolean = false
)

@Serializable
data class OrderItem(
    val product: Product,
    val selectedColour: String,
    val quantity: Int,
    val unitPriceTk: Long
)

@Serializable
data class Order(
    val id: String,
    val createdAt: String,
    val expectedDelivery: String,
    val status: String, // Processing, Shipped, Delivered, Returned
    val customerName: String,
    val phone: String,
    val address: String,
    val city: String,
    val deliveryArea: String, // inside_dhaka, outside_dhaka, international
    val paymentMethod: String, // bkash, nagad, cod
    val subtotalTk: Long,
    val deliveryTk: Long,
    val totalTk: Long,
    val items: List<OrderItem>,
    val isGuest: Boolean = true
)

@Serializable
data class ReturnRequest(
    val requestNumber: String,
    val orderId: String,
    val productName: String,
    val reason: String,
    val createdAt: String,
    val status: String = "Submitted (To confirm return window with shop)"
)

@Serializable
data class Outlet(
    val id: String,
    val name: String,
    val address: String,
    val phone: String,
    val hours: String = "To confirm with shop",
    val lat: Double = 23.78,
    val lng: Double = 90.38,
    val collections: List<String> = emptyList()
)

@Serializable
data class UserProfile(
    val name: String = "",
    val phone: String = "",
    val isLoggedIn: Boolean = false
)

@Serializable
data class ReviewItem(
    val id: String,
    val reviewerName: String,
    val rating: Int,
    val date: String,
    val comment: String
)

@Serializable
data class OrderValidationResult(
    val valid: Boolean = false,
    @SerialName("subtotal_tk") val subtotalTk: Long = 0,
    @SerialName("delivery_tk") val deliveryTk: Long = 0,
    @SerialName("total_tk") val totalTk: Long = 0,
    @SerialName("formatted_subtotal") val formattedSubtotal: String = "Tk 0",
    @SerialName("formatted_total") val formattedTotal: String = "Tk 0",
    val errors: List<String> = emptyList()
)

enum class SortMode(val key: String, val label: String) {
    POPULAR("popular", "Most popular"),
    NEWEST("newest", "Newest"),
    PRICE_ASC("price_asc", "Price: Low to High"),
    PRICE_DESC("price_desc", "Price: High to Low")
}

data class FilterState(
    val minPriceTk: Long = 0,
    val maxPriceTk: Long = 0,
    val colour: String = "",
    val fabric: String = "",
    val occasion: String = "",
    val work: String = "",
    val size: String = "",
    val type: String = ""
) {
    val activeCount: Int
        get() = listOf(
            minPriceTk > 0 || maxPriceTk > 0,
            colour.isNotBlank(),
            fabric.isNotBlank(),
            occasion.isNotBlank(),
            work.isNotBlank(),
            size.isNotBlank(),
            type.isNotBlank()
        ).count { it }
}

enum class AppLanguage {
    EN, BN
}
