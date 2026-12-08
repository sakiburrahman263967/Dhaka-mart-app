package com.dhakamart.sareeapp.firebase

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.dhakamart.sareeapp.model.*
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.*
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

class FirebaseManager(private val context: Context) {

    private var initialized: Boolean = false
    private var firestore: FirebaseFirestore? = null
    private var auth: FirebaseAuth? = null
    private var analytics: FirebaseAnalytics? = null
    private var crashlytics: FirebaseCrashlytics? = null

    init {
        initIfConfigured()
    }

    val isReady: Boolean
        get() = initialized

    private fun initIfConfigured() {
        runCatching {
            val app = if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            }
            if (app != null) {
                val db = FirebaseFirestore.getInstance(app)
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
                runCatching { db.firestoreSettings = settings }

                firestore = db
                auth = FirebaseAuth.getInstance(app)
                analytics = FirebaseAnalytics.getInstance(context)
                crashlytics = FirebaseCrashlytics.getInstance().apply {
                    setCrashlyticsCollectionEnabled(true)
                }
                initialized = true
            }
        }.onFailure { err ->
            Log.w(TAG, "Firebase not configured yet: ${err.message}")
        }
    }

    suspend fun testConnection() {
        val db = firestore ?: return
        runCatching {
            db.collection("test").document("connection").get(Source.SERVER).await()
        }.onFailure { e ->
            val msg = e.message.orEmpty()
            if (msg.contains("offline", ignoreCase = true)) {
                Log.w(TAG, "Firestore is offline; using persistent offline cache.")
            }
        }
    }

    suspend fun ensureSignedIn(): FirebaseUser? {
        val fa = auth ?: return null
        fa.currentUser?.let { existing ->
            syncCrashlyticsUser(existing)
            return existing
        }
        return runCatching {
            val res = fa.signInAnonymously().await()
            res.user?.also { syncCrashlyticsUser(it) }
        }.onFailure { e ->
            Log.e(TAG, "Anonymous auth failed: ${e.message}", e)
            crashlytics?.recordException(e)
        }.getOrNull()
    }

    fun currentUid(): String? = auth?.currentUser?.uid

    fun currentFirebaseUser(): FirebaseUser? = auth?.currentUser

    suspend fun signInWithGoogleIdToken(idToken: String): Result<FirebaseUser> {
        val fa = auth ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        return runCatching {
            val existing = fa.currentUser
            val user = if (existing != null && existing.isAnonymous) {
                try {
                    existing.linkWithCredential(credential).await().user!!
                } catch (_: Exception) {
                    fa.signInWithCredential(credential).await().user!!
                }
            } else {
                fa.signInWithCredential(credential).await().user!!
            }
            syncCrashlyticsUser(user)
            analytics?.logEvent(FirebaseAnalytics.Event.LOGIN, Bundle().apply {
                putString(FirebaseAnalytics.Param.METHOD, "google")
            })
            user
        }
    }

    suspend fun signOutToAnonymous(): FirebaseUser? {
        val fa = auth ?: return null
        fa.signOut()
        return ensureSignedIn()
    }

    private fun syncCrashlyticsUser(user: FirebaseUser) {
        crashlytics?.setUserId(user.uid)
        analytics?.setUserId(user.uid)
    }

    // -------------------------------------------------------------------------
    // Firebase Analytics — Screen Tracking & E-Commerce Events
    // -------------------------------------------------------------------------

    fun logScreenView(screenName: String) {
        val fa = analytics ?: return
        val clean = screenName.substringBefore("/").ifBlank { "home" }
        fa.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, "DhakaMart_$clean")
        })
    }

    fun logViewItem(product: Product) {
        val fa = analytics ?: return
        fa.logEvent(FirebaseAnalytics.Event.VIEW_ITEM, Bundle().apply {
            putString(FirebaseAnalytics.Param.CURRENCY, "BDT")
            putDouble(FirebaseAnalytics.Param.VALUE, (product.priceTk ?: 0L).toDouble())
            putParcelableArrayList(FirebaseAnalytics.Param.ITEMS, arrayListOf(itemBundle(product, 1)))
        })
    }

    fun logAddToCart(product: Product, quantity: Int) {
        val fa = analytics ?: return
        val value = (product.priceTk ?: 0L) * quantity
        fa.logEvent(FirebaseAnalytics.Event.ADD_TO_CART, Bundle().apply {
            putString(FirebaseAnalytics.Param.CURRENCY, "BDT")
            putDouble(FirebaseAnalytics.Param.VALUE, value.toDouble())
            putParcelableArrayList(FirebaseAnalytics.Param.ITEMS, arrayListOf(itemBundle(product, quantity)))
        })
    }

    fun logAddToWishlist(product: Product) {
        val fa = analytics ?: return
        fa.logEvent(FirebaseAnalytics.Event.ADD_TO_WISHLIST, Bundle().apply {
            putString(FirebaseAnalytics.Param.CURRENCY, "BDT")
            putDouble(FirebaseAnalytics.Param.VALUE, (product.priceTk ?: 0L).toDouble())
            putParcelableArrayList(FirebaseAnalytics.Param.ITEMS, arrayListOf(itemBundle(product, 1)))
        })
    }

    fun logBeginCheckout(cart: List<CartItem>, subtotalTk: Long, couponCode: String = "") {
        val fa = analytics ?: return
        val items = ArrayList(cart.take(20).map { itemBundle(it.product, it.quantity) })
        fa.logEvent(FirebaseAnalytics.Event.BEGIN_CHECKOUT, Bundle().apply {
            putString(FirebaseAnalytics.Param.CURRENCY, "BDT")
            putDouble(FirebaseAnalytics.Param.VALUE, subtotalTk.toDouble())
            if (couponCode.isNotBlank()) putString(FirebaseAnalytics.Param.COUPON, couponCode)
            putParcelableArrayList(FirebaseAnalytics.Param.ITEMS, items)
        })
    }

    fun logPurchase(order: Order) {
        val fa = analytics ?: return
        val items = ArrayList(order.items.take(20).map { itemBundle(it.product, it.quantity) })
        fa.logEvent(FirebaseAnalytics.Event.PURCHASE, Bundle().apply {
            putString(FirebaseAnalytics.Param.TRANSACTION_ID, order.id)
            putString(FirebaseAnalytics.Param.CURRENCY, "BDT")
            putDouble(FirebaseAnalytics.Param.VALUE, order.totalTk.toDouble())
            putDouble(FirebaseAnalytics.Param.SHIPPING, order.deliveryTk.toDouble())
            if (order.couponCode.isNotBlank()) putString(FirebaseAnalytics.Param.COUPON, order.couponCode)
            putParcelableArrayList(FirebaseAnalytics.Param.ITEMS, items)
        })
    }

    private fun itemBundle(p: Product, qty: Int): Bundle = Bundle().apply {
        putString(FirebaseAnalytics.Param.ITEM_ID, p.sku.ifBlank { p.slug })
        putString(FirebaseAnalytics.Param.ITEM_NAME, p.name)
        putString(FirebaseAnalytics.Param.ITEM_CATEGORY, p.category.ifBlank { "Saree" })
        if (p.fabric.isNotBlank()) putString(FirebaseAnalytics.Param.ITEM_VARIANT, p.fabric)
        putDouble(FirebaseAnalytics.Param.PRICE, (p.priceTk ?: 0L).toDouble())
        putLong(FirebaseAnalytics.Param.QUANTITY, qty.toLong())
    }

    // -------------------------------------------------------------------------
    // Real-time Snapshot Listeners (Public Catalogue & Settings)
    // -------------------------------------------------------------------------

    fun listenProducts(onProducts: (List<Product>) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("products")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "products")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { parseProduct(it) }
                    if (list.isNotEmpty()) onProducts(list)
                }
            }
    }

    fun listenCategories(onCategories: (List<Category>) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("categories")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "categories")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { parseCategory(it) }
                    if (list.isNotEmpty()) onCategories(list)
                }
            }
    }

    fun listenOutlets(onOutlets: (List<Outlet>) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("outlets")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "outlets")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { parseOutlet(it) }
                    if (list.isNotEmpty()) onOutlets(list)
                }
            }
    }

    fun listenShopSettings(onSettings: (ShopSettings) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("settings").document("shop")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, "settings/shop")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    onSettings(parseShopSettings(snap))
                } else {
                    onSettings(ShopSettings())
                }
            }
    }

    // -------------------------------------------------------------------------
    // Real-time Snapshot Listeners (Owner-Scoped Users / Carts / Wishlists / Orders)
    // -------------------------------------------------------------------------

    fun listenCart(uid: String, onCart: (List<CartItem>) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("carts").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, "carts/$uid")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val rawItems = snap.get("items") as? List<*> ?: emptyList<Any>()
                    val items = rawItems.mapNotNull { parseCartItem(it as? Map<*, *>) }
                    onCart(items)
                }
            }
    }

    suspend fun writeCart(uid: String, items: List<CartItem>) {
        val db = firestore ?: return
        val path = "carts/$uid"
        val payload = hashMapOf(
            "ownerUid" to uid,
            "items" to items.take(100).map { cartItemToMap(it) },
            "updatedAt" to System.currentTimeMillis()
        )
        runCatching {
            db.collection("carts").document(uid).set(payload).await()
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.WRITE, path)
        }
    }

    fun listenWishlist(uid: String, onWishlist: (List<Product>) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("wishlists").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, "wishlists/$uid")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val rawItems = snap.get("items") as? List<*> ?: emptyList<Any>()
                    val items = rawItems.mapNotNull { parseProductMap(it as? Map<*, *>) }
                    onWishlist(items)
                }
            }
    }

    suspend fun writeWishlist(uid: String, items: List<Product>) {
        val db = firestore ?: return
        val path = "wishlists/$uid"
        val payload = hashMapOf(
            "ownerUid" to uid,
            "items" to items.take(200).map { productToMap(it) },
            "updatedAt" to System.currentTimeMillis()
        )
        runCatching {
            db.collection("wishlists").document(uid).set(payload).await()
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.WRITE, path)
        }
    }

    fun listenOrders(uid: String, onOrders: (List<Order>) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("orders")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "orders")
                    return@addSnapshotListener
                }
                if (snap != null) {
                    val list = snap.documents
                        .mapNotNull { parseOrder(it) }
                        .sortedByDescending { it.createdAt }
                    onOrders(list)
                }
            }
    }

    suspend fun writeOrder(uid: String, order: Order) {
        val db = firestore ?: return
        val path = "orders/${order.id}"
        val payload = hashMapOf(
            "id" to order.id,
            "userId" to uid,
            "status" to order.status.lowercase(),
            "createdAt" to order.createdAt,
            "updatedAt" to System.currentTimeMillis(),
            "expectedDelivery" to order.expectedDelivery,
            "customerName" to order.customerName.take(120),
            "phone" to order.phone.take(40),
            "address" to order.address.take(400),
            "city" to order.city.take(100),
            "deliveryArea" to order.deliveryArea.take(60),
            "paymentMethod" to order.paymentMethod.take(80),
            "couponCode" to order.couponCode.take(60),
            "subtotalTk" to order.subtotalTk,
            "deliveryTk" to order.deliveryTk,
            "discountTk" to order.discountTk,
            "totalTk" to order.totalTk,
            "items" to order.items.take(100).map { orderItemToMap(it) },
            "isGuest" to order.isGuest
        )
        runCatching {
            db.collection("orders").document(order.id).set(payload).await()
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.CREATE, path)
        }
    }

    suspend fun markOrderReturned(uid: String, orderId: String, req: ReturnRequest) {
        val db = firestore ?: return
        runCatching {
            db.collection("returns").document(req.requestNumber).set(
                hashMapOf(
                    "requestNumber" to req.requestNumber,
                    "userId" to uid,
                    "orderId" to orderId,
                    "productName" to req.productName.take(240),
                    "reason" to req.reason.take(240),
                    "createdAt" to req.createdAt,
                    "status" to req.status.take(120)
                )
            ).await()
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.CREATE, "returns/${req.requestNumber}")
        }
        runCatching {
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to "returned",
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.UPDATE, "orders/$orderId")
        }
    }

    fun listenUserDoc(uid: String, onUserDoc: (name: String, phone: String, email: String, addresses: List<Address>) -> Unit): ListenerRegistration? {
        val db = firestore ?: return null
        return db.collection("users").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, "users/$uid")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val name = snap.getString("name").orEmpty()
                    val phone = snap.getString("phone").orEmpty()
                    val email = snap.getString("email").orEmpty()
                    val rawAddrs = snap.get("addresses") as? List<*> ?: emptyList<Any>()
                    val addrs = rawAddrs.mapNotNull { parseAddressMap(it as? Map<*, *>) }
                    onUserDoc(name, phone, email, addrs)
                }
            }
    }

    suspend fun writeUserDoc(uid: String, profile: UserProfile, addresses: List<Address>) {
        val db = firestore ?: return
        val path = "users/$uid"
        val payload = hashMapOf(
            "uid" to uid,
            "name" to profile.name.take(120),
            "phone" to profile.phone.take(40),
            "email" to profile.email.take(160),
            "addresses" to addresses.take(20).map {
                mapOf(
                    "id" to it.id,
                    "label" to it.label,
                    "fullName" to it.fullName,
                    "phone" to it.phone,
                    "streetAddress" to it.streetAddress,
                    "cityDistrict" to it.cityDistrict,
                    "isDefault" to it.isDefault
                )
            },
            "updatedAt" to System.currentTimeMillis()
        )
        runCatching {
            db.collection("users").document(uid).set(payload).await()
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.WRITE, path)
        }
    }

    // -------------------------------------------------------------------------
    // Error Handler (Structured FirestoreErrorInfo)
    // -------------------------------------------------------------------------

    private fun handleFirestoreError(error: Throwable, operationType: OperationType, path: String?) {
        val u = auth?.currentUser
        val providers = JSONArray().apply {
            u?.providerData?.forEach { info ->
                put(JSONObject().apply {
                    put("providerId", info.providerId)
                    put("email", info.email ?: "")
                })
            }
        }
        val jsonInfo = JSONObject().apply {
            put("error", error.message ?: error.toString())
            put("operationType", operationType.value)
            put("path", path ?: "")
            put("authInfo", JSONObject().apply {
                put("userId", u?.uid ?: "")
                put("email", u?.email ?: "")
                put("emailVerified", u?.isEmailVerified ?: false)
                put("isAnonymous", u?.isAnonymous ?: true)
                put("providerInfo", providers)
            })
        }
        Log.e(TAG, "Firestore Error: $jsonInfo", error)
        crashlytics?.recordException(RuntimeException("Firestore Error: $jsonInfo", error))
    }

    // -------------------------------------------------------------------------
    // Safe Parsers & Serializers
    // -------------------------------------------------------------------------

    private fun parseProduct(doc: DocumentSnapshot): Product? {
        val data = doc.data ?: return null
        return parseProductMap(data, fallbackSlug = doc.id)
    }

    private fun parseProductMap(data: Map<*, *>?, fallbackSlug: String = ""): Product? {
        if (data == null) return null
        val name = (data["name"] as? String).orEmpty()
        val slug = (data["slug"] as? String).orEmpty().ifBlank { fallbackSlug }
        if (name.isBlank() || slug.isBlank()) return null
        val imgs = (data["images"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return Product(
            name = name,
            slug = slug,
            url = (data["url"] as? String).orEmpty(),
            priceTk = (data["price_tk"] as? Number)?.toLong() ?: (data["priceTk"] as? Number)?.toLong(),
            sku = (data["sku"] as? String).orEmpty(),
            productId = (data["product_id"] as? Number)?.toLong() ?: (data["productId"] as? Number)?.toLong(),
            tags = (data["tags"] as? String).orEmpty(),
            barcode = (data["barcode"] as? String).orEmpty(),
            colour = (data["colour"] as? String).orEmpty(),
            fabric = (data["fabric"] as? String).orEmpty(),
            category = (data["category"] as? String).orEmpty(),
            categorySlug = (data["category_slug"] as? String).orEmpty().ifBlank { (data["categorySlug"] as? String).orEmpty() },
            stock = (data["stock"] as? String).orEmpty().ifBlank { "in_stock" },
            image = (data["image"] as? String).orEmpty(),
            images = imgs,
            localImage = (data["local_image"] as? String).orEmpty().ifBlank { (data["localImage"] as? String).orEmpty() },
            description = (data["description"] as? String).orEmpty(),
            verified = (data["verified"] as? Boolean) ?: false
        )
    }

    private fun productToMap(p: Product): Map<String, Any?> = mapOf(
        "name" to p.name,
        "slug" to p.slug,
        "url" to p.url,
        "price_tk" to p.priceTk,
        "sku" to p.sku,
        "product_id" to p.productId,
        "tags" to p.tags,
        "barcode" to p.barcode,
        "colour" to p.colour,
        "fabric" to p.fabric,
        "category" to p.category,
        "category_slug" to p.categorySlug,
        "stock" to p.stock,
        "image" to p.image,
        "images" to p.images,
        "local_image" to p.localImage,
        "verified" to p.verified
    )

    private fun cartItemToMap(c: CartItem): Map<String, Any?> = mapOf(
        "selectedColour" to c.selectedColour,
        "quantity" to c.quantity,
        "product" to productToMap(c.product)
    )

    private fun parseCartItem(map: Map<*, *>?): CartItem? {
        if (map == null) return null
        val p = parseProductMap(map["product"] as? Map<*, *>) ?: return null
        val colour = (map["selectedColour"] as? String).orEmpty()
        val qty = (map["quantity"] as? Number)?.toInt() ?: 1
        return CartItem(product = p, selectedColour = colour, quantity = qty.coerceAtLeast(1))
    }

    private fun orderItemToMap(i: OrderItem): Map<String, Any?> = mapOf(
        "selectedColour" to i.selectedColour,
        "quantity" to i.quantity,
        "unitPriceTk" to i.unitPriceTk,
        "product" to productToMap(i.product)
    )

    private fun parseOrderItem(map: Map<*, *>?): OrderItem? {
        if (map == null) return null
        val p = parseProductMap(map["product"] as? Map<*, *>) ?: return null
        return OrderItem(
            product = p,
            selectedColour = (map["selectedColour"] as? String).orEmpty(),
            quantity = ((map["quantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            unitPriceTk = (map["unitPriceTk"] as? Number)?.toLong() ?: (p.priceTk ?: 0L)
        )
    }

    private fun parseOrder(doc: DocumentSnapshot): Order? {
        val data = doc.data ?: return null
        val id = (data["id"] as? String).orEmpty().ifBlank { doc.id }
        val rawItems = data["items"] as? List<*> ?: emptyList<Any>()
        val items = rawItems.mapNotNull { parseOrderItem(it as? Map<*, *>) }
        return Order(
            id = id,
            userId = (data["userId"] as? String).orEmpty(),
            createdAt = (data["createdAt"] as? String).orEmpty(),
            expectedDelivery = (data["expectedDelivery"] as? String).orEmpty(),
            status = (data["status"] as? String).orEmpty().ifBlank { "placed" },
            customerName = (data["customerName"] as? String).orEmpty(),
            phone = (data["phone"] as? String).orEmpty(),
            address = (data["address"] as? String).orEmpty(),
            city = (data["city"] as? String).orEmpty(),
            deliveryArea = (data["deliveryArea"] as? String).orEmpty(),
            paymentMethod = (data["paymentMethod"] as? String).orEmpty(),
            couponCode = (data["couponCode"] as? String).orEmpty(),
            subtotalTk = (data["subtotalTk"] as? Number)?.toLong() ?: 0L,
            deliveryTk = (data["deliveryTk"] as? Number)?.toLong() ?: 0L,
            discountTk = (data["discountTk"] as? Number)?.toLong() ?: 0L,
            totalTk = (data["totalTk"] as? Number)?.toLong() ?: 0L,
            items = items,
            isGuest = (data["isGuest"] as? Boolean) ?: true
        )
    }

    private fun parseCategory(doc: DocumentSnapshot): Category? {
        val name = doc.getString("name").orEmpty()
        val slug = doc.getString("slug").orEmpty().ifBlank { doc.id }
        if (name.isBlank() || slug.isBlank()) return null
        val count = (doc.get("product_count") as? Number)?.toInt()
            ?: (doc.get("productCount") as? Number)?.toInt() ?: 0
        return Category(name = name, slug = slug, productCount = count)
    }

    private fun parseOutlet(doc: DocumentSnapshot): Outlet? {
        val name = doc.getString("name").orEmpty()
        val address = doc.getString("address").orEmpty()
        if (name.isBlank() || address.isBlank()) return null
        val id = doc.getString("id").orEmpty().ifBlank { doc.id }
        val collections = (doc.get("collections") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return Outlet(
            id = id,
            name = name,
            address = address,
            phone = doc.getString("phone").orEmpty(),
            hours = doc.getString("hours").orEmpty(),
            image = doc.getString("image").orEmpty().ifBlank { doc.getString("photo").orEmpty() },
            lat = (doc.get("lat") as? Number)?.toDouble() ?: 23.78,
            lng = (doc.get("lng") as? Number)?.toDouble() ?: 90.38,
            collections = collections
        )
    }

    private fun parseShopSettings(doc: DocumentSnapshot): ShopSettings {
        val data = doc.data ?: return ShopSettings()
        val methods = when (val raw = data["payment_methods"] ?: data["paymentMethods"]) {
            is List<*> -> raw.mapNotNull { it as? String }.filter { it.isNotBlank() }
            is String -> raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        val rawCoupons = (data["coupons"] as? List<*>).orEmpty()
        val coupons = rawCoupons.mapNotNull { entry ->
            when (entry) {
                is Map<*, *> -> {
                    val code = (entry["code"] as? String).orEmpty().trim()
                    if (code.isBlank()) null
                    else CouponSetting(
                        code = code,
                        discountTk = (entry["discount_tk"] as? Number)?.toLong()
                            ?: (entry["discountTk"] as? Number)?.toLong() ?: 0L,
                        discountPercent = (entry["discount_percent"] as? Number)?.toInt()
                            ?: (entry["discountPercent"] as? Number)?.toInt() ?: 0,
                        minOrderTk = (entry["min_order_tk"] as? Number)?.toLong()
                            ?: (entry["minOrderTk"] as? Number)?.toLong() ?: 0L,
                        label = (entry["label"] as? String).orEmpty()
                    )
                }
                is String -> entry.trim().takeIf { it.isNotBlank() }?.let { CouponSetting(code = it) }
                else -> null
            }
        }
        return ShopSettings(
            deliveryChargeInsideDhaka = (data["delivery_charge_inside_dhaka"] as? Number)?.toLong(),
            deliveryChargeOutsideDhaka = (data["delivery_charge_outside_dhaka"] as? Number)?.toLong(),
            deliveryChargeInternational = (data["delivery_charge_international"] as? Number)?.toLong(),
            paymentMethods = methods,
            returnExchangeWindow = (data["return_exchange_window"] as? String).orEmpty().trim(),
            coupons = coupons,
            outletHours = (data["outlet_hours"] as? String).orEmpty().trim(),
            minimumOrderValueTk = (data["minimum_order_value_tk"] as? Number)?.toLong(),
            orderTrackingMethod = (data["order_tracking_method"] as? String).orEmpty().trim()
        )
    }

    private fun parseAddressMap(map: Map<*, *>?): Address? {
        if (map == null) return null
        val id = (map["id"] as? String).orEmpty()
        val street = (map["streetAddress"] as? String).orEmpty()
        if (id.isBlank() || street.isBlank()) return null
        return Address(
            id = id,
            label = (map["label"] as? String).orEmpty().ifBlank { "Home" },
            fullName = (map["fullName"] as? String).orEmpty(),
            phone = (map["phone"] as? String).orEmpty(),
            streetAddress = street,
            cityDistrict = (map["cityDistrict"] as? String).orEmpty().ifBlank { "Dhaka" },
            isDefault = (map["isDefault"] as? Boolean) ?: false
        )
    }

    companion object {
        private const val TAG = "DhakaMartFirebase"
    }
}
