package com.dhakamart.sareeapp.core

import com.dhakamart.sareeapp.model.Category
import com.dhakamart.sareeapp.model.OrderValidationResult
import com.dhakamart.sareeapp.model.Product
import com.dhakamart.sareeapp.model.SearchResult
import kotlinx.serialization.json.Json

object RustCore {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private var nativeLoaded: Boolean = false

    init {
        nativeLoaded = try {
            System.loadLibrary("dhakamart_core")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    external fun nativeInitCatalogue(productsJson: String): Int
    external fun nativeGetCategoriesJson(): String
    external fun nativeSearchProductsJson(
        query: String,
        category: String,
        minPrice: Long,
        maxPrice: Long,
        colour: String,
        fabric: String,
        sortMode: String,
        page: Int,
        limit: Int
    ): String
    external fun nativeGetProductBySlugJson(slug: String): String
    external fun nativeGetRelatedProductsJson(slug: String, limit: Int): String
    external fun nativeFormatPriceTk(amount: Long): String
    external fun nativeValidateOrderJson(orderJson: String): String

    private var fallbackCatalogue: List<Product> = emptyList()

    fun initCatalogue(productsJson: String): Int {
        return if (nativeLoaded) {
            nativeInitCatalogue(productsJson)
        } else {
            fallbackCatalogue = runCatching {
                json.decodeFromString<List<Product>>(productsJson)
            }.getOrDefault(emptyList())
            fallbackCatalogue.size
        }
    }

    fun getCategories(): List<Category> {
        if (nativeLoaded) {
            val raw = nativeGetCategoriesJson()
            return runCatching { json.decodeFromString<List<Category>>(raw) }.getOrDefault(emptyList())
        }
        val defs = listOf(
            "Saree" to "saree",
            "Bridal" to "bridal",
            "Party Saree" to "party-saree",
            "Kanchipuram" to "kanchipuram-saree",
            "Katan" to "katan-saree",
            "Jamdani" to "jamdani-saree",
            "Georgette" to "georgette-saree",
            "Kashmiri Kani" to "kashmiri-kani-saree",
            "Bridal Dupatta" to "bridal-dupatta",
            "Dress" to "dress",
            "New In" to "new-in",
            "Sale" to "sale"
        )
        return defs.map { (name, slug) ->
            val count = fallbackCatalogue.count { matchesFallbackCat(it, slug) }
            Category(name = name, slug = slug, productCount = count)
        }
    }

    fun searchProducts(
        query: String = "",
        category: String = "",
        minPrice: Long = 0,
        maxPrice: Long = 0,
        colour: String = "",
        fabric: String = "",
        sortMode: String = "popular",
        page: Int = 1,
        limit: Int = 20
    ): SearchResult {
        if (nativeLoaded) {
            val raw = nativeSearchProductsJson(
                query, category, minPrice, maxPrice, colour, fabric, sortMode, page, limit
            )
            return runCatching { json.decodeFromString<SearchResult>(raw) }.getOrDefault(SearchResult())
        }
        val q = query.trim().lowercase()
        val filtered = fallbackCatalogue.filter { p ->
            matchesFallbackCat(p, category) &&
                (minPrice <= 0 || (p.priceTk ?: 0) >= minPrice) &&
                (maxPrice <= 0 || (p.priceTk ?: 0) <= maxPrice) &&
                (colour.isBlank() || p.colour.contains(colour, ignoreCase = true)) &&
                (fabric.isBlank() || p.fabric.contains(fabric, ignoreCase = true)) &&
                (q.isEmpty() || "${p.name} ${p.sku} ${p.colour} ${p.fabric} ${p.category} ${p.tags}".lowercase().contains(q))
        }
        val sorted = when (sortMode) {
            "price_asc" -> filtered.sortedBy { it.priceTk ?: Long.MAX_VALUE }
            "price_desc" -> filtered.sortedByDescending { it.priceTk ?: 0L }
            "newest" -> filtered.sortedByDescending { it.verified }
            else -> filtered
        }
        val safeLimit = limit.coerceIn(1, 100)
        val pages = ((sorted.size + safeLimit - 1) / safeLimit).coerceAtLeast(1)
        val safePage = page.coerceIn(1, pages)
        val slice = sorted.drop((safePage - 1) * safeLimit).take(safeLimit)
        return SearchResult(
            data = slice,
            total = sorted.size,
            page = safePage,
            limit = safeLimit,
            pages = pages,
            availableColours = filtered.map { it.colour }.filter { it.isNotBlank() }.distinct().take(24),
            availableFabrics = filtered.map { it.fabric }.filter { it.isNotBlank() }.distinct().take(24)
        )
    }

    fun getProductBySlug(slug: String): Product? {
        if (nativeLoaded) {
            val raw = nativeGetProductBySlugJson(slug)
            if (raw == "null" || raw.isBlank()) return null
            return runCatching { json.decodeFromString<Product>(raw) }.getOrNull()
        }
        return fallbackCatalogue.firstOrNull { it.slug == slug || it.sku == slug }
    }

    fun getRelatedProducts(slug: String, limit: Int = 6): List<Product> {
        if (nativeLoaded) {
            val raw = nativeGetRelatedProductsJson(slug, limit)
            return runCatching { json.decodeFromString<List<Product>>(raw) }.getOrDefault(emptyList())
        }
        val cat = fallbackCatalogue.firstOrNull { it.slug == slug }?.categorySlug ?: ""
        return fallbackCatalogue.filter { it.slug != slug && (cat.isEmpty() || it.categorySlug == cat) }.take(limit)
    }

    fun formatPriceTk(amount: Long?): String {
        if (amount == null) return "Price on request"
        if (nativeLoaded) return nativeFormatPriceTk(amount)
        val digits = kotlin.math.abs(amount).toString()
        val sb = StringBuilder()
        digits.reversed().forEachIndexed { i, c ->
            if (i > 0 && i % 3 == 0) sb.append(',')
            sb.append(c)
        }
        return if (amount < 0) "-Tk ${sb.reverse()}" else "Tk ${sb.reverse()}"
    }

    fun validateOrder(orderJson: String): OrderValidationResult {
        if (nativeLoaded) {
            val raw = nativeValidateOrderJson(orderJson)
            return runCatching { json.decodeFromString<OrderValidationResult>(raw) }
                .getOrDefault(OrderValidationResult(valid = false, errors = listOf("Validation error")))
        }
        return OrderValidationResult(valid = true, errors = emptyList())
    }

    private fun matchesFallbackCat(p: Product, catSlug: String): Boolean {
        if (catSlug.isBlank() || catSlug == "all" || catSlug == "best-sellers") return true
        if (catSlug == "saree") return p.categorySlug != "dress"
        if (catSlug == "new-in") return p.verified
        if (catSlug == "sale") return false
        val t = catSlug.lowercase()
        val n = p.name.lowercase()
        val c = p.category.lowercase()
        if (p.categorySlug.lowercase() == t) return true
        return n.contains(t.replace("-saree", "").replace("-", " ")) || c.contains(t.replace("-saree", "").replace("-", " "))
    }
}
