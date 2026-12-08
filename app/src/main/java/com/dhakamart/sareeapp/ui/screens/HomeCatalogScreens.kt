package com.dhakamart.sareeapp.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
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
    var videoFailed by remember { mutableStateOf(false) }

    val slides = remember {
        listOf(
            HeroSlide(
                title = "Dhaka Mart Couture",
                subtitle = "Heritage sarees in motion",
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

    val wishlistSlugs = remember(state.wishlist) { state.wishlist.map { it.slug }.toSet() }

    Box(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            item(key = "topbar") {
                NeuTopBar(
                    onSearchClick = onOpenSearch,
                    onWishlistClick = onOpenWishlist,
                    onCartClick = onOpenCart,
                    cartCount = state.cartCount
                )
            }

            // Hero Slider (Slide 1 YouTube autoplay muted loop with dhakamart.fashion origin)
            item(key = "hero") {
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
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(DhakaTokens.ShadowLight)
                                ) {
                                    AssetOrUrlImage(
                                        model = slide.imageAsset,
                                        contentDescription = slide.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (slide.isVideo && !videoFailed) {
                                        YouTubeHeroEmbed(
                                            videoId = "4t-V3O0g6Lg",
                                            onError = { videoFailed = true },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (slide.isVideo && videoFailed) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(52.dp)
                                                .neuRaised(26.dp)
                                                .clip(CircleShape)
                                                .clickable { videoFailed = false },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = "Retry video",
                                                tint = DhakaTokens.AccentRed,
                                                modifier = Modifier.size(28.dp)
                                            )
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
            item(key = "categories_row") {
                SectionHeader(
                    title = "Shop by Category",
                    actionText = "All (${state.categories.size})",
                    onAction = { onOpenCategory("saree", "All Sarees") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(homeCategoryTiles, key = { it.second }) { (name, slug, img) ->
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
            item(key = "new_in_header") {
                SectionHeader(
                    title = "New In",
                    actionText = "View all",
                    onAction = { onOpenCategory("new-in", "New In") }
                )
            }
            if (state.isLoadingCatalogue) {
                item(key = "skeleton") { NeuSkeletonGrid() }
            } else {
                val pairs = state.homeNewIn.take(4).chunked(2)
                items(pairs, key = { it.first().slug }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        pair.forEach { prod ->
                            NeuProductCard(
                                product = prod,
                                isWishlisted = prod.slug in wishlistSlugs,
                                onClick = { onOpenProduct(prod) },
                                onWishlistToggle = { onToggleWishlist(prod) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Festive Edit Banner
            item(key = "festive_banner") {
                Spacer(modifier = Modifier.height(12.dp))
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
            item(key = "occasion") {
                SectionHeader(title = "Shop by Occasion")
                val occasions = remember {
                    listOf(
                        Triple("Wedding", "bridal", "Bridal"),
                        Triple("Party", "party-saree", "Party Saree"),
                        Triple("Festive", "kanchipuram-saree", "Kanchipuram"),
                        Triple("Traditional", "jamdani-saree", "Jamdani")
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(occasions, key = { it.second }) { (label, slug, catTitle) ->
                        NeuChip(
                            label = label,
                            selected = false,
                            onClick = { onOpenCategory(slug, catTitle) }
                        )
                    }
                }
            }

            // Best Sellers horizontal strip
            item(key = "best_sellers") {
                SectionHeader(
                    title = "Best Sellers",
                    actionText = "See all",
                    onAction = { onOpenCategory("best-sellers", "Best Sellers") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.homeBestSellers, key = { it.slug }) { prod ->
                        NeuProductCard(
                            product = prod,
                            isWishlisted = prod.slug in wishlistSlugs,
                            onClick = { onOpenProduct(prod) },
                            onWishlistToggle = { onToggleWishlist(prod) },
                            modifier = Modifier.width(172.dp)
                        )
                    }
                }
            }

            // Visit Our Outlets footer section — real address AND outlet photo
            item(key = "outlets_footer") {
                SectionHeader(
                    title = "Visit Our Outlets",
                    actionText = "All outlets",
                    onAction = onOpenOutlets
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.outlets, key = { it.id }) { outlet ->
                        Column(
                            modifier = Modifier
                                .width(260.dp)
                                .neuRaised(20.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenOutletDetail(outlet) }
                                .padding(12.dp)
                        ) {
                            AssetOrUrlImage(
                                model = outlet.assetImageModel,
                                contentDescription = outlet.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(10.dp))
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

            // Trust Badges Footer Strip
            item(key = "trust_badges") {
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
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp),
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
private fun YouTubeHeroEmbed(
    videoId: String,
    onError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val iframeHtml = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
            #player, iframe { width:100%; height:100%; border:0; display:block; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            var tag = document.createElement('script');
            tag.src = 'https://www.youtube.com/iframe_api';
            var firstScript = document.getElementsByTagName('script')[0];
            firstScript.parentNode.insertBefore(tag, firstScript);

            var player;
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                host: 'https://www.youtube-nocookie.com',
                videoId: '$videoId',
                playerVars: {
                  autoplay: 1,
                  mute: 1,
                  loop: 1,
                  playlist: '$videoId',
                  controls: 0,
                  modestbranding: 1,
                  rel: 0,
                  playsinline: 1,
                  fs: 0,
                  disablekb: 1,
                  iv_load_policy: 3,
                  enablejsapi: 1,
                  origin: 'https://dhakamart.fashion'
                },
                events: {
                  onReady: function(e) {
                    e.target.mute();
                    e.target.playVideo();
                  },
                  onStateChange: function(e) {
                    if (e.data === YT.PlayerState.ENDED) {
                      e.target.seekTo(0);
                      e.target.playVideo();
                    }
                  },
                  onError: function() {
                    if (window.DhakaBridge && window.DhakaBridge.onPlayerError) {
                      window.DhakaBridge.onPlayerError();
                    }
                  }
                }
              });
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                val wv = this
                android.webkit.CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(wv, true)
                }
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    userAgentString = userAgentString.replace("; wv)", ")")
                }
                addJavascriptInterface(
                    object {
                        @android.webkit.JavascriptInterface
                        fun onPlayerError() {
                            post { onError() }
                        }
                    },
                    "DhakaBridge"
                )
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url?.toString() ?: return false
                        if (url.startsWith("https://www.youtube.com/watch") ||
                            url.startsWith("https://m.youtube.com/watch") ||
                            url.startsWith("https://youtu.be/")
                        ) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                            return true
                        }
                        return url.startsWith("intent:")
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: android.webkit.WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            onError()
                        }
                    }
                }
                loadDataWithBaseURL("https://dhakamart.fashion/", iframeHtml, "text/html", "utf-8", null)
                webViewRef = this
            }
        },
        modifier = modifier
    )
}

/** Screen 10: Category List (all 28 categories synced from dhakamart.fashion) */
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
            "kanchipuram-saree" to "file:///android_asset/brand/section-kanchipuram-2.jpg",
            "soft-silk" to "file:///android_asset/brand/section-kanchipuram-1.jpg",
            "boutique-saree" to "file:///android_asset/brand/section-boutique-paradise-2.jpg",
            "khaddi-saree" to "file:///android_asset/brand/category-khaddi.jpg",
            "half-silk" to "file:///android_asset/brand/section-inspired-gadwal-2.jpg",
            "party-saree" to "file:///android_asset/brand/category-party-wear.jpg",
            "patola-saree" to "file:///android_asset/brand/category-traditional-collection.jpg",
            "inspired-gadwal-saree" to "file:///android_asset/brand/category-inspired-gadwal.jpg",
            "georgette-saree" to "file:///android_asset/brand/section-ethnic-haven-1.jpg",
            "velvet-saree" to "file:///android_asset/brand/section-bridal-heritage-1.jpg",
            "net-saree" to "file:///android_asset/brand/category-party-wear.jpg",
            "kashmiri-kani-saree" to "file:///android_asset/brand/section-inspired-gadwal-2.jpg",
            "bridal" to "file:///android_asset/brand/section-bridal-heritage-2.jpg",
            "katan-saree" to "file:///android_asset/brand/section-boutique-paradise-2.jpg",
            "linen-saree" to "file:///android_asset/brand/section-ethnic-haven-2.jpg",
            "bridal-dupatta" to "file:///android_asset/brand/section-bridal-heritage-1.jpg",
            "tussar-saree" to "file:///android_asset/brand/category-traditional-collection.jpg",
            "cotton-saree" to "file:///android_asset/brand/section-ethnic-haven-2.jpg",
            "muslin-saree" to "file:///android_asset/brand/section-boutique-paradise-1.jpg",
            "jamdani-saree" to "file:///android_asset/brand/section-ethnic-haven-2.jpg",
            "tissue-saree" to "file:///android_asset/brand/category-lehenga.jpg",
            "dress" to "file:///android_asset/brand/category-dress.jpg",
            "organza-saree" to "file:///android_asset/brand/category-new-in.jpg",
            "traditional-saree" to "file:///android_asset/brand/category-traditional-collection.jpg",
            "exclusive-saree-1" to "file:///android_asset/brand/section-bridal-heritage-2.jpg",
            "new-in" to "file:///android_asset/brand/category-new-in.jpg",
            "sale" to "file:///android_asset/brand/section-boutique-paradise-1.jpg"
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(DhakaTokens.BgSurface)) {
        NeuTopBar(
            title = "Categories (${state.categories.size})",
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
            items(state.categories, key = { it.slug }) { cat ->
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
    onSearchAsync: suspend (String, String, Long, Long, String, String, String, Int, Int) -> SearchResult,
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
    var itemsList by remember { mutableStateOf<List<Product>>(emptyList()) }
    var totalCount by remember { mutableIntStateOf(0) }
    var availableColours by remember { mutableStateOf<List<String>>(emptyList()) }
    var availableFabrics by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val wishlistSlugs = remember(state.wishlist) { state.wishlist.map { it.slug }.toSet() }

    LaunchedEffect(categorySlug, sortMode, filterState, page, state.catalogueVersion) {
        if (page == 1 && itemsList.isEmpty()) isLoading = true
        val res = onSearchAsync(
            "",
            categorySlug,
            filterState.minPriceTk,
            filterState.maxPriceTk,
            filterState.colour,
            filterState.fabric,
            sortMode.key,
            page,
            20
        )
        itemsList = if (page == 1) res.data else (itemsList + res.data).distinctBy { it.slug }
        totalCount = res.total
        availableColours = res.availableColours
        availableFabrics = res.availableFabrics
        isLoading = false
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$totalCount products",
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

        if (isLoading) {
            NeuSkeletonGrid(modifier = Modifier.weight(1f))
        } else if (itemsList.isEmpty()) {
            NeuEmptyState(
                icon = Icons.Outlined.ShoppingBag,
                title = "No products in this category yet",
                subtitle = "Try clearing your filters or browsing another category.",
                ctaText = if (filterState.activeCount > 0) "Reset Filters" else "Browse All Sarees",
                onCtaClick = {
                    if (filterState.activeCount > 0) {
                        filterState = FilterState()
                        page = 1
                    } else onBack()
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
                items(itemsList, key = { it.slug }) { prod ->
                    NeuProductCard(
                        product = prod,
                        isWishlisted = prod.slug in wishlistSlugs,
                        onClick = { onOpenProduct(prod) },
                        onWishlistToggle = { onToggleWishlist(prod) }
                    )
                }

                if (itemsList.size < totalCount) {
                    item(span = { GridItemSpan(2) }) {
                        NeuSecondaryButton(
                            text = "Load more (${totalCount - itemsList.size} remaining)",
                            onClick = { page += 1 },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = DhakaTokens.BgSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            FilterSheetContent(
                initial = filterState,
                availableColours = availableColours,
                availableFabrics = availableFabrics,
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
