package com.dhakamart.sareeapp.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.model.Product
import com.dhakamart.sareeapp.model.ReviewItem
import com.dhakamart.sareeapp.model.SearchResult
import com.dhakamart.sareeapp.ui.components.*
import com.dhakamart.sareeapp.ui.state.AppUiState
import com.dhakamart.sareeapp.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Screen 14: Product Detail */
@Composable
fun ProductDetailScreen(
    slug: String,
    state: AppUiState,
    onViewItem: (Product) -> Unit,
    onLoadGallery: suspend (Product) -> List<Any>,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenGallery: (Product) -> Unit,
    onOpenReviews: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product, String, Int) -> Unit,
    onBuyNow: (Product, String, Int) -> Unit,
    onOpenProduct: (Product) -> Unit
) {
    val context = LocalContext.current
    val product = remember(slug, state.catalogueVersion) { RustCore.getProductBySlug(slug) }

    if (product == null) {
        Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
            NeuTopBar(title = "Product", showBack = true, onBack = onBack, onCartClick = onOpenCart, cartCount = state.cartCount)
            NeuEmptyState(
                icon = Icons.Outlined.ErrorOutline,
                title = "Product not found",
                subtitle = "This saree may have been removed or is unavailable.",
                ctaText = "Go Back",
                onCtaClick = onBack,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    val related = remember(slug, state.catalogueVersion) { RustCore.getRelatedProducts(slug, 4) }
    val colourOptions = remember(product) {
        product.colour.split(",", "/").map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty { listOf("Standard") }
    }
    var selectedColour by remember { mutableStateOf(colourOptions.first()) }
    var quantity by remember { mutableIntStateOf(1) }
    var addedFeedback by remember { mutableStateOf(false) }

    var photos by remember(slug, product.images) { mutableStateOf(product.galleryModels) }
    LaunchedEffect(slug) {
        onViewItem(product)
        val loaded = onLoadGallery(product)
        if (loaded.isNotEmpty()) photos = loaded
    }

    val pagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) })
    val coroutineScope = rememberCoroutineScope()
    val isWishlisted = state.wishlist.any { it.slug == product.slug }

    Box(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Photo Carousel + Back / Share / Heart / Cart badge overlay
            item(key = "gallery") {
                Column(modifier = Modifier.padding(16.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuLarge(24.dp)
                            .padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 4f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(DhakaTokens.ShadowLight)
                                .clickable { onOpenGallery(product) }
                        ) {
                            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { idx ->
                                AssetOrUrlImage(
                                    model = photos[idx],
                                    contentDescription = "${product.name} photo ${idx + 1}",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                NeuIconButton(
                                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    onClick = onBack
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    NeuIconButton(
                                        icon = Icons.Outlined.Share,
                                        contentDescription = "Share",
                                        onClick = {
                                            val shareText = "${product.name} — ${RustCore.formatPriceTk(product.priceTk)}\n${product.url}"
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(send, "Share Saree"))
                                            }
                                        }
                                    )
                                    NeuIconButton(
                                        icon = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Wishlist",
                                        tint = if (isWishlisted) DhakaTokens.AccentRed else DhakaTokens.TextCharcoal,
                                        onClick = { onToggleWishlist(product) }
                                    )
                                    NeuIconButton(
                                        icon = Icons.Outlined.ShoppingBag,
                                        contentDescription = "Cart",
                                        onClick = onOpenCart,
                                        badgeCount = state.cartCount
                                    )
                                }
                            }

                            if (product.verified) {
                                NeuBadge(
                                    text = "NEW",
                                    goldDot = true,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
                                )
                            }

                            NeuBadge(
                                text = "${pagerState.currentPage + 1}/${photos.size} • Zoom",
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                            )
                        }
                    }

                    if (photos.size > 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            items(photos.size) { idx ->
                                val selectedThumb = pagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .size(width = 60.dp, height = 78.dp)
                                        .then(
                                            if (selectedThumb) Modifier.neuPressed(12.dp)
                                            else Modifier.neuSmall(12.dp)
                                        )
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(idx)
                                            }
                                        }
                                ) {
                                    AssetOrUrlImage(
                                        model = photos[idx],
                                        contentDescription = "Thumbnail ${idx + 1}",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Product Title, Rating, Price, Stock
            item(key = "info") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(product.name, style = DhakaTokens.DisplayHero.copy(fontSize = 24.sp))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onOpenReviews(product) }
                    ) {
                        repeat(5) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = DhakaTokens.AccentGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Customer reviews →",
                            style = DhakaTokens.Caption.copy(
                                color = DhakaTokens.AccentRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = RustCore.formatPriceTk(product.priceTk),
                            style = DhakaTokens.Price.copy(fontSize = 22.sp)
                        )
                        Text(
                            text = if (product.isInStock) "In Stock" else "Out of Stock",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (product.isInStock) DhakaTokens.SuccessGreen else DhakaTokens.AlertRed
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    GoldAccentRule()
                    Spacer(modifier = Modifier.height(16.dp))

                    if (product.colour.isNotBlank()) {
                        Text("Colour", style = DhakaTokens.Heading2)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            colourOptions.forEach { col ->
                                NeuChip(
                                    label = col,
                                    selected = selectedColour == col,
                                    onClick = { selectedColour = col }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quantity", style = DhakaTokens.Heading2)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NeuIconButton(
                                icon = Icons.Filled.Remove,
                                contentDescription = "Decrease",
                                onClick = { if (quantity > 1) quantity -= 1 },
                                size = 36.dp
                            )
                            Text(
                                text = quantity.toString(),
                                style = DhakaTokens.Heading2.copy(fontSize = 16.sp)
                            )
                            NeuIconButton(
                                icon = Icons.Filled.Add,
                                contentDescription = "Increase",
                                onClick = { quantity += 1 },
                                size = 36.dp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuRaised(20.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Product Details", style = DhakaTokens.Heading2)
                        if (product.fabric.isNotBlank()) {
                            DetailRow("Fabric", product.fabric)
                        }
                        if (product.colour.isNotBlank()) {
                            DetailRow("Colour", product.colour)
                        }
                        if (product.category.isNotBlank()) {
                            DetailRow("Category", product.category)
                        }
                        if (product.sku.isNotBlank()) {
                            DetailRow("SKU", product.sku)
                        }
                        if (product.tags.isNotBlank()) {
                            DetailRow("Tag / Barcode", "${product.tags} / ${product.barcode}")
                        }
                        DetailRow("Delivery", "Inside Dhaka 2–3 days • Outside Dhaka 2–4 days")
                    }

                    if (addedFeedback) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Added to your cart! (${state.cartCount} in cart)",
                            color = DhakaTokens.SuccessGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            if (related.isNotEmpty()) {
                item(key = "related") {
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        "You may also like",
                        style = DhakaTokens.Heading1,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        related.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                pair.forEach { rel ->
                                    NeuProductCard(
                                        product = rel,
                                        isWishlisted = state.wishlist.any { it.slug == rel.slug },
                                        onClick = { onOpenProduct(rel) },
                                        onWishlistToggle = { onToggleWishlist(rel) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DhakaTokens.BgSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeuSecondaryButton(
                text = "Add to Cart",
                enabled = product.isInStock,
                onClick = {
                    onAddToCart(product, selectedColour, quantity)
                    addedFeedback = true
                },
                modifier = Modifier.weight(1f)
            )
            NeuPrimaryButton(
                text = "Buy Now",
                enabled = product.isInStock,
                onClick = { onBuyNow(product, selectedColour, quantity) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = DhakaTokens.Caption, modifier = Modifier.weight(0.4f))
        Text(value, style = DhakaTokens.Body.copy(fontWeight = FontWeight.Medium), modifier = Modifier.weight(0.6f))
    }
}

/** Screen 15: Image Gallery / Swipe + Pinch-to-Zoom */
@Composable
fun ImageGalleryZoomScreen(
    slug: String,
    onLoadGallery: suspend (Product) -> List<Any>,
    onBack: () -> Unit
) {
    val product = remember(slug) { RustCore.getProductBySlug(slug) }
    var photos by remember(slug) { mutableStateOf(product?.galleryModels ?: emptyList()) }
    LaunchedEffect(slug) {
        if (product != null) {
            val loaded = onLoadGallery(product)
            if (loaded.isNotEmpty()) photos = loaded
        }
    }
    val pagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) })
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
    ) {
        if (photos.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = scale <= 1.05f,
                modifier = Modifier.fillMaxSize()
            ) { idx ->
                AssetOrUrlImage(
                    model = photos[idx],
                    contentDescription = "${product?.name ?: "Saree"} ${idx + 1}",
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(idx) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                if (scale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeuIconButton(icon = Icons.Filled.Close, contentDescription = "Close", onClick = onBack)
            NeuBadge(text = "${pagerState.currentPage + 1}/${photos.size.coerceAtLeast(1)} • ${String.format("%.1fx", scale)}")
        }
    }
}

/** Screen 16: Reviews */
@Composable
fun ReviewsScreen(
    slug: String,
    onBack: () -> Unit
) {
    val product = remember(slug) { RustCore.getProductBySlug(slug) }
    val sampleReviews = remember {
        listOf(
            ReviewItem("r1", "Nusrat Jahan", 5, "Dec 2026", "The silk finish and colour matched the live photos exactly. Arrived inside Dhaka in 2 days."),
            ReviewItem("r2", "Farhana Rahman", 5, "Nov 2026", "Ordered for a family wedding. Easy Cash on Delivery and neat packaging."),
            ReviewItem("r3", "Tasnuba Karim", 4, "Nov 2026", "Lovely drape and responsive WhatsApp support from the Mirpur 1 outlet.")
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(title = "Reviews", showBack = true, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (product != null) {
                item {
                    Column(modifier = Modifier.fillMaxWidth().neuRaised(20.dp).padding(16.dp)) {
                        Text(product.name, style = DhakaTokens.Heading2)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) {
                                Icon(Icons.Filled.Star, null, tint = DhakaTokens.AccentGold, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("4.8 out of 5 (${sampleReviews.size} reviews)", style = DhakaTokens.Body)
                        }
                    }
                }
            }
            items(sampleReviews, key = { it.id }) { rev ->
                Column(modifier = Modifier.fillMaxWidth().neuRaised(18.dp).padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rev.reviewerName, style = DhakaTokens.Heading2)
                        Text(rev.date, style = DhakaTokens.Caption)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        repeat(rev.rating) {
                            Icon(Icons.Filled.Star, null, tint = DhakaTokens.AccentGold, modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(rev.comment, style = DhakaTokens.Body)
                }
            }
        }
    }
}

/** Screen 17: Search */
@Composable
fun SearchScreen(
    state: AppUiState,
    onSearchAsync: suspend (String, String, Long, Long, String, String, String, Int, Int) -> SearchResult,
    onSubmitSearch: (String) -> Unit,
    onSelectProduct: (Product) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onOpenCart: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val popular = remember { listOf("Kanchipuram", "Bridal", "Jamdani", "Party Saree", "Katan", "Georgette") }
    var liveSuggestions by remember { mutableStateOf<List<Product>>(emptyList()) }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            liveSuggestions = emptyList()
        } else {
            delay(180)
            liveSuggestions = onSearchAsync(trimmed, "", 0L, 0L, "", "", "popular", 1, 8).data
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DhakaTokens.BgSurface)
    ) {
        NeuTopBar(
            title = "Search",
            onCartClick = onOpenCart,
            cartCount = state.cartCount
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            NeuTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search sarees, fabric, colour, SKU...",
                leadingIcon = Icons.Outlined.Search,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Clear",
                            tint = DhakaTokens.TextMuted,
                            modifier = Modifier.clickable { query = "" }
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (query.isNotBlank()) onSubmitSearch(query.trim())
                })
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (liveSuggestions.isNotEmpty()) {
                Text("Suggestions", style = DhakaTokens.Heading2)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    liveSuggestions.forEach { prod ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neuRaised(16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectProduct(prod) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetOrUrlImage(
                                model = prod.displayImageModel,
                                contentDescription = prod.name,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = DhakaTokens.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(RustCore.formatPriceTk(prod.priceTk), style = DhakaTokens.Price.copy(fontSize = 14.sp))
                            }
                        }
                    }
                    NeuPrimaryButton(
                        text = "View all results for \"$query\"",
                        onClick = { onSubmitSearch(query.trim()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (state.recentSearches.isNotEmpty()) {
                Text("Recent searches", style = DhakaTokens.Heading2)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recentSearches.forEach { term ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neuSmall(16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSubmitSearch(term) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.History, null, tint = DhakaTokens.TextMuted, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(term, style = DhakaTokens.Body)
                            }
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove",
                                tint = DhakaTokens.TextMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onRemoveRecent(term) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            Text("Popular searches", style = DhakaTokens.Heading2)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(popular) { term ->
                    NeuChip(label = term, selected = false, onClick = { onSubmitSearch(term) })
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Screen 18: Search Results */
@Composable
fun SearchResultsScreen(
    initialQuery: String,
    state: AppUiState,
    onSearchAsync: suspend (String, String, Long, Long, String, String, String, Int, Int) -> SearchResult,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenProduct: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    var page by remember { mutableIntStateOf(1) }
    var results by remember { mutableStateOf<List<Product>>(emptyList()) }
    var totalCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }

    val wishlistSlugs = remember(state.wishlist) { state.wishlist.map { it.slug }.toSet() }

    LaunchedEffect(query, page, state.catalogueVersion) {
        if (page == 1 && results.isEmpty()) isLoading = true
        delay(120)
        val res = onSearchAsync(query, "", 0L, 0L, "", "", "popular", page, 20)
        results = if (page == 1) res.data else (results + res.data).distinctBy { it.slug }
        totalCount = res.total
        isLoading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = "Search Results",
            showBack = true,
            onBack = onBack,
            onCartClick = onOpenCart,
            cartCount = state.cartCount
        )

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            NeuTextField(
                value = query,
                onValueChange = { query = it; page = 1 },
                placeholder = "Search sarees...",
                leadingIcon = Icons.Outlined.Search
            )
        }

        Text(
            text = "$totalCount results for \"$query\"",
            style = DhakaTokens.Caption,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (isLoading) {
            NeuSkeletonGrid(modifier = Modifier.weight(1f))
        } else if (results.isEmpty()) {
            NeuEmptyState(
                icon = Icons.Outlined.SearchOff,
                title = "No matching sarees found",
                subtitle = "Try searching for Kanchipuram, Jamdani, Bridal, or a colour like Magenta.",
                ctaText = "Clear Search",
                onCtaClick = { query = ""; page = 1 },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(results, key = { it.slug }) { prod ->
                    NeuProductCard(
                        product = prod,
                        isWishlisted = prod.slug in wishlistSlugs,
                        onClick = { onOpenProduct(prod) },
                        onWishlistToggle = { onToggleWishlist(prod) }
                    )
                }
                if (results.size < totalCount) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                        NeuSecondaryButton(
                            text = "Load more (${totalCount - results.size} remaining)",
                            onClick = { page += 1 },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
