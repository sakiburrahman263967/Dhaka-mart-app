package com.dhakamart.sareeapp.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class Product(
    val name: String,
    val slug: String,
    val url: String = "",
    @SerialName("price_tk") val priceTk: Long? = null,
    val sku: String = "",
    @SerialName("product_id") val productId: Long? = null,
    val tags: String = "",
    val barcode: String = "",
    val colour: String = "",
    val fabric: String = "",
    val category: String = "",
    @SerialName("category_slug") val categorySlug: String = "",
    val stock: String = "in_stock",
    val image: String = "",
    val images: List<String> = emptyList(),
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

    val galleryModels: List<Any>
        get() {
            val list = mutableListOf<Any>()
            assetImagePath?.let { list.add(it) }
            images.filter { it.isNotBlank() }.forEach { url ->
                if (url != image || assetImagePath == null) list.add(url)
            }
            if (list.isEmpty()) {
                list.add(image.ifBlank { "file:///android_asset/brand/logo.png" })
            }
            return list.distinct()
        }
}

@Immutable
@Serializable
data class Category(
    val name: String,
    val slug: String,
    @SerialName("product_count") val productCount: Int = 0
)

@Immutable
@Serializable
data class CouponSetting(
    val code: String = "",
    val discountTk: Long = 0L,
    val discountPercent: Int = 0,
    val minOrderTk: Long = 0L,
    val label: String = ""
)

/**
 * Dynamic shop settings controlled solely from Firestore (`settings/shop`).
 * All fields default to empty/null; UI renders nothing for empty settings.
 */
@Immutable
@Serializable
data class ShopSettings(
    val deliveryChargeInsideDhaka: Long? = null,
    val deliveryChargeOutsideDhaka: Long? = null,
    val deliveryChargeInternational: Long? = null,
    val paymentMethods: List<String> = emptyList(),
    val returnExchangeWindow: String = "",
    val coupons: List<CouponSetting> = emptyList(),
    val outletHours: String = "",
    val minimumOrderValueTk: Long? = null,
    val orderTrackingMethod: String = ""
) {
    fun deliveryFeeFor(area: String): Long? = when (area) {
        "inside_dhaka" -> deliveryChargeInsideDhaka
        "outside_dhaka" -> deliveryChargeOutsideDhaka
        "international" -> deliveryChargeInternational
        else -> null
    }
}

@Immutable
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

@Immutable
@Serializable
data class CartItem(
    val product: Product,
    val selectedColour: String,
    val quantity: Int
)

@Immutable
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

@Immutable
@Serializable
data class OrderItem(
    val product: Product,
    val selectedColour: String,
    val quantity: Int,
    val unitPriceTk: Long
)

@Immutable
@Serializable
data class Order(
    val id: String,
    val userId: String = "",
    val createdAt: String,
    val expectedDelivery: String = "",
    val status: String = "placed", // placed, confirmed, shipped, delivered, returned
    val customerName: String,
    val phone: String,
    val address: String,
    val city: String,
    val deliveryArea: String, // inside_dhaka, outside_dhaka, international
    val paymentMethod: String = "",
    val couponCode: String = "",
    val subtotalTk: Long,
    val deliveryTk: Long = 0L,
    val discountTk: Long = 0L,
    val totalTk: Long,
    val items: List<OrderItem>,
    val isGuest: Boolean = true
)

@Immutable
@Serializable
data class ReturnRequest(
    val requestNumber: String,
    val orderId: String,
    val productName: String,
    val reason: String,
    val createdAt: String,
    val status: String = "submitted"
)

@Immutable
@Serializable
data class Outlet(
    val id: String,
    val name: String,
    val address: String,
    val phone: String,
    val hours: String = "",
    val image: String = "",
    val lat: Double = 23.78,
    val lng: Double = 90.38,
    val collections: List<String> = emptyList()
) {
    val assetImageModel: Any
        get() = when {
            image.startsWith("http://") || image.startsWith("https://") -> image
            image.isNotBlank() -> "file:///android_asset/$image"
            else -> "file:///android_asset/brand/section-kanchipuram-1.jpg"
        }
}

@Serializable
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val isLoggedIn: Boolean = false,
    val isGoogleSignedIn: Boolean = false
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
