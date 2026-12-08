package com.dhakamart.sareeapp.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.model.*
import com.dhakamart.sareeapp.ui.components.*
import com.dhakamart.sareeapp.ui.state.AppUiState
import com.dhakamart.sareeapp.ui.theme.*

private data class HeroSlide(
    val title: String,
    val subtitle: String,
    val cta: String,
    val targetCategorySlug: String,
    val targetCategoryName: String,
    val imageAsset: String,
    val isVideo: Boolean = false
)

/** Screen 9: Home */
@Composable
fun HomeScreen(
    state: AppUiState,
    onOpenSearch: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenCategory: (slug: String, name: String) -> Unit,
    onOpenProduct: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onOpenOutlets: () -> Unit,
    onOpenOutletDetail: (Outlet) -> Unit
) {
    val context = LocalContext.current
    var playHeroVideo by remember { mutableStateOf(false) }

    val slides = remember {
        listOf(
            HeroSlide(
                title = "Dhaka Mart Couture",
                subtitle = "Watch our heritage saree showcase",
                cta = "Shop Kanchipuram",
                targetCategorySlug = "kanchipuram-saree",
                targetCategoryName = "Kanchipuram",
                imageAsset = "file:///android_asset/brand/hero-video-thumbnail.jpg",
                isVideo = true
            ),
            HeroSlide(
                title = "New In",
                subtitle = "Verified arrivals from dhakamart.fashion",
                cta = "Shop New",
                targetCategorySlug = "new-in",
                targetCategoryName = "New In",
                imageAsset = "file:///android_asset/brand/category-new-in.jpg"
            ),
            HeroSlide(
                title = "Bridal Heritage",
                subtitle = "Timeless weaves for weddings",
                cta = "Shop Bridal",
                targetCategorySlug = "bridal",
                targetCategoryName = "Bridal",
                imageAsset = "file:///android_asset/brand/section-bridal-heritage-1.jpg"
            ),
            HeroSlide(
                title = "Kanchipuram Saree",
                subtitle = "Classic soft silk & pure zari",
                cta = "Shop Now",
                targetCategorySlug = "kanchipuram-saree",
                targetCategoryName = "Kanchipuram",
                imageAsset = "file:///android_asset/brand/section-kanchipuram-1.jpg"
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })

    val homeCategoryTiles = remember {
        listOf(
            Triple("Saree", "saree", "file:///android_asset/brand/category-kanchipuram.jpg"),
            Triple("Bridal", "bridal", "file:///android_asset/brand/section-bridal-heritage-2.jpg"),
            Triple("Dress", "dress", "file:///android_asset/brand/category-dress.jpg"),
            Triple("New In", "new-in", "file:///android_asset/brand/category-new-in.jpg"),
            Triple("Kanchipuram", "kanchipuram-saree", "file:///android_asset/brand/section-kanchipuram-2.jpg"),
            Triple("Khaddi", "khaddi-saree", "file:///android_asset/brand/category-khaddi.jpg")
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            item {
                NeuTopBar(
                    onSearchClick = onOpenSearch,
                    onWishlistClick = onOpenWishlist,
                    onCartClick = onOpenCart,
                    cartCount = state.cartCount
                )
            }

            // Hero Slider (Slide 1 YouTube video 4t-V3O0g6Lg + poster fallback, Slides 2+ banners)
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth()
                    ) { idx ->
                        val slide = slides[idx]
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neuLarge(24.dp)
                                .padding(12.dp)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(DhakaTokens.ShadowLight)
                                ) {
                                    if (slide.isVideo && playHeroVideo) {
                                        YouTubeHeroEmbed(
                                            videoId = "4t-V3O0g6Lg",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AssetOrUrlImage(
                                            model = slide.imageAsset,
                                            contentDescription = slide.title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (slide.isVideo) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(56.dp)
                                                    .neuRaised(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable { playHeroVideo = true },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Filled.PlayArrow,
                                                    contentDescription = "Play video",
                                                    tint = DhakaTokens.AccentRed,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(DhakaTokens.AccentGold)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(slide.title, style = DhakaTokens.Heading1)
                                            Text(slide.subtitle, style = DhakaTokens.Caption)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    NeuPrimaryButton(
                                        text = slide.cta,
                                        onClick = { onOpenCategory(slide.targetCategorySlug, slide.targetCategoryName) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(slides.size) { dot ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(width = if (pagerState.currentPage == dot) 20.dp else 8.dp, height = 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pagerState.currentPage == dot) DhakaTokens.AccentRed
                                        else DhakaTokens.ShadowDark
                                    )
                            )
                        }
                    }
                }
            }

            // Shop by Category
            item {
                SectionHeader(
                    title = "Shop by Category",
                    actionText = "All",
                    onAction = { onOpenCategory("saree", "All Sarees") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(homeCategoryTiles) { (name, slug, img) ->
                        Column(
                            modifier = Modifier
                                .width(116.dp)
                                .neuRaised(18.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenCategory(slug, name) }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AssetOrUrlImage(
                                model = img,
                                contentDescription = name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = name,
                                style = DhakaTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // New In 2-column grid
            item {
                SectionHeader(
                    title = "New In",
                    actionText = "View all",
                    onAction = { onOpenCategory("new-in", "New In") }
                )
                if (state.isLoadingCatalogue) {
                    NeuSkeletonGrid()
                } else {
                    val items4 = state.homeNewIn.take(4)
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items4.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                pair.forEach { prod ->
                                    NeuProductCard(
                                        product = prod,
                                        isWishlisted = state.wishlist.any { it.slug == prod.slug },
                                        onClick = { onOpenProduct(prod) },
                                        onWishlistToggle = { onToggleWishlist(prod) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Festive Edit Banner
            item {
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .neuLarge(22.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onOpenCategory("saree", "Festive Edit") }
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(68.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(DhakaTokens.AccentGold)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Festive Edit", style = DhakaTokens.Heading1)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Curated Ethnic Haven & Boutique Paradise drapes.",
                                style = DhakaTokens.Caption
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Explore Sarees →",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DhakaTokens.AccentRed
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        AssetOrUrlImage(
                            model = "file:///android_asset/brand/section-ethnic-haven-2.jpg",
                            contentDescription = "Festive Edit",
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }

            // Shop by Occasion
            item {
                SectionHeader(title = "Shop by Occasion")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val occasions = listOf(
                        Triple("Wedding", "bridal", "Bridal"),
                        Triple("Party", "party-saree", "Party Saree"),
                        Triple("Festive", "kanchipuram-saree", "Kanchipuram"),
                        Triple("Traditional", "jamdani-saree", "Jamdani")
                    )
                    items(occasions) { (label, slug, catTitle) ->
                        NeuChip(
                            label = label,
                            selected = false,
                            onClick = { onOpenCategory(slug, catTitle) }
                        )
                    }
                }
            }

            // Best Sellers horizontal strip
            item {
                SectionHeader(
                    title = "Best Sellers",
                    actionText = "See all",
                    onAction = { onOpenCategory("best-sellers", "Best Sellers") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.homeBestSellers) { prod ->
                        NeuProductCard(
                            product = prod,
                            isWishlisted = state.wishlist.any { it.slug == prod.slug },
                            onClick = { onOpenProduct(prod) },
                            onWishlistToggle = { onToggleWishlist(prod) },
                            modifier = Modifier.width(172.dp)
                        )
                    }
                }
            }

            // Visit Our Outlets strip
            item {
                SectionHeader(
                    title = "Visit Our Outlets",
                    actionText = "All outlets",
                    onAction = onOpenOutlets
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.outlets) { outlet ->
                        Column(
                            modifier = Modifier
                                .width(230.dp)
                                .neuRaised(20.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenOutletDetail(outlet) }
                                .padding(14.dp)
                        ) {
                            Text(outlet.name, style = DhakaTokens.Heading2)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                outlet.address,
                                style = DhakaTokens.Caption,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            NeuSecondaryButton(
                                text = "Call ${outlet.phone}",
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${outlet.phone}"))
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Trust Badges Footer Strip (from ASSETS.md)
            item {
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .neuRaised(20.dp)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TrustBadge("feature-worldwide-delivery.png", "Worldwide\nDelivery")
                    TrustBadge("feature-premium-quality.png", "Premium\nQuality")
                    TrustBadge("feature-quick-support.png", "Quick\nSupport")
                    TrustBadge("feature-secure-payment.png", "Secure\nPayment")
                }
            }
        }

        // Floating WhatsApp button (bottom-right)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .size(52.dp)
                .neuLarge(26.dp)
                .clip(CircleShape)
                .clickable {
                    runCatching {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://wa.me/8801958344155")
                        )
                        context.startActivity(intent)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Chat,
                contentDescription = "WhatsApp Support",
                tint = DhakaTokens.SuccessGreen,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun TrustBadge(assetFile: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AssetOrUrlImage(
            model = "file:///android_asset/brand/$assetFile",
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = DhakaTokens.TextMuted,
            lineHeight = 14.sp
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = DhakaTokens.Heading1)
        if (actionText != null && onAction != null) {
            NeuGhostButton(text = actionText, onClick = onAction)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeHeroEmbed(videoId: String, modifier: Modifier = Modifier) {
    val embedUrl =
        "https://www.youtube.com/embed/$videoId?autoplay=1&mute=1&loop=1&playlist=$videoId&controls=0&modestbranding=1&rel=0&playsinline=1"
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = WebViewClient()
                loadUrl(embedUrl)
            }
        },
        modifier = modifier
    )
}

/** Screen 10: Category List (all 12 categories from Section 3) */
@Composable
fun CategoryListScreen(
    state: AppUiState,
    onOpenCategory: (slug: String, name: String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCart: () -> Unit
) {
    val categoryImageMap = remember {
        mapOf(
            "saree" to "file:///android_asset/brand/category-kanchipuram.jpg",
            "bridal" to "file:///android_asset/brand/section-bridal-heritage-2.jpg",
            "party-saree" to "file:///android_asset/brand/category-party-wear.jpg",
            "kanchipuram-saree" to "file:///android_asset/brand/section-kanchipuram-2.jpg",
            "katan-saree" to "file:///android_asset/brand/section-boutique-paradise-2.jpg",
            "jamdani-saree" to "file:///android_asset/brand/section-ethnic-haven-2.jpg",
            "georgette-saree" to "file:///android_asset/brand/category-inspired-gadwal.jpg",
            "kashmiri-kani-saree" to "file:///android_asset/brand/section-inspired-gadwal-2.jpg",
            "bridal-dupatta" to "file:///android_asset/brand/section-bridal-heritage-1.jpg",
            "dress" to "file:///android_asset/brand/category-dress.jpg",
            "new-in" to "file:///android_asset/brand/category-new-in.jpg",
            "sale" to "file:///android_asset/brand/section-boutique-paradise-1.jpg"
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = "Categories",
            onSearchClick = onOpenSearch,
            onCartClick = onOpenCart,
            cartCount = state.cartCount
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(state.categories) { cat ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(DhakaTokens.RadiusCard)
                        .clip(cardShape(DhakaTokens.RadiusCard))
                        .clickable { onOpenCategory(cat.slug, cat.name) }
                        .padding(10.dp)
                ) {
                    AssetOrUrlImage(
                        model = categoryImageMap[cat.slug] ?: "file:///android_asset/brand/category-kanchipuram.jpg",
                        contentDescription = cat.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(cat.name, style = DhakaTokens.Heading2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = if (cat.slug == "sale" && cat.productCount == 0) "To confirm with shop"
                        else "${cat.productCount} products",
                        style = DhakaTokens.Caption
                    )
                }
            }
        }
    }
}

/** Screens 11, 12, 13: Category Grid + Filter Sheet + Sort Sheet */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryGridScreen(
    categorySlug: String,
    categoryName: String,
    state: AppUiState,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenProduct: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit
) {
    var sortMode by remember { mutableStateOf(SortMode.POPULAR) }
    var filterState by remember { mutableStateOf(FilterState()) }
    var page by remember { mutableIntStateOf(1) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }

    val searchResult by remember(categorySlug, sortMode, filterState, page) {
        derivedStateOf {
            RustCore.searchProducts(
                category = categorySlug,
                minPrice = filterState.minPriceTk,
                maxPrice = filterState.maxPriceTk,
                colour = filterState.colour,
                fabric = filterState.fabric,
                sortMode = sortMode.key,
                page = 1,
                limit = page * 20
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = categoryName,
            showBack = true,
            onBack = onBack,
            onSearchClick = onOpenSearch,
            onCartClick = onOpenCart,
            cartCount = state.cartCount
        )

        // Result count + Sort / Filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${searchResult.total} products",
                style = DhakaTokens.Caption.copy(fontWeight = FontWeight.SemiBold)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuChip(
                    label = "Sort: ${sortMode.label.substringBefore(":")}",
                    selected = sortMode != SortMode.POPULAR,
                    onClick = { showSortSheet = true }
                )
                NeuChip(
                    label = if (filterState.activeCount > 0) "Filter (${filterState.activeCount})" else "Filter",
                    selected = filterState.activeCount > 0,
                    onClick = { showFilterSheet = true }
                )
            }
        }

        if (searchResult.data.isEmpty()) {
            NeuEmptyState(
                icon = Icons.Outlined.ShoppingBag,
                title = "No products in this category yet",
                subtitle = if (categorySlug == "sale")
                    "Sale discounts are awaiting confirmation from Dhaka Mart."
                else
                    "Try clearing your filters or browsing another category.",
                ctaText = if (filterState.activeCount > 0) "Reset Filters" else "Browse All Sarees",
                onCtaClick = {
                    if (filterState.activeCount > 0) filterState = FilterState() else onBack()
                },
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
                items(searchResult.data, key = { it.slug }) { prod ->
                    NeuProductCard(
                        product = prod,
                        isWishlisted = state.wishlist.any { it.slug == prod.slug },
                        onClick = { onOpenProduct(prod) },
                        onWishlistToggle = { onToggleWishlist(prod) }
                    )
                }

                if (searchResult.data.size < searchResult.total) {
                    item(span = { GridItemSpan(2) }) {
                        NeuSecondaryButton(
                            text = "Load more (${searchResult.total - searchResult.data.size} remaining)",
                            onClick = { page += 1 },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    // Screen 12: Filter Sheet
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = DhakaTokens.BgSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            FilterSheetContent(
                initial = filterState,
                availableColours = searchResult.availableColours,
                availableFabrics = searchResult.availableFabrics,
                onApply = {
                    filterState = it
                    page = 1
                    showFilterSheet = false
                },
                onReset = {
                    filterState = FilterState()
                    page = 1
                    showFilterSheet = false
                }
            )
        }
    }

    // Screen 13: Sort Sheet
    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            containerColor = DhakaTokens.BgSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            SortSheetContent(
                selected = sortMode,
                onSelect = {
                    sortMode = it
                    page = 1
                    showSortSheet = false
                }
            )
        }
    }
}

@Composable
private fun FilterSheetContent(
    initial: FilterState,
    availableColours: List<String>,
    availableFabrics: List<String>,
    onApply: (FilterState) -> Unit,
    onReset: () -> Unit
) {
    var draft by remember { mutableStateOf(initial) }
    val priceRanges = listOf(
        Triple("Any", 0L, 0L),
        Triple("Under Tk 3,500", 0L, 3500L),
        Triple("Tk 3,500 – 6,000", 3500L, 6000L),
        Triple("Tk 6,000+", 6000L, 0L)
    )
    val occasions = listOf("Wedding", "Festive", "Party", "Daily")
    val works = listOf("Zari", "Handloom", "Embroidered", "Printed")
    val sizes = listOf("Standard (5.5m + Blouse)", "Free Size")
    val types = listOf("Saree", "Bridal", "Dress")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Filter Sarees", style = DhakaTokens.Heading1)

        Text("Price Range", style = DhakaTokens.Heading2)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(priceRanges) { (label, min, max) ->
                NeuChip(
                    label = label,
                    selected = draft.minPriceTk == min && draft.maxPriceTk == max,
                    onClick = { draft = draft.copy(minPriceTk = min, maxPriceTk = max) }
                )
            }
        }

        if (availableColours.isNotEmpty()) {
            Text("Colour", style = DhakaTokens.Heading2)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableColours) { col ->
                    NeuChip(
                        label = col,
                        selected = draft.colour == col,
                        onClick = { draft = draft.copy(colour = if (draft.colour == col) "" else col) }
                    )
                }
            }
        }

        if (availableFabrics.isNotEmpty()) {
            Text("Fabric", style = DhakaTokens.Heading2)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableFabrics) { fab ->
                    NeuChip(
                        label = fab,
                        selected = draft.fabric == fab,
                        onClick = { draft = draft.copy(fabric = if (draft.fabric == fab) "" else fab) }
                    )
                }
            }
        }

        Text("Occasion", style = DhakaTokens.Heading2)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(occasions) { occ ->
                NeuChip(
                    label = occ,
                    selected = draft.occasion == occ,
                    onClick = { draft = draft.copy(occasion = if (draft.occasion == occ) "" else occ) }
                )
            }
        }

        Text("Work", style = DhakaTokens.Heading2)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(works) { w ->
                NeuChip(
                    label = w,
                    selected = draft.work == w,
                    onClick = { draft = draft.copy(work = if (draft.work == w) "" else w) }
                )
            }
        }

        Text("Size", style = DhakaTokens.Heading2)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sizes) { sz ->
                NeuChip(
                    label = sz,
                    selected = draft.size == sz,
                    onClick = { draft = draft.copy(size = if (draft.size == sz) "" else sz) }
                )
            }
        }

        Text("Type", style = DhakaTokens.Heading2)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(types) { tp ->
                NeuChip(
                    label = tp,
                    selected = draft.type == tp,
                    onClick = { draft = draft.copy(type = if (draft.type == tp) "" else tp) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeuSecondaryButton(text = "Reset", onClick = onReset, modifier = Modifier.weight(1f))
            NeuPrimaryButton(text = "Apply Filters", onClick = { onApply(draft) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SortSheetContent(
    selected: SortMode,
    onSelect: (SortMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Sort By", style = DhakaTokens.Heading1)
        Spacer(modifier = Modifier.height(4.dp))
        SortMode.entries.forEach { mode ->
            NeuChip(
                label = mode.label,
                selected = selected == mode,
                onClick = { onSelect(mode) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
