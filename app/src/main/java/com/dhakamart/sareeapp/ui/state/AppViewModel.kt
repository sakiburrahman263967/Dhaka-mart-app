package com.dhakamart.sareeapp.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.data.DhakaMartRepository
import com.dhakamart.sareeapp.firebase.FirebaseManager
import com.dhakamart.sareeapp.model.*
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val paymentMethod: String = "",
    val promoCode: String = "",
    val discountTk: Long = 0L,
    val deliveryNote: String = ""
)

data class AppUiState(
    val isLoadingCatalogue: Boolean = true,
    val isFirebaseReady: Boolean = false,
    val catalogueVersion: Int = 0,
    val totalCatalogueCount: Int = 0,
    val onboarded: Boolean = false,
    val categories: List<Category> = emptyList(),
    val homeNewIn: List<Product> = emptyList(),
    val homeBestSellers: List<Product> = emptyList(),
    val outlets: List<Outlet> = emptyList(),
    val shopSettings: ShopSettings = ShopSettings(),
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
    val selectedDeliveryFeeTk: Long? get() = shopSettings.deliveryFeeFor(checkoutDraft.deliveryArea)
    val payableTotalTk: Long
        get() = (cartSubtotalTk - checkoutDraft.discountTk + (selectedDeliveryFeeTk ?: 0L)).coerceAtLeast(0L)
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = DhakaMartRepository(application)
    val firebase = FirebaseManager(application)
    private val json = Json { encodeDefaults = true }

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val publicListeners = mutableListOf<ListenerRegistration>()
    private val userListeners = mutableListOf<ListenerRegistration>()

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalogue = true) }

            // 1. Load bundled assets & local DataStore immediately for zero-lag first paint & offline support
            val count = repo.loadBundledCatalogue()
            val cats = withContext(Dispatchers.Default) { RustCore.getCategories() }
            val newIn = withContext(Dispatchers.Default) {
                RustCore.searchProducts(category = "new-in", sortMode = "newest", page = 1, limit = 10).data
            }
            val best = withContext(Dispatchers.Default) {
                RustCore.searchProducts(category = "best-sellers", page = 1, limit = 10).data
            }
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
                    isFirebaseReady = firebase.isReady,
                    catalogueVersion = it.catalogueVersion + 1,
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

            // 2. Connect Firebase Auth + Firestore Real-Time Listeners
            if (firebase.isReady) {
                val fbUser = firebase.ensureSignedIn()
                if (fbUser != null) {
                    val mergedProfile = _uiState.value.user.copy(
                        uid = fbUser.uid,
                        name = _uiState.value.user.name.ifBlank { fbUser.displayName.orEmpty() },
                        email = fbUser.email.orEmpty(),
                        isLoggedIn = !fbUser.isAnonymous || _uiState.value.user.isLoggedIn,
                        isGoogleSignedIn = fbUser.providerData.any { it.providerId == "google.com" }
                    )
                    _uiState.update { it.copy(user = mergedProfile) }
                    attachUserListeners(fbUser.uid)
                }
                attachPublicListeners()
                launch(Dispatchers.IO) { firebase.testConnection() }
            }
        }
    }

    private fun attachPublicListeners() {
        publicListeners.forEach { it.remove() }
        publicListeners.clear()

        firebase.listenProducts { liveProducts ->
            viewModelScope.launch(Dispatchers.Default) {
                val count = RustCore.initCatalogue(liveProducts)
                val cats = if (_uiState.value.categories.isEmpty()) RustCore.getCategories() else _uiState.value.categories
                val newIn = RustCore.searchProducts(category = "new-in", sortMode = "newest", page = 1, limit = 10).data
                val best = RustCore.searchProducts(category = "best-sellers", page = 1, limit = 10).data
                _uiState.update {
                    it.copy(
                        catalogueVersion = it.catalogueVersion + 1,
                        totalCatalogueCount = count,
                        categories = cats,
                        homeNewIn = newIn,
                        homeBestSellers = best
                    )
                }
            }
        }?.let { publicListeners.add(it) }

        firebase.listenCategories { liveCats ->
            _uiState.update { it.copy(categories = liveCats) }
        }?.let { publicListeners.add(it) }

        firebase.listenOutlets { liveOutlets ->
            _uiState.update { it.copy(outlets = liveOutlets) }
        }?.let { publicListeners.add(it) }

        firebase.listenShopSettings { settings ->
            _uiState.update { cur ->
                val currentPm = cur.checkoutDraft.paymentMethod
                val nextPm = when {
                    settings.paymentMethods.isEmpty() -> ""
                    currentPm in settings.paymentMethods -> currentPm
                    else -> settings.paymentMethods.first()
                }
                cur.copy(
                    shopSettings = settings,
                    checkoutDraft = cur.checkoutDraft.copy(paymentMethod = nextPm)
                )
            }
        }?.let { publicListeners.add(it) }
    }

    private fun attachUserListeners(uid: String) {
        userListeners.forEach { it.remove() }
        userListeners.clear()

        firebase.listenCart(uid) { remoteCart ->
            viewModelScope.launch {
                repo.saveCart(remoteCart)
                _uiState.update { it.copy(cart = remoteCart) }
            }
        }?.let { userListeners.add(it) }

        firebase.listenWishlist(uid) { remoteWishlist ->
            viewModelScope.launch {
                repo.saveWishlist(remoteWishlist)
                _uiState.update { it.copy(wishlist = remoteWishlist) }
            }
        }?.let { userListeners.add(it) }

        firebase.listenOrders(uid) { remoteOrders ->
            viewModelScope.launch {
                repo.saveOrders(remoteOrders)
                _uiState.update { it.copy(orders = remoteOrders) }
            }
        }?.let { userListeners.add(it) }

        firebase.listenUserDoc(uid) { name, phone, email, addrs ->
            viewModelScope.launch {
                if (addrs.isNotEmpty()) {
                    repo.saveAddresses(addrs)
                }
                val updatedUser = _uiState.value.user.copy(
                    uid = uid,
                    name = name.ifBlank { _uiState.value.user.name },
                    phone = phone.ifBlank { _uiState.value.user.phone },
                    email = email.ifBlank { _uiState.value.user.email }
                )
                repo.saveUser(updatedUser)
                _uiState.update {
                    it.copy(
                        user = updatedUser,
                        addresses = if (addrs.isNotEmpty()) addrs else it.addresses
                    )
                }
            }
        }?.let { userListeners.add(it) }
    }

    override fun onCleared() {
        publicListeners.forEach { it.remove() }
        userListeners.forEach { it.remove() }
        super.onCleared()
    }

    // -------------------------------------------------------------------------
    // Analytics Helpers
    // -------------------------------------------------------------------------

    fun trackScreenView(route: String) {
        firebase.logScreenView(route)
    }

    fun trackViewItem(product: Product) {
        firebase.logViewItem(product)
    }

    fun trackBeginCheckout() {
        val s = _uiState.value
        firebase.logBeginCheckout(s.cart, s.cartSubtotalTk, s.checkoutDraft.promoCode)
    }

    // -------------------------------------------------------------------------
    // Catalogue Queries & Gallery
    // -------------------------------------------------------------------------

    suspend fun loadProductGallery(product: Product): List<Any> = repo.fetchProductGallery(product)

    suspend fun searchProductsAsync(
        query: String = "",
        category: String = "",
        minPrice: Long = 0,
        maxPrice: Long = 0,
        colour: String = "",
        fabric: String = "",
        sortMode: String = "popular",
        page: Int = 1,
        limit: Int = 20
    ): SearchResult = withContext(Dispatchers.Default) {
        RustCore.searchProducts(query, category, minPrice, maxPrice, colour, fabric, sortMode, page, limit)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repo.setOnboarded()
            _uiState.update { it.copy(onboarded = true) }
        }
    }

    // -------------------------------------------------------------------------
    // Wishlist & Cart (Real-time synced to Firestore + local cache)
    // -------------------------------------------------------------------------

    fun toggleWishlist(product: Product) {
        viewModelScope.launch {
            val current = _uiState.value.wishlist.toMutableList()
            val idx = current.indexOfFirst { it.slug == product.slug }
            val added = idx < 0
            if (idx >= 0) current.removeAt(idx) else current.add(0, product)
            repo.saveWishlist(current)
            _uiState.update { it.copy(wishlist = current) }
            if (added) firebase.logAddToWishlist(product)

            val uid = firebase.currentUid()
            if (uid != null) {
                firebase.writeWishlist(uid, current)
            }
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
            firebase.logAddToCart(product, quantity)

            val uid = firebase.currentUid()
            if (uid != null) {
                firebase.writeCart(uid, current)
            }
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
                firebase.currentUid()?.let { uid -> firebase.writeCart(uid, current) }
            }
        }
    }

    fun removeFromCart(slug: String, colour: String) {
        viewModelScope.launch {
            val current = _uiState.value.cart.filterNot { it.product.slug == slug && it.selectedColour == colour }
            repo.saveCart(current)
            _uiState.update { it.copy(cart = current) }
            firebase.currentUid()?.let { uid -> firebase.writeCart(uid, current) }
        }
    }

    fun moveWishlistToCart(product: Product) {
        addToCart(product, product.colour, 1)
    }

    fun applyCoupon(code: String): String? {
        val trimmed = code.trim()
        val coupons = _uiState.value.shopSettings.coupons
        if (coupons.isEmpty()) return null
        val match = coupons.firstOrNull { it.code.equals(trimmed, ignoreCase = true) }
            ?: return "Invalid coupon code."
        val subtotal = _uiState.value.cartSubtotalTk
        if (match.minOrderTk > 0 && subtotal < match.minOrderTk) {
            return "Minimum order ${RustCore.formatPriceTk(match.minOrderTk)} required for ${match.code}."
        }
        val discount = when {
            match.discountTk > 0L -> match.discountTk
            match.discountPercent > 0 -> (subtotal * match.discountPercent) / 100L
            else -> 0L
        }.coerceAtMost(subtotal)
        _uiState.update {
            it.copy(
                checkoutDraft = it.checkoutDraft.copy(
                    promoCode = match.code,
                    discountTk = discount
                )
            )
        }
        return if (discount > 0L) "Applied ${match.code}: -${RustCore.formatPriceTk(discount)}" else "Coupon ${match.code} applied."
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
        val defaultPm = when {
            state.shopSettings.paymentMethods.isEmpty() -> ""
            state.checkoutDraft.paymentMethod in state.shopSettings.paymentMethods -> state.checkoutDraft.paymentMethod
            else -> state.shopSettings.paymentMethods.first()
        }
        _uiState.update {
            it.copy(
                checkoutDraft = it.checkoutDraft.copy(
                    fullName = if (it.checkoutDraft.fullName.isBlank()) (addr?.fullName ?: state.user.name) else it.checkoutDraft.fullName,
                    phone = if (it.checkoutDraft.phone.isBlank()) (addr?.phone ?: state.user.phone) else it.checkoutDraft.phone,
                    streetAddress = if (it.checkoutDraft.streetAddress.isBlank()) (addr?.streetAddress ?: "") else it.checkoutDraft.streetAddress,
                    cityDistrict = addr?.cityDistrict ?: it.checkoutDraft.cityDistrict,
                    paymentMethod = defaultPm
                )
            )
        }
    }

    fun placeOrder(onSuccess: (Order) -> Unit, onFailure: (String) -> Unit) {
        val state = _uiState.value
        val draft = state.checkoutDraft
        val minOrder = state.shopSettings.minimumOrderValueTk ?: 0L
        if (minOrder > 0L && state.cartSubtotalTk < minOrder) {
            val msg = "Minimum order value is ${RustCore.formatPriceTk(minOrder)}."
            _uiState.update { it.copy(lastError = msg) }
            onFailure(msg)
            return
        }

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
            val uid = firebase.currentUid() ?: firebase.ensureSignedIn()?.uid.orEmpty()
            val now = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
            val deliveryFee = state.shopSettings.deliveryFeeFor(draft.deliveryArea) ?: 0L
            val discount = draft.discountTk.coerceAtMost(validation.subtotalTk)
            val total = (validation.subtotalTk - discount + deliveryFee).coerceAtLeast(0L)
            val orderNum = "DM-${100000 + (System.currentTimeMillis() % 899999)}"
            val order = Order(
                id = orderNum,
                userId = uid,
                createdAt = now,
                expectedDelivery = state.shopSettings.orderTrackingMethod,
                status = "placed",
                customerName = draft.fullName.trim(),
                phone = draft.phone.trim(),
                address = draft.streetAddress.trim(),
                city = draft.cityDistrict.trim(),
                deliveryArea = draft.deliveryArea,
                paymentMethod = draft.paymentMethod,
                couponCode = draft.promoCode,
                subtotalTk = validation.subtotalTk,
                deliveryTk = deliveryFee,
                discountTk = discount,
                totalTk = total,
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
                if (uid.isNotBlank()) firebase.writeUserDoc(uid, state.user, updatedAddrs)
            }

            if (uid.isNotBlank()) {
                firebase.writeOrder(uid, order)
                firebase.writeCart(uid, emptyList())
            }
            firebase.logPurchase(order)

            val updatedOrders = listOf(order) + state.orders
            repo.saveOrders(updatedOrders)
            repo.saveCart(emptyList())
            _uiState.update {
                it.copy(
                    orders = updatedOrders,
                    cart = emptyList(),
                    checkoutDraft = it.checkoutDraft.copy(promoCode = "", discountTk = 0L),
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
            firebase.currentUid()?.let { uid -> firebase.writeCart(uid, current) }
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
            createdAt = now,
            status = "submitted"
        )
        viewModelScope.launch {
            val updatedReturns = listOf(req) + _uiState.value.returns
            val updatedOrders = _uiState.value.orders.map {
                if (it.id == orderId) it.copy(status = "returned") else it
            }
            repo.saveReturns(updatedReturns)
            repo.saveOrders(updatedOrders)
            _uiState.update {
                it.copy(returns = updatedReturns, orders = updatedOrders, lastReturnRequest = req)
            }
            firebase.currentUid()?.let { uid -> firebase.markOrderReturned(uid, orderId, req) }
        }
        return req
    }

    // -------------------------------------------------------------------------
    // Auth (Anonymous + Google Sign-In + User Profile)
    // -------------------------------------------------------------------------

    fun signInWithGoogleToken(idToken: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val res = firebase.signInWithGoogleIdToken(idToken)
            res.onSuccess { fbUser ->
                val profile = _uiState.value.user.copy(
                    uid = fbUser.uid,
                    name = fbUser.displayName ?: _uiState.value.user.name.ifBlank { "Dhaka Mart Member" },
                    email = fbUser.email.orEmpty(),
                    isLoggedIn = true,
                    isGoogleSignedIn = true
                )
                repo.saveUser(profile)
                _uiState.update { it.copy(user = profile) }
                firebase.writeUserDoc(fbUser.uid, profile, _uiState.value.addresses)
                attachUserListeners(fbUser.uid)
                prefillCheckoutForUser()
                onComplete(true, null)
            }.onFailure { err ->
                onComplete(false, err.message ?: "Google Sign-In failed.")
            }
        }
    }

    fun loginOrRegister(name: String, phone: String) {
        viewModelScope.launch {
            val uid = firebase.currentUid() ?: firebase.ensureSignedIn()?.uid.orEmpty()
            val user = _uiState.value.user.copy(
                uid = uid,
                name = name.ifBlank { _uiState.value.user.name.ifBlank { "Dhaka Mart Customer" } },
                phone = phone.trim(),
                isLoggedIn = true
            )
            repo.saveUser(user)
            _uiState.update { it.copy(user = user) }
            if (uid.isNotBlank()) firebase.writeUserDoc(uid, user, _uiState.value.addresses)
            prefillCheckoutForUser()
        }
    }

    fun logout() {
        viewModelScope.launch {
            val cleared = UserProfile()
            repo.saveUser(cleared)
            _uiState.update { it.copy(user = cleared) }
            val anonUser = firebase.signOutToAnonymous()
            if (anonUser != null) {
                _uiState.update { it.copy(user = UserProfile(uid = anonUser.uid)) }
                attachUserListeners(anonUser.uid)
            }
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
            firebase.currentUid()?.let { uid -> firebase.writeUserDoc(uid, _uiState.value.user, nextList) }
        }
    }

    fun deleteAddress(id: String) {
        viewModelScope.launch {
            val nextList = _uiState.value.addresses.filterNot { it.id == id }
            repo.saveAddresses(nextList)
            _uiState.update { it.copy(addresses = nextList) }
            firebase.currentUid()?.let { uid -> firebase.writeUserDoc(uid, _uiState.value.user, nextList) }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            repo.saveLanguage(lang)
            _uiState.update { it.copy(language = lang) }
        }
    }
}
