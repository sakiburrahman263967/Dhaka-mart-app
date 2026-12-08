package com.dhakamart.sareeapp.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.data.DhakaMartRepository
import com.dhakamart.sareeapp.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
private data class RustOrderPayload(
    val customer_name: String,
    val phone: String,
    val address: String,
    val city: String,
    val delivery_area: String,
    val payment_method: String,
    val items: List<RustOrderItemPayload>
)

@Serializable
private data class RustOrderItemPayload(
    val slug: String,
    val quantity: Int
)

data class CheckoutDraft(
    val fullName: String = "",
    val phone: String = "",
    val streetAddress: String = "",
    val cityDistrict: String = "Dhaka",
    val saveAddress: Boolean = true,
    val deliveryArea: String = "inside_dhaka",
    val paymentMethod: String = "cod",
    val promoCode: String = "",
    val deliveryNote: String = ""
)

data class AppUiState(
    val isLoadingCatalogue: Boolean = true,
    val isApiOnline: Boolean = false,
    val totalCatalogueCount: Int = 0,
    val onboarded: Boolean = false,
    val categories: List<Category> = emptyList(),
    val homeNewIn: List<Product> = emptyList(),
    val homeBestSellers: List<Product> = emptyList(),
    val outlets: List<Outlet> = emptyList(),
    val cart: List<CartItem> = emptyList(),
    val wishlist: List<Product> = emptyList(),
    val orders: List<Order> = emptyList(),
    val returns: List<ReturnRequest> = emptyList(),
    val addresses: List<Address> = emptyList(),
    val user: UserProfile = UserProfile(),
    val recentSearches: List<String> = emptyList(),
    val language: AppLanguage = AppLanguage.EN,
    val checkoutDraft: CheckoutDraft = CheckoutDraft(),
    val lastPlacedOrder: Order? = null,
    val lastReturnRequest: ReturnRequest? = null,
    val lastError: String? = null
) {
    val cartCount: Int get() = cart.sumOf { it.quantity }
    val cartSubtotalTk: Long get() = cart.sumOf { (it.product.priceTk ?: 0L) * it.quantity }
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = DhakaMartRepository(application)
    private val json = Json { encodeDefaults = true }

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalogue = true) }
            val (count, online) = repo.loadCatalogueAndSync()
            val cats = RustCore.getCategories()
            val newIn = RustCore.searchProducts(category = "new-in", sortMode = "newest", page = 1, limit = 10).data
            val best = RustCore.searchProducts(category = "best-sellers", page = 1, limit = 10).data
            val outlets = repo.loadOutlets()

            val cart = repo.loadCart()
            val wishlist = repo.loadWishlist()
            val orders = repo.loadOrders()
            val returns = repo.loadReturns()
            val addresses = repo.loadAddresses()
            val user = repo.loadUser()
            val recent = repo.loadRecentSearches()
            val lang = repo.loadLanguage()
            val onboarded = repo.isOnboarded()

            val defaultAddr = addresses.firstOrNull { it.isDefault } ?: addresses.firstOrNull()
            val draft = if (user.isLoggedIn || defaultAddr != null) {
                CheckoutDraft(
                    fullName = defaultAddr?.fullName ?: user.name,
                    phone = defaultAddr?.phone ?: user.phone,
                    streetAddress = defaultAddr?.streetAddress ?: "",
                    cityDistrict = defaultAddr?.cityDistrict ?: "Dhaka"
                )
            } else {
                CheckoutDraft()
            }

            _uiState.update {
                it.copy(
                    isLoadingCatalogue = false,
                    isApiOnline = online,
                    totalCatalogueCount = count,
                    onboarded = onboarded,
                    categories = cats,
                    homeNewIn = newIn,
                    homeBestSellers = best,
                    outlets = outlets,
                    cart = cart,
                    wishlist = wishlist,
                    orders = orders,
                    returns = returns,
                    addresses = addresses,
                    user = user,
                    recentSearches = recent,
                    language = lang,
                    checkoutDraft = draft
                )
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repo.setOnboarded()
            _uiState.update { it.copy(onboarded = true) }
        }
    }

    fun isWishlisted(slug: String): Boolean = _uiState.value.wishlist.any { it.slug == slug }

    fun toggleWishlist(product: Product) {
        viewModelScope.launch {
            val current = _uiState.value.wishlist.toMutableList()
            val idx = current.indexOfFirst { it.slug == product.slug }
            if (idx >= 0) current.removeAt(idx) else current.add(0, product)
            repo.saveWishlist(current)
            _uiState.update { it.copy(wishlist = current) }
        }
    }

    fun addToCart(product: Product, selectedColour: String = product.colour, quantity: Int = 1) {
        if (!product.isInStock) return
        viewModelScope.launch {
            val colour = selectedColour.ifBlank { product.colour.ifBlank { "Default" } }
            val current = _uiState.value.cart.toMutableList()
            val idx = current.indexOfFirst { it.product.slug == product.slug && it.selectedColour == colour }
            if (idx >= 0) {
                val old = current[idx]
                current[idx] = old.copy(quantity = old.quantity + quantity)
            } else {
                current.add(CartItem(product = product, selectedColour = colour, quantity = quantity))
            }
            repo.saveCart(current)
            _uiState.update { it.copy(cart = current) }
        }
    }

    fun updateCartQuantity(slug: String, colour: String, delta: Int) {
        viewModelScope.launch {
            val current = _uiState.value.cart.toMutableList()
            val idx = current.indexOfFirst { it.product.slug == slug && it.selectedColour == colour }
            if (idx >= 0) {
                val nextQty = current[idx].quantity + delta
                if (nextQty <= 0) current.removeAt(idx)
                else current[idx] = current[idx].copy(quantity = nextQty)
                repo.saveCart(current)
                _uiState.update { it.copy(cart = current) }
            }
        }
    }

    fun removeFromCart(slug: String, colour: String) {
        viewModelScope.launch {
            val current = _uiState.value.cart.filterNot { it.product.slug == slug && it.selectedColour == colour }
            repo.saveCart(current)
            _uiState.update { it.copy(cart = current) }
        }
    }

    fun moveWishlistToCart(product: Product) {
        addToCart(product, product.colour, 1)
    }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val updated = (listOf(trimmed) + _uiState.value.recentSearches.filterNot { it.equals(trimmed, true) }).take(10)
            repo.saveRecentSearches(updated)
            _uiState.update { it.copy(recentSearches = updated) }
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch {
            val updated = _uiState.value.recentSearches.filterNot { it == query }
            repo.saveRecentSearches(updated)
            _uiState.update { it.copy(recentSearches = updated) }
        }
    }

    fun updateCheckoutDraft(transform: (CheckoutDraft) -> CheckoutDraft) {
        _uiState.update { it.copy(checkoutDraft = transform(it.checkoutDraft), lastError = null) }
    }

    fun prefillCheckoutForUser() {
        val state = _uiState.value
        val addr = state.addresses.firstOrNull { it.isDefault } ?: state.addresses.firstOrNull()
        _uiState.update {
            it.copy(
                checkoutDraft = it.checkoutDraft.copy(
                    fullName = if (it.checkoutDraft.fullName.isBlank()) (addr?.fullName ?: state.user.name) else it.checkoutDraft.fullName,
                    phone = if (it.checkoutDraft.phone.isBlank()) (addr?.phone ?: state.user.phone) else it.checkoutDraft.phone,
                    streetAddress = if (it.checkoutDraft.streetAddress.isBlank()) (addr?.streetAddress ?: "") else it.checkoutDraft.streetAddress,
                    cityDistrict = addr?.cityDistrict ?: it.checkoutDraft.cityDistrict
                )
            )
        }
    }

    fun placeOrder(onSuccess: (Order) -> Unit, onFailure: (String) -> Unit) {
        val state = _uiState.value
        val draft = state.checkoutDraft
        val payload = RustOrderPayload(
            customer_name = draft.fullName,
            phone = draft.phone,
            address = draft.streetAddress,
            city = draft.cityDistrict,
            delivery_area = draft.deliveryArea,
            payment_method = draft.paymentMethod,
            items = state.cart.map { RustOrderItemPayload(slug = it.product.slug, quantity = it.quantity) }
        )
        val validation = RustCore.validateOrder(json.encodeToString(payload))
        if (!validation.valid) {
            val msg = validation.errors.joinToString("\n").ifBlank { "Please check your order details." }
            _uiState.update { it.copy(lastError = msg) }
            onFailure(msg)
            return
        }

        viewModelScope.launch {
            val now = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
            val expected = when (draft.deliveryArea) {
                "inside_dhaka" -> "2–3 days (Inside Dhaka)"
                "outside_dhaka" -> "2–4 days (Outside Dhaka)"
                else -> "7 days (International)"
            }
            val orderNum = "DM-${100000 + (System.currentTimeMillis() % 899999)}"
            val order = Order(
                id = orderNum,
                createdAt = now,
                expectedDelivery = expected,
                status = "Processing",
                customerName = draft.fullName.trim(),
                phone = draft.phone.trim(),
                address = draft.streetAddress.trim(),
                city = draft.cityDistrict.trim(),
                deliveryArea = draft.deliveryArea,
                paymentMethod = draft.paymentMethod,
                subtotalTk = validation.subtotalTk,
                deliveryTk = validation.deliveryTk,
                totalTk = validation.totalTk,
                items = state.cart.map {
                    OrderItem(
                        product = it.product,
                        selectedColour = it.selectedColour,
                        quantity = it.quantity,
                        unitPriceTk = it.product.priceTk ?: 0L
                    )
                },
                isGuest = !state.user.isLoggedIn
            )

            if (draft.saveAddress && state.user.isLoggedIn) {
                val newAddr = Address(
                    id = "addr_${System.currentTimeMillis()}",
                    label = "Saved",
                    fullName = draft.fullName.trim(),
                    phone = draft.phone.trim(),
                    streetAddress = draft.streetAddress.trim(),
                    cityDistrict = draft.cityDistrict.trim(),
                    isDefault = state.addresses.isEmpty()
                )
                val updatedAddrs = (listOf(newAddr) + state.addresses).distinctBy { it.streetAddress + it.phone }
                repo.saveAddresses(updatedAddrs)
                _uiState.update { it.copy(addresses = updatedAddrs) }
            }

            val updatedOrders = listOf(order) + state.orders
            repo.saveOrders(updatedOrders)
            repo.saveCart(emptyList())
            _uiState.update {
                it.copy(
                    orders = updatedOrders,
                    cart = emptyList(),
                    lastPlacedOrder = order,
                    lastError = null
                )
            }
            onSuccess(order)
        }
    }

    fun buyAgain(order: Order) {
        viewModelScope.launch {
            val current = _uiState.value.cart.toMutableList()
            order.items.forEach { item ->
                if (item.product.isInStock) {
                    val idx = current.indexOfFirst {
                        it.product.slug == item.product.slug && it.selectedColour == item.selectedColour
                    }
                    if (idx >= 0) {
                        current[idx] = current[idx].copy(quantity = current[idx].quantity + item.quantity)
                    } else {
                        current.add(CartItem(item.product, item.selectedColour, item.quantity))
                    }
                }
            }
            repo.saveCart(current)
            _uiState.update { it.copy(cart = current) }
        }
    }

    fun submitReturnRequest(orderId: String, productName: String, reason: String): ReturnRequest {
        val reqNum = "RET-${10000 + (System.currentTimeMillis() % 89999)}"
        val now = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        val req = ReturnRequest(
            requestNumber = reqNum,
            orderId = orderId,
            productName = productName,
            reason = reason,
            createdAt = now
        )
        viewModelScope.launch {
            val updatedReturns = listOf(req) + _uiState.value.returns
            val updatedOrders = _uiState.value.orders.map {
                if (it.id == orderId) it.copy(status = "Returned") else it
            }
            repo.saveReturns(updatedReturns)
            repo.saveOrders(updatedOrders)
            _uiState.update {
                it.copy(returns = updatedReturns, orders = updatedOrders, lastReturnRequest = req)
            }
        }
        return req
    }

    fun loginOrRegister(name: String, phone: String) {
        viewModelScope.launch {
            val user = UserProfile(
                name = name.ifBlank { "Dhaka Mart Customer" },
                phone = phone.trim(),
                isLoggedIn = true
            )
            repo.saveUser(user)
            _uiState.update { it.copy(user = user) }
            prefillCheckoutForUser()
        }
    }

    fun logout() {
        viewModelScope.launch {
            val cleared = UserProfile()
            repo.saveUser(cleared)
            _uiState.update { it.copy(user = cleared) }
        }
    }

    fun saveAddress(address: Address) {
        viewModelScope.launch {
            val list = _uiState.value.addresses.toMutableList()
            val idx = list.indexOfFirst { it.id == address.id }
            val nextList = if (address.isDefault) list.map { it.copy(isDefault = false) }.toMutableList() else list
            if (idx >= 0) nextList[idx] = address else nextList.add(0, address)
            repo.saveAddresses(nextList)
            _uiState.update { it.copy(addresses = nextList) }
        }
    }

    fun deleteAddress(id: String) {
        viewModelScope.launch {
            val nextList = _uiState.value.addresses.filterNot { it.id == id }
            repo.saveAddresses(nextList)
            _uiState.update { it.copy(addresses = nextList) }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            repo.saveLanguage(lang)
            _uiState.update { it.copy(language = lang) }
        }
    }
}
