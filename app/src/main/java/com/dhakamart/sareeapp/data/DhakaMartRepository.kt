package com.dhakamart.sareeapp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

private val Context.dataStore by preferencesDataStore(name = "dhaka_mart_store")

class DhakaMartRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val CART = stringPreferencesKey("cart_json")
        val WISHLIST = stringPreferencesKey("wishlist_json")
        val ORDERS = stringPreferencesKey("orders_json")
        val RETURNS = stringPreferencesKey("returns_json")
        val ADDRESSES = stringPreferencesKey("addresses_json")
        val USER = stringPreferencesKey("user_json")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_json")
        val LANGUAGE = stringPreferencesKey("language_code")
        val ONBOARDED = stringPreferencesKey("onboarded")
        val CACHED_TIME = stringPreferencesKey("cache_timestamp_ms")
    }

    suspend fun loadBundledCatalogue(): Int = withContext(Dispatchers.IO) {
        val bundledJson = context.assets.open("products.json").bufferedReader().use { it.readText() }
        RustCore.initCatalogue(bundledJson)
    }

    private val galleryCache = mutableMapOf<String, List<Any>>()

    suspend fun fetchProductGallery(product: Product): List<Any> = withContext(Dispatchers.IO) {
        val base = product.galleryModels
        if (base.size > 1 || product.url.isBlank()) return@withContext base
        galleryCache[product.slug]?.let { return@withContext it }

        val discovered = mutableListOf<Any>().apply { addAll(base) }
        runCatching {
            val conn = (URL(product.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "DhakaMart-App/1.0")
            }
            if (conn.responseCode == 200) {
                val html = conn.inputStream.bufferedReader().use { it.readText() }
                val regex = Regex("posadmin/images/product/large/[A-Za-z0-9_.\\-]+")
                regex.findAll(html).forEach { m ->
                    val full = "https://dhakamart.fashion/${m.value}"
                    if (full !in discovered && full != product.image) {
                        discovered.add(full)
                    } else if (full !in discovered && product.assetImagePath == null) {
                        discovered.add(full)
                    }
                }
            }
            conn.disconnect()
        }
        val finalList = discovered.distinct()
        galleryCache[product.slug] = finalList
        finalList
    }

    fun loadOutlets(): List<Outlet> {
        return runCatching {
            val raw = context.assets.open("outlets.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<Outlet>>(raw)
        }.getOrElse {
            listOf(
                Outlet("dhanmondi", "Dhanmondi", "Rupayan ZR Plaza, House-46, Satmosjid Road, Dhanmondi", "01794561702", image = "brand/section-bridal-heritage-1.jpg", lat = 23.7465, lng = 90.3712),
                Outlet("mirpur-1", "Mirpur 1", "2/9 Bardhanbari, Dhaka-1216", "01958344155", image = "brand/section-kanchipuram-1.jpg", lat = 23.7956, lng = 90.3537),
                Outlet("uttara", "Uttara", "16 Garibe Nawaz Avenue, Sector 11, Uttara", "01980505556", image = "brand/section-ethnic-haven-1.jpg", lat = 23.8759, lng = 90.3894)
            )
        }
    }

    suspend fun loadCart(): List<CartItem> = readJson(Keys.CART, emptyList())
    suspend fun saveCart(items: List<CartItem>) = writeJson(Keys.CART, items)

    suspend fun loadWishlist(): List<Product> = readJson(Keys.WISHLIST, emptyList())
    suspend fun saveWishlist(items: List<Product>) = writeJson(Keys.WISHLIST, items)

    suspend fun loadOrders(): List<Order> = readJson(Keys.ORDERS, emptyList())
    suspend fun saveOrders(items: List<Order>) = writeJson(Keys.ORDERS, items)

    suspend fun loadReturns(): List<ReturnRequest> = readJson(Keys.RETURNS, emptyList())
    suspend fun saveReturns(items: List<ReturnRequest>) = writeJson(Keys.RETURNS, items)

    suspend fun loadAddresses(): List<Address> = readJson(Keys.ADDRESSES, emptyList())
    suspend fun saveAddresses(items: List<Address>) = writeJson(Keys.ADDRESSES, items)

    suspend fun loadUser(): UserProfile = readJson(Keys.USER, UserProfile())
    suspend fun saveUser(user: UserProfile) = writeJson(Keys.USER, user)

    suspend fun loadRecentSearches(): List<String> = readJson(Keys.RECENT_SEARCHES, emptyList())
    suspend fun saveRecentSearches(items: List<String>) = writeJson(Keys.RECENT_SEARCHES, items)

    suspend fun loadLanguage(): AppLanguage {
        val code = context.dataStore.data.first()[Keys.LANGUAGE] ?: "EN"
        return if (code == "BN") AppLanguage.BN else AppLanguage.EN
    }

    suspend fun saveLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun isOnboarded(): Boolean {
        return context.dataStore.data.first()[Keys.ONBOARDED] == "true"
    }

    suspend fun setOnboarded() {
        context.dataStore.edit { it[Keys.ONBOARDED] = "true" }
    }

    suspend fun saveCacheTimestamp(ms: Long) {
        context.dataStore.edit { it[Keys.CACHED_TIME] = ms.toString() }
    }

    private suspend inline fun <reified T> readJson(key: androidx.datastore.preferences.core.Preferences.Key<String>, default: T): T {
        val raw = context.dataStore.data.first()[key] ?: return default
        return runCatching { json.decodeFromString<T>(raw) }.getOrDefault(default)
    }

    private suspend inline fun <reified T> writeJson(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: T) {
        val encoded = json.encodeToString(value)
        context.dataStore.edit { it[key] = encoded }
    }
}
