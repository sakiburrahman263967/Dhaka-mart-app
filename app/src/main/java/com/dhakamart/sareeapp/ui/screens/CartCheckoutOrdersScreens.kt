package com.dhakamart.sareeapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.model.AppLanguage
import com.dhakamart.sareeapp.model.Order
import com.dhakamart.sareeapp.model.ReturnRequest
import com.dhakamart.sareeapp.model.ShopSettings
import com.dhakamart.sareeapp.ui.components.*
import com.dhakamart.sareeapp.ui.state.AppUiState
import com.dhakamart.sareeapp.ui.state.CheckoutDraft
import com.dhakamart.sareeapp.ui.theme.*

/** Screen 19: Cart */
@Composable
fun CartScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onUpdateQty: (slug: String, colour: String, delta: Int) -> Unit,
    onRemove: (slug: String, colour: String) -> Unit,
    onApplyCoupon: (String) -> String?,
    onCheckout: () -> Unit,
    onContinueShopping: () -> Unit
) {
    var promoInput by remember { mutableStateOf(state.checkoutDraft.promoCode) }
    var promoNote by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = "My Cart (${state.cartCount})",
            showBack = true,
            onBack = onBack
        )

        if (state.cart.isEmpty()) {
            NeuEmptyState(
                icon = Icons.Outlined.ShoppingBag,
                title = "Your cart is empty",
                subtitle = "Explore handpicked Kanchipuram, Katan, Jamdani & Bridal sarees.",
                ctaText = "Start shopping",
                onCtaClick = onContinueShopping,
                modifier = Modifier.weight(1f)
            )
            return
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(state.cart, key = { "${it.product.slug}_${it.selectedColour}" }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(20.dp)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssetOrUrlImage(
                        model = item.product.displayImageModel,
                        contentDescription = item.product.name,
                        modifier = Modifier
                            .size(width = 72.dp, height = 96.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = item.product.name,
                                style = DhakaTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove",
                                tint = DhakaTokens.AlertRed,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onRemove(item.product.slug, item.selectedColour) }
                            )
                        }
                        if (item.selectedColour.isNotBlank()) {
                            Text("Colour: ${item.selectedColour}", style = DhakaTokens.Caption)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = RustCore.formatPriceTk((item.product.priceTk ?: 0L) * item.quantity),
                                style = DhakaTokens.Price
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeuIconButton(
                                    icon = Icons.Filled.Remove,
                                    contentDescription = "Decrease",
                                    onClick = { onUpdateQty(item.product.slug, item.selectedColour, -1) },
                                    size = 32.dp
                                )
                                Text("${item.quantity}", style = DhakaTokens.Body.copy(fontWeight = FontWeight.Bold))
                                NeuIconButton(
                                    icon = Icons.Filled.Add,
                                    contentDescription = "Increase",
                                    onClick = { onUpdateQty(item.product.slug, item.selectedColour, 1) },
                                    size = 32.dp
                                )
                            }
                        }
                    }
                }
            }

            if (state.shopSettings.coupons.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuRaised(20.dp)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Promo Code", style = DhakaTokens.Heading2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NeuTextField(
                                value = promoInput,
                                onValueChange = { promoInput = it },
                                placeholder = "Enter promo code",
                                modifier = Modifier.weight(1f)
                            )
                            NeuSecondaryButton(
                                text = "Apply",
                                onClick = {
                                    promoNote = onApplyCoupon(promoInput)
                                }
                            )
                        }
                        if (promoNote != null) {
                            Text(promoNote!!, style = DhakaTokens.Caption)
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(20.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryLine("Subtotal", RustCore.formatPriceTk(state.cartSubtotalTk))
                    if (state.checkoutDraft.discountTk > 0L) {
                        SummaryLine(
                            "Discount (${state.checkoutDraft.promoCode})",
                            "-${RustCore.formatPriceTk(state.checkoutDraft.discountTk)}"
                        )
                    }
                    state.selectedDeliveryFeeTk?.let { fee ->
                        SummaryLine("Delivery charge", RustCore.formatPriceTk(fee))
                    }
                    GoldAccentRule()
                    SummaryLine("Total", RustCore.formatPriceTk(state.payableTotalTk), highlight = true)
                }
            }
        }

        val minOrder = state.shopSettings.minimumOrderValueTk
        val belowMin = minOrder != null && minOrder > 0L && state.cartSubtotalTk < minOrder
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DhakaTokens.BgSurface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (belowMin && minOrder != null) {
                Text(
                    text = "Minimum order value is ${RustCore.formatPriceTk(minOrder)}.",
                    color = DhakaTokens.AlertRed,
                    fontSize = 12.sp
                )
            }
            NeuPrimaryButton(
                text = "Proceed to Checkout",
                enabled = !belowMin,
                onClick = onCheckout,
                modifier = Modifier.fillMaxWidth()
            )
            NeuGhostButton(
                text = "Continue shopping",
                onClick = onContinueShopping,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (highlight) DhakaTokens.Heading2 else DhakaTokens.Body)
        Text(
            value,
            style = if (highlight) DhakaTokens.Price.copy(fontSize = 18.sp) else DhakaTokens.Body.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
private fun CheckoutStepper(step: Int) {
    val labels = listOf("1 Address", "2 Delivery", "3 Payment")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val active = (idx + 1) == step
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(if (active) Modifier.neuPressed(18.dp) else Modifier.neuSmall(18.dp))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) DhakaTokens.AccentRed else DhakaTokens.TextMuted
                )
            }
        }
    }
}

/** Screen 20: Checkout — Address Form */
@Composable
fun CheckoutAddressScreen(
    state: AppUiState,
    onUpdateDraft: ((CheckoutDraft) -> CheckoutDraft) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val draft = state.checkoutDraft
    val cities = remember { listOf("Dhaka", "Chattogram", "Sylhet", "Rajshahi", "Khulna", "Cumilla", "Outside Bangladesh") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Checkout", showBack = true, onBack = onBack)
        CheckoutStepper(step = 1)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (state.user.isLoggedIn) "Delivery Address (Pre-filled)" else "Guest Checkout — Delivery Address",
                style = DhakaTokens.Heading1
            )
            if (!state.user.isLoggedIn) {
                Text(
                    "No account needed. Track your order later using your order number & phone.",
                    style = DhakaTokens.Caption
                )
            }

            NeuTextField(
                value = draft.fullName,
                onValueChange = { v -> onUpdateDraft { it.copy(fullName = v) }; error = null },
                placeholder = "Full name",
                leadingIcon = Icons.Outlined.Person
            )
            NeuTextField(
                value = draft.phone,
                onValueChange = { v -> onUpdateDraft { it.copy(phone = v) }; error = null },
                placeholder = "Phone number (017XXXXXXXX)",
                leadingIcon = Icons.Outlined.Phone,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            NeuTextField(
                value = draft.streetAddress,
                onValueChange = { v -> onUpdateDraft { it.copy(streetAddress = v) }; error = null },
                placeholder = "House, Road, Area / Block",
                leadingIcon = Icons.Outlined.Home,
                singleLine = false
            )

            Text("City / District", style = DhakaTokens.Heading2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cities.take(4).forEach { city ->
                    NeuChip(
                        label = city,
                        selected = draft.cityDistrict == city,
                        onClick = { onUpdateDraft { it.copy(cityDistrict = city) } }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cities.drop(4).forEach { city ->
                    NeuChip(
                        label = city,
                        selected = draft.cityDistrict == city,
                        onClick = { onUpdateDraft { it.copy(cityDistrict = city) } }
                    )
                }
            }

            if (state.user.isLoggedIn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Save this address", style = DhakaTokens.Body)
                    Switch(
                        checked = draft.saveAddress,
                        onCheckedChange = { chk -> onUpdateDraft { it.copy(saveAddress = chk) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = DhakaTokens.AccentRed)
                    )
                }
            }

            if (error != null) {
                Text(error!!, color = DhakaTokens.AlertRed, fontSize = 13.sp)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            NeuPrimaryButton(
                text = "Continue to Delivery",
                onClick = {
                    val digits = draft.phone.filter { it.isDigit() }
                    when {
                        draft.fullName.trim().length < 2 -> error = "Please enter your full name."
                        digits.length < 11 -> error = "Enter a valid 11-digit phone number."
                        draft.streetAddress.trim().length < 5 -> error = "Enter your full delivery address."
                        else -> onNext()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Screen 21: Checkout — Delivery Options */
@Composable
fun CheckoutDeliveryScreen(
    state: AppUiState,
    onUpdateDraft: ((CheckoutDraft) -> CheckoutDraft) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val draft = state.checkoutDraft
    val isBn = state.language == AppLanguage.BN
    val options = listOf(
        "inside_dhaka" to (if (isBn) "ঢাকার ভেতরে" else "Inside Dhaka"),
        "outside_dhaka" to (if (isBn) "ঢাকার বাইরে" else "Outside Dhaka"),
        "international" to (if (isBn) "আন্তর্জাতিক ডেলিভারি" else "International")
    )

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = if (isBn) "ডেলিভারি" else "Delivery",
            showBack = true,
            onBack = onBack
        )
        CheckoutStepper(step = 2)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (isBn) "ডেলিভারি অপশন বেছে নিন" else "Choose Delivery Option",
                style = DhakaTokens.Heading1
            )

            options.forEach { (id, title) ->
                val selected = draft.deliveryArea == id
                val fee = state.shopSettings.deliveryFeeFor(id)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (selected) Modifier.neuPressed(20.dp) else Modifier.neuRaised(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onUpdateDraft { it.copy(deliveryArea = id) } }
                        .padding(16.dp)
                ) {
                    Text(
                        text = title,
                        style = DhakaTokens.Heading2.copy(
                            color = if (selected) DhakaTokens.AccentRed else DhakaTokens.TextCharcoal
                        )
                    )
                    if (fee != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(RustCore.formatPriceTk(fee), style = DhakaTokens.Price)
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            NeuPrimaryButton(
                text = if (isBn) "পেমেন্টে যান" else "Continue to Payment",
                onClick = onNext,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatPaymentLabel(raw: String): String = when (raw.trim().lowercase()) {
    "bkash" -> "bKash"
    "nagad" -> "Nagad"
    "cod" -> "Cash on Delivery"
    "sslcommerz" -> "SSLCommerz"
    "rocket" -> "Rocket"
    else -> raw.trim().replaceFirstChar { it.uppercase() }
}

/** Screen 22: Checkout — Payment (driven dynamically by Firestore settings/shop) */
@Composable
fun CheckoutPaymentScreen(
    state: AppUiState,
    onUpdateDraft: ((CheckoutDraft) -> CheckoutDraft) -> Unit,
    onPlaceOrder: () -> Unit,
    onBack: () -> Unit
) {
    val draft = state.checkoutDraft
    val isBn = state.language == AppLanguage.BN
    val methods = state.shopSettings.paymentMethods

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = if (isBn) "পেমেন্ট" else "Payment",
            showBack = true,
            onBack = onBack
        )
        CheckoutStepper(step = 3)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (methods.isNotEmpty()) {
                Text(
                    if (isBn) "পেমেন্ট পদ্ধতি নির্বাচন করুন" else "Payment Method",
                    style = DhakaTokens.Heading1
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuSmall(16.dp)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AssetOrUrlImage(
                        model = "file:///android_asset/brand/payment-logos.png",
                        contentDescription = "Payment Methods",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(28.dp).fillMaxWidth()
                    )
                }

                methods.forEach { method ->
                    val selected = draft.paymentMethod.equals(method, ignoreCase = true)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (selected) Modifier.neuPressed(20.dp) else Modifier.neuRaised(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onUpdateDraft { it.copy(paymentMethod = method) } }
                            .padding(16.dp)
                    ) {
                        Text(
                            text = formatPaymentLabel(method),
                            style = DhakaTokens.Heading2.copy(
                                color = if (selected) DhakaTokens.AccentRed else DhakaTokens.TextCharcoal
                            )
                        )
                    }
                }
            }

            if (state.lastError != null) {
                Text(state.lastError, color = DhakaTokens.AlertRed, fontSize = 13.sp)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryLine("Items (${state.cartCount})", RustCore.formatPriceTk(state.cartSubtotalTk))
                if (draft.discountTk > 0L) {
                    SummaryLine("Discount (${draft.promoCode})", "-${RustCore.formatPriceTk(draft.discountTk)}")
                }
                state.selectedDeliveryFeeTk?.let { fee ->
                    SummaryLine("Delivery charge", RustCore.formatPriceTk(fee))
                }
                GoldAccentRule()
                SummaryLine("Total Payable", RustCore.formatPriceTk(state.payableTotalTk), highlight = true)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            NeuPrimaryButton(
                text = if (isBn) "অর্ডার নিশ্চিত করুন" else "Place Order",
                onClick = onPlaceOrder,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Screen 23: Order Success */
@Composable
fun OrderSuccessScreen(
    order: Order?,
    onTrackOrder: (String) -> Unit,
    onContinueShopping: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neuLarge(24.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = "Success",
                tint = DhakaTokens.SuccessGreen,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("Order placed!", style = DhakaTokens.DisplayHero)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Thank you for shopping with Dhaka Mart.",
                style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted)
            )

            if (order != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .neuPressed(18.dp)
                        .clickable {
                            clipboard.setText(AnnotatedString(order.id))
                            copied = true
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = order.id,
                        style = DhakaTokens.Heading1.copy(color = DhakaTokens.AccentRed)
                    )
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = DhakaTokens.AccentRed, modifier = Modifier.size(18.dp))
                }
                if (copied) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Order number copied", fontSize = 12.sp, color = DhakaTokens.SuccessGreen)
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (order.expectedDelivery.isNotBlank()) {
                    Text("Tracking: ${order.expectedDelivery}", style = DhakaTokens.Body)
                }
                Text("Total: ${RustCore.formatPriceTk(order.totalTk)}", style = DhakaTokens.Price)
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (order != null) {
                NeuPrimaryButton(
                    text = "Track Order",
                    onClick = { onTrackOrder(order.id) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            NeuSecondaryButton(
                text = "Continue Shopping",
                onClick = onContinueShopping,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Screen 24: Order List */
@Composable
fun OrderListScreen(
    orders: List<Order>,
    onBack: () -> Unit,
    onOpenOrder: (String) -> Unit,
    onShopNow: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "My Orders", showBack = true, onBack = onBack)

        if (orders.isEmpty()) {
            NeuEmptyState(
                icon = Icons.Outlined.ReceiptLong,
                title = "No orders yet",
                subtitle = "Your placed saree orders will appear here for two-tap reordering and tracking.",
                ctaText = "Browse Sarees",
                onCtaClick = onShopNow,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(orders, key = { it.id }) { order ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuRaised(20.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenOrder(order.id) }
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(order.id, style = DhakaTokens.Heading2)
                            NeuBadge(
                                text = order.status.replaceFirstChar { it.uppercase() },
                                color = when (order.status.lowercase()) {
                                    "delivered" -> DhakaTokens.SuccessGreen
                                    "returned" -> DhakaTokens.AlertRed
                                    else -> DhakaTokens.AccentRed
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${order.items.sumOf { it.quantity }} item(s) • ${order.createdAt}", style = DhakaTokens.Caption)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(RustCore.formatPriceTk(order.totalTk), style = DhakaTokens.Price)
                    }
                }
            }
        }
    }
}

/** Screen 25: Order Tracking (live Firestore status: placed -> confirmed -> shipped -> delivered) */
@Composable
fun OrderTrackingScreen(
    orderId: String,
    orders: List<Order>,
    shopSettings: ShopSettings = ShopSettings(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val order = orders.firstOrNull { it.id == orderId }
    val steps = listOf(
        "placed" to "Placed",
        "confirmed" to "Confirmed",
        "shipped" to "Shipped",
        "delivered" to "Delivered"
    )
    val statusLower = order?.status?.lowercase().orEmpty()
    val activeIdx = when (statusLower) {
        "delivered" -> 3
        "shipped" -> 2
        "confirmed" -> 1
        else -> 0
    }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Track Order", showBack = true, onBack = onBack)

        if (order == null) {
            NeuEmptyState(
                icon = Icons.Outlined.LocalShipping,
                title = "Order not found",
                subtitle = "Check your order number and try again.",
                ctaText = "Go Back",
                onCtaClick = onBack,
                modifier = Modifier.weight(1f)
            )
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Order ${order.id}", style = DhakaTokens.Heading1)
                    NeuBadge(
                        text = order.status.replaceFirstChar { it.uppercase() },
                        color = when (statusLower) {
                            "delivered" -> DhakaTokens.SuccessGreen
                            "returned" -> DhakaTokens.AlertRed
                            else -> DhakaTokens.AccentRed
                        }
                    )
                }
                val trackingInfo = shopSettings.orderTrackingMethod.ifBlank { order.expectedDelivery }
                if (trackingInfo.isNotBlank()) {
                    Text("Tracking: $trackingInfo", style = DhakaTokens.Body)
                }
                Text("Address: ${order.address}, ${order.city}", style = DhakaTokens.Caption)
            }

            Column(
                modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Live Order Status", style = DhakaTokens.Heading2)
                if (statusLower == "returned") {
                    Text(
                        "Return / Exchange requested for this order.",
                        style = DhakaTokens.Body.copy(color = DhakaTokens.AlertRed, fontWeight = FontWeight.SemiBold)
                    )
                } else {
                    steps.forEachIndexed { idx, (_, label) ->
                        val done = idx <= activeIdx
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (done) DhakaTokens.SuccessGreen else DhakaTokens.ShadowDark),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) {
                                    Text("✓", color = DhakaTokens.ShadowLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    label,
                                    style = DhakaTokens.Body.copy(
                                        fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                                        color = if (done) DhakaTokens.TextCharcoal else DhakaTokens.TextMuted
                                    )
                                )
                                if (idx == 0) Text(order.createdAt, style = DhakaTokens.Caption)
                            }
                        }
                    }
                }
            }

            NeuSecondaryButton(
                text = "Call Shop (01958-344155)",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01958344155")))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Screen 26: Order Detail (with Flow 4 Reorder & Flow 5 Return/Exchange) */
@Composable
fun OrderDetailScreen(
    orderId: String,
    orders: List<Order>,
    onBack: () -> Unit,
    onTrackOrder: (String) -> Unit,
    onBuyAgain: (Order) -> Unit,
    onReturnExchange: (String) -> Unit
) {
    val order = orders.firstOrNull { it.id == orderId }
    val clipboard = LocalClipboardManager.current
    var invoiceSaved by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Order Details", showBack = true, onBack = onBack)

        if (order == null) {
            NeuEmptyState(
                icon = Icons.Outlined.ReceiptLong,
                title = "Order not found",
                subtitle = "",
                ctaText = "Back",
                onCtaClick = onBack,
                modifier = Modifier.weight(1f)
            )
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(order.id, style = DhakaTokens.Heading1)
                    NeuBadge(order.status.replaceFirstChar { it.uppercase() })
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Placed: ${order.createdAt}", style = DhakaTokens.Caption)
                if (order.paymentMethod.isNotBlank()) {
                    Text("Payment: ${formatPaymentLabel(order.paymentMethod)}", style = DhakaTokens.Caption)
                }
                Text("Deliver to: ${order.customerName} (${order.phone})", style = DhakaTokens.Body)
                Text("${order.address}, ${order.city}", style = DhakaTokens.Caption)
            }

            Column(
                modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Items", style = DhakaTokens.Heading2)
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.product.name, style = DhakaTokens.Body)
                            Text("Qty: ${item.quantity} • ${item.selectedColour}", style = DhakaTokens.Caption)
                        }
                        Text(RustCore.formatPriceTk(item.unitPriceTk * item.quantity), style = DhakaTokens.Price)
                    }
                }
                if (order.discountTk > 0L) {
                    SummaryLine("Discount", "-${RustCore.formatPriceTk(order.discountTk)}")
                }
                if (order.deliveryTk > 0L) {
                    SummaryLine("Delivery", RustCore.formatPriceTk(order.deliveryTk))
                }
                GoldAccentRule()
                SummaryLine("Total", RustCore.formatPriceTk(order.totalTk), highlight = true)
            }

            NeuPrimaryButton(
                text = "Buy Again",
                onClick = { onBuyAgain(order) },
                modifier = Modifier.fillMaxWidth()
            )
            NeuSecondaryButton(
                text = "Track Order",
                onClick = { onTrackOrder(order.id) },
                modifier = Modifier.fillMaxWidth()
            )
            NeuSecondaryButton(
                text = "Return / Exchange",
                onClick = { onReturnExchange(order.id) },
                modifier = Modifier.fillMaxWidth()
            )
            NeuGhostButton(
                text = if (invoiceSaved) "Invoice summary copied" else "Copy Invoice Summary",
                onClick = {
                    val summary = buildString {
                        appendLine("Dhaka Mart Invoice — ${order.id}")
                        appendLine("Date: ${order.createdAt}")
                        appendLine("Customer: ${order.customerName} (${order.phone})")
                        order.items.forEach {
                            appendLine("- ${it.product.name} x${it.quantity}: ${RustCore.formatPriceTk(it.unitPriceTk * it.quantity)}")
                        }
                        appendLine("Total: ${RustCore.formatPriceTk(order.totalTk)}")
                    }
                    clipboard.setText(AnnotatedString(summary))
                    invoiceSaved = true
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

/** Screen 27: Return / Exchange Request */
@Composable
fun ReturnExchangeScreen(
    orderId: String,
    orders: List<Order>,
    shopSettings: ShopSettings = ShopSettings(),
    onBack: () -> Unit,
    onSubmit: (orderId: String, productName: String, reason: String) -> ReturnRequest
) {
    val order = orders.firstOrNull { it.id == orderId }
    val itemNames = order?.items?.map { it.product.name }.orEmpty().ifEmpty { listOf("Order Item") }
    var selectedItem by remember { mutableStateOf(itemNames.first()) }
    val reasons = listOf("Colour mismatch", "Size / drape issue", "Damaged in delivery", "Exchange for another saree")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var submittedReq by remember { mutableStateOf<ReturnRequest?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Return / Exchange", showBack = true, onBack = onBack)

        if (submittedReq != null) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier.fillMaxWidth().neuLarge(24.dp).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.CheckCircle, null, tint = DhakaTokens.SuccessGreen, modifier = Modifier.size(56.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Request Submitted", style = DhakaTokens.Heading1)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Request #${submittedReq!!.requestNumber}", style = DhakaTokens.Price)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Our team will call you to confirm the return window and pickup details.",
                        style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    NeuPrimaryButton(text = "Back to Orders", onClick = onBack, modifier = Modifier.fillMaxWidth())
                }
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Select Item", style = DhakaTokens.Heading2)
            itemNames.forEach { name ->
                NeuChip(
                    label = name,
                    selected = selectedItem == name,
                    onClick = { selectedItem = name },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text("Reason", style = DhakaTokens.Heading2)
            reasons.forEach { r ->
                NeuChip(
                    label = r,
                    selected = selectedReason == r,
                    onClick = { selectedReason = r },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (shopSettings.returnExchangeWindow.isNotBlank()) {
                Column(modifier = Modifier.fillMaxWidth().neuRaised(18.dp).padding(14.dp)) {
                    Text("Return / Exchange Window", style = DhakaTokens.Heading2)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        shopSettings.returnExchangeWindow,
                        style = DhakaTokens.Caption
                    )
                }
            }

            NeuPrimaryButton(
                text = "Submit Request",
                onClick = { submittedReq = onSubmit(orderId, selectedItem, selectedReason) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
