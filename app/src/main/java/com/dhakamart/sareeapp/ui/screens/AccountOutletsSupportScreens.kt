package com.dhakamart.sareeapp.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.dhakamart.sareeapp.BuildConfig
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.model.Address
import com.dhakamart.sareeapp.model.AppLanguage
import com.dhakamart.sareeapp.model.Outlet
import com.dhakamart.sareeapp.model.Product
import com.dhakamart.sareeapp.model.ShopSettings
import com.dhakamart.sareeapp.ui.components.*
import com.dhakamart.sareeapp.ui.state.AppUiState
import com.dhakamart.sareeapp.ui.theme.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.MapsApiSettings
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

/** Screen 28: Wishlist */
@Composable
fun WishlistScreen(
    state: AppUiState,
    onOpenProduct: (Product) -> Unit,
    onMoveToCart: (Product) -> Unit,
    onRemove: (Product) -> Unit,
    onOpenCart: () -> Unit,
    onStartShopping: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = "My Wishlist",
            onCartClick = onOpenCart,
            cartCount = state.cartCount
        )

        if (state.wishlist.isEmpty()) {
            NeuEmptyState(
                icon = Icons.Outlined.FavoriteBorder,
                title = "No favourites yet",
                subtitle = "Tap the heart on any saree to save it here for later.",
                ctaText = "Explore Sarees",
                onCtaClick = onStartShopping,
                modifier = Modifier.weight(1f)
            )
            return
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(state.wishlist, key = { it.slug }) { prod ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(DhakaTokens.RadiusCard)
                        .clip(cardShape(DhakaTokens.RadiusCard))
                        .clickable { onOpenProduct(prod) }
                        .padding(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(DhakaTokens.RadiusImage))
                            .background(DhakaTokens.ShadowLight)
                    ) {
                        AssetOrUrlImage(
                            model = prod.displayImageModel,
                            contentDescription = prod.name,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(30.dp)
                                .neuSmall(15.dp)
                                .clip(CircleShape)
                                .clickable { onRemove(prod) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, "Remove", tint = DhakaTokens.AlertRed, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(prod.name, style = DhakaTokens.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(RustCore.formatPriceTk(prod.priceTk), style = DhakaTokens.Price)
                    Spacer(modifier = Modifier.height(8.dp))
                    NeuPrimaryButton(
                        text = "Move to Cart",
                        enabled = prod.isInStock,
                        onClick = { onMoveToCart(prod) },
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    )
                }
            }
        }
    }
}

/** Screen 29: Account */
@Composable
fun AccountScreen(
    state: AppUiState,
    onOpenLogin: () -> Unit,
    onOpenProfileAddresses: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenOutlets: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCart: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
    ) {
        NeuTopBar(
            title = "Account",
            onCartClick = onOpenCart,
            cartCount = state.cartCount
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(20.dp)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.user.isLoggedIn) state.user.name else "Guest Shopper",
                        style = DhakaTokens.Heading1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.user.isLoggedIn) state.user.phone else "Sign in to sync saved addresses & orders",
                        style = DhakaTokens.Caption
                    )
                }
                if (state.user.isLoggedIn) {
                    NeuSecondaryButton(text = "Edit", onClick = onOpenProfileAddresses)
                } else {
                    NeuPrimaryButton(text = "Sign In", onClick = onOpenLogin)
                }
            }

            AccountMenuRow(Icons.Outlined.ReceiptLong, "My Orders (${state.orders.size})", onOpenOrders)
            AccountMenuRow(Icons.Outlined.LocationOn, "My Addresses (${state.addresses.size})", onOpenProfileAddresses)
            AccountMenuRow(Icons.Outlined.FavoriteBorder, "My Wishlist (${state.wishlist.size})", onOpenWishlist)
            AccountMenuRow(Icons.Outlined.Storefront, "Our Outlets (3)", onOpenOutlets)
            AccountMenuRow(
                Icons.Outlined.Language,
                "Language: ${if (state.language == AppLanguage.BN) "বাংলা" else "English"}",
                onOpenLanguage
            )
            AccountMenuRow(Icons.Outlined.HelpOutline, "Help & FAQ (Hotline 01958-344155)", onOpenHelp)
            AccountMenuRow(Icons.Outlined.Call, "Contact Us / WhatsApp", onOpenContact)
            AccountMenuRow(Icons.Outlined.Info, "About Dhaka Mart", onOpenAbout)
            AccountMenuRow(Icons.Outlined.Settings, "App Settings", onOpenSettings)

            if (state.user.isLoggedIn) {
                NeuSecondaryButton(
                    text = "Logout",
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Dhaka Mart Saree App v${BuildConfig.VERSION_NAME}",
                style = DhakaTokens.Caption,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .neuRaised(18.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = DhakaTokens.AccentRed, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, style = DhakaTokens.Body.copy(fontWeight = FontWeight.Medium))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = DhakaTokens.TextMuted)
    }
}

/** Screen 30: Profile Edit + Saved Addresses */
@Composable
fun ProfileAddressesScreen(
    state: AppUiState,
    onSaveProfile: (name: String, phone: String) -> Unit,
    onSaveAddress: (Address) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onBack: () -> Unit
) {
    var name by remember(state.user) { mutableStateOf(state.user.name) }
    var phone by remember(state.user) { mutableStateOf(state.user.phone) }
    var addrName by remember { mutableStateOf(state.user.name) }
    var addrPhone by remember { mutableStateOf(state.user.phone) }
    var addrStreet by remember { mutableStateOf("") }
    var addrCity by remember { mutableStateOf("Dhaka") }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Profile & Addresses", showBack = true, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Profile", style = DhakaTokens.Heading1)
            NeuTextField(value = name, onValueChange = { name = it }, placeholder = "Full name")
            NeuTextField(
                value = phone,
                onValueChange = { phone = it },
                placeholder = "Phone number",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            NeuPrimaryButton(
                text = "Save Profile",
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onSaveProfile(name, phone)
                        savedMsg = "Profile saved."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (savedMsg != null) {
                Text(savedMsg!!, color = DhakaTokens.SuccessGreen, fontSize = 13.sp)
            }

            GoldAccentRule()

            Text("Saved Addresses", style = DhakaTokens.Heading1)
            if (state.addresses.isEmpty()) {
                Text("No saved addresses yet.", style = DhakaTokens.Caption)
            } else {
                state.addresses.forEach { addr ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuRaised(18.dp)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${addr.fullName} (${addr.phone})", style = DhakaTokens.Heading2)
                            Text("${addr.streetAddress}, ${addr.cityDistrict}", style = DhakaTokens.Caption)
                        }
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = DhakaTokens.AlertRed,
                            modifier = Modifier.clickable { onDeleteAddress(addr.id) }
                        )
                    }
                }
            }

            Text("Add New Address", style = DhakaTokens.Heading2)
            NeuTextField(value = addrName, onValueChange = { addrName = it }, placeholder = "Recipient name")
            NeuTextField(
                value = addrPhone,
                onValueChange = { addrPhone = it },
                placeholder = "Phone (017XXXXXXXX)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            NeuTextField(value = addrStreet, onValueChange = { addrStreet = it }, placeholder = "House, Road, Area")
            NeuTextField(value = addrCity, onValueChange = { addrCity = it }, placeholder = "City / District")
            NeuSecondaryButton(
                text = "Add Address",
                onClick = {
                    if (addrName.isNotBlank() && addrStreet.isNotBlank()) {
                        onSaveAddress(
                            Address(
                                id = "addr_${System.currentTimeMillis()}",
                                fullName = addrName.trim(),
                                phone = addrPhone.trim(),
                                streetAddress = addrStreet.trim(),
                                cityDistrict = addrCity.trim().ifBlank { "Dhaka" },
                                isDefault = state.addresses.isEmpty()
                            )
                        )
                        addrStreet = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Screen 31a: Outlets List */
@Composable
fun OutletsListScreen(
    outlets: List<Outlet>,
    shopSettings: ShopSettings = ShopSettings(),
    onBack: () -> Unit,
    onOpenOutlet: (Outlet) -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Our Outlets", showBack = true, onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(outlets, key = { it.id }) { outlet ->
                val displayHours = shopSettings.outletHours.ifBlank { outlet.hours }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(20.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenOutlet(outlet) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssetOrUrlImage(
                        model = outlet.assetImageModel,
                        contentDescription = outlet.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(outlet.name, style = DhakaTokens.Heading1)
                    Text(outlet.address, style = DhakaTokens.Body)
                    Text("Phone: ${outlet.phone}", style = DhakaTokens.Caption)
                    if (displayHours.isNotBlank()) {
                        Text("Hours: $displayHours", style = DhakaTokens.Caption)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NeuPrimaryButton(
                            text = "Call",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${outlet.phone}")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        NeuSecondaryButton(
                            text = "Directions",
                            onClick = {
                                runCatching {
                                    val geo = Uri.parse("geo:0,0?q=${Uri.encode("${outlet.name}, ${outlet.address}")}")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geo))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/** Screen 31b: Outlet Detail (with Google Maps SDK MapView when MAPS_API_KEY is configured) */
@Composable
fun OutletDetailScreen(
    outletId: String,
    outlets: List<Outlet>,
    shopSettings: ShopSettings = ShopSettings(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val outlet = outlets.firstOrNull { it.id == outletId }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = outlet?.name ?: "Outlet", showBack = true, onBack = onBack)

        if (outlet == null) {
            NeuEmptyState(Icons.Outlined.Storefront, "Outlet not found", "", "Back", onBack, Modifier.weight(1f))
            return
        }

        val displayHours = shopSettings.outletHours.ifBlank { outlet.hours }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AssetOrUrlImage(
                model = outlet.assetImageModel,
                contentDescription = outlet.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
            Column(modifier = Modifier.fillMaxWidth().neuLarge(24.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(outlet.name, style = DhakaTokens.DisplayHero)
                Text(outlet.address, style = DhakaTokens.Body)
                Text("Phone: ${outlet.phone}", style = DhakaTokens.Body.copy(fontWeight = FontWeight.SemiBold, color = DhakaTokens.AccentRed))
                if (displayHours.isNotBlank()) {
                    Text("Opening hours: $displayHours", style = DhakaTokens.Caption)
                }
            }

            if (BuildConfig.MAPS_API_KEY.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(20.dp)
                        .padding(8.dp)
                ) {
                    OutletMapView(
                        outlet = outlet,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }

            if (outlet.collections.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp)) {
                    Text("Collections Available", style = DhakaTokens.Heading2)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(outlet.collections.joinToString(" • "), style = DhakaTokens.Body)
                }
            }

            NeuPrimaryButton(
                text = "Call ${outlet.phone}",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${outlet.phone}")))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            NeuSecondaryButton(
                text = "Open in Google Maps",
                onClick = {
                    runCatching {
                        val geo = Uri.parse("geo:${outlet.lat},${outlet.lng}?q=${Uri.encode("${outlet.name}, ${outlet.address}")}")
                        context.startActivity(Intent(Intent.ACTION_VIEW, geo))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun OutletMapView(outlet: Outlet, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var created by remember(outlet.id) { mutableStateOf(false) }
    val mapView = remember(outlet.id) {
        MapsApiSettings.addInternalUsageAttributionId(context, "gmp_mcp_codeassist_v1_aistudio")
        MapView(context)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> if (!created) {
                    mapView.onCreate(Bundle())
                    created = true
                }
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (created) {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    AndroidView(
        factory = {
            if (!created) {
                mapView.onCreate(Bundle())
                created = true
            }
            mapView.apply {
                getMapAsync { googleMap ->
                    val pos = LatLng(outlet.lat, outlet.lng)
                    googleMap.clear()
                    googleMap.addMarker(
                        MarkerOptions()
                            .position(pos)
                            .title(outlet.name)
                            .snippet(outlet.address)
                    )
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 15f))
                }
            }
        },
        modifier = modifier
    )
}

/** Screen 32a: Help / FAQ (driven dynamically by Firestore settings/shop + outlets) */
@Composable
fun HelpFaqScreen(
    language: AppLanguage,
    shopSettings: ShopSettings = ShopSettings(),
    outlets: List<Outlet> = emptyList(),
    onBack: () -> Unit,
    onOpenContact: () -> Unit
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BN
    val faqs = remember(shopSettings, outlets) {
        buildList {
            val deliveryLines = listOfNotNull(
                shopSettings.deliveryChargeInsideDhaka?.let { "Inside Dhaka: ${RustCore.formatPriceTk(it)}" },
                shopSettings.deliveryChargeOutsideDhaka?.let { "Outside Dhaka: ${RustCore.formatPriceTk(it)}" },
                shopSettings.deliveryChargeInternational?.let { "International: ${RustCore.formatPriceTk(it)}" }
            )
            if (deliveryLines.isNotEmpty()) {
                add("Delivery Charges" to deliveryLines.joinToString("\n"))
            }
            if (shopSettings.paymentMethods.isNotEmpty()) {
                add("Payment Methods" to shopSettings.paymentMethods.joinToString(", "))
            }
            if (shopSettings.returnExchangeWindow.isNotBlank()) {
                add("Return & Exchange" to shopSettings.returnExchangeWindow)
            }
            if (shopSettings.outletHours.isNotBlank()) {
                add("Outlet Hours" to shopSettings.outletHours)
            }
            if (shopSettings.orderTrackingMethod.isNotBlank()) {
                add("Order Tracking" to shopSettings.orderTrackingMethod)
            }
            if (outlets.isNotEmpty()) {
                add(
                    "Showrooms / Outlets" to outlets.joinToString("\n") {
                        "${it.name}: ${it.address} (${it.phone})"
                    }
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = if (isBn) "সাহায্য ও প্রশ্ন" else "Help & FAQ", showBack = true, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().neuLarge(22.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Hotline: 01958-344155", style = DhakaTokens.Heading1.copy(color = DhakaTokens.AccentRed))
                Text("Email: mail@dhakamart.fashion", style = DhakaTokens.Body)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeuPrimaryButton(
                        text = "Call Hotline",
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01958344155"))) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    NeuSecondaryButton(
                        text = "WhatsApp",
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/8801958344155"))) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            faqs.forEach { (q, a) ->
                Column(modifier = Modifier.fillMaxWidth().neuRaised(18.dp).padding(14.dp)) {
                    Text(q, style = DhakaTokens.Heading2)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(a, style = DhakaTokens.Body)
                }
            }

            NeuSecondaryButton(text = "Contact Us", onClick = onOpenContact, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Screen 32b: Contact */
@Composable
fun ContactScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Contact Us", showBack = true, onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dhaka Mart Customer Care", style = DhakaTokens.Heading1)
                Text("Hotline: 01958-344155", style = DhakaTokens.Body)
                Text("Email: mail@dhakamart.fashion", style = DhakaTokens.Body)
                Text("Website: https://dhakamart.fashion", style = DhakaTokens.Caption)
            }
            NeuPrimaryButton(
                text = "Call 01958-344155",
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01958344155"))) } },
                modifier = Modifier.fillMaxWidth()
            )
            NeuSecondaryButton(
                text = "Chat on WhatsApp",
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/8801958344155"))) } },
                modifier = Modifier.fillMaxWidth()
            )
            NeuSecondaryButton(
                text = "Send Email",
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:mail@dhakamart.fashion"))) } },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Screen 32c: About Dhaka Mart */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "About Dhaka Mart", showBack = true, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().neuLarge(24.dp).padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                AssetOrUrlImage(
                    model = "file:///android_asset/brand/logo.png",
                    contentDescription = "Dhaka Mart",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(40.dp).fillMaxWidth(0.7f)
                )
            }

            Column(modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Luxury Fashion & Lifestyle", style = DhakaTokens.Heading1)
                Text(
                    "Dhaka Mart (dhakamart.fashion) offers curated Kanchipuram, Katan, Jamdani, Georgette, Kashmiri Kani, Bridal wear, and women's ethnic collections across Bangladesh with three Dhaka outlets (Dhanmondi, Mirpur 1, Uttara) and nationwide/international delivery.",
                    style = DhakaTokens.Body
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth().neuSmall(16.dp).padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                AssetOrUrlImage(
                    model = "file:///android_asset/brand/sister-concern-logo.png",
                    contentDescription = "Sister Concern",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(34.dp).fillMaxWidth()
                )
            }
        }
    }
}

/** Screen 32d: Settings */
@Composable
fun SettingsScreen(
    state: AppUiState,
    onOpenLanguage: () -> Unit,
    onBack: () -> Unit
) {
    var orderAlerts by remember { mutableStateOf(true) }
    var wifiOnlyVideo by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Settings", showBack = true, onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().neuRaised(18.dp).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Order status updates", style = DhakaTokens.Heading2)
                    Text("Show local order updates in Account", style = DhakaTokens.Caption)
                }
                Switch(
                    checked = orderAlerts,
                    onCheckedChange = { orderAlerts = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = DhakaTokens.AccentRed)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().neuRaised(18.dp).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Data saver for hero video", style = DhakaTokens.Heading2)
                    Text("Show poster image until tapped on mobile data", style = DhakaTokens.Caption)
                }
                Switch(
                    checked = wifiOnlyVideo,
                    onCheckedChange = { wifiOnlyVideo = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = DhakaTokens.AccentRed)
                )
            }

            AccountMenuRow(
                icon = Icons.Outlined.Language,
                title = "Language (${if (state.language == AppLanguage.BN) "বাংলা" else "English"})",
                onClick = onOpenLanguage
            )
        }
    }
}

/** Screen 32e: Language Switch (English / বাংলা) */
@Composable
fun LanguageScreen(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Language / ভাষা", showBack = true, onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Choose your preferred language. Product names stay in English everywhere.",
                style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted)
            )
            NeuChip(
                label = "English (Default)",
                selected = current == AppLanguage.EN,
                onClick = { onSelect(AppLanguage.EN) },
                modifier = Modifier.fillMaxWidth()
            )
            NeuChip(
                label = "বাংলা (Delivery, Payment & Help trust screens)",
                selected = current == AppLanguage.BN,
                onClick = { onSelect(AppLanguage.BN) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
