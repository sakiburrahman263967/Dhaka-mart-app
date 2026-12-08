package com.dhakamart.sareeapp.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dhakamart.sareeapp.ui.components.MainTab
import com.dhakamart.sareeapp.ui.components.NeuBottomNavBar
import com.dhakamart.sareeapp.ui.screens.*
import com.dhakamart.sareeapp.ui.state.AppViewModel
import com.dhakamart.sareeapp.ui.theme.DhakaTokens

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING_1 = "onboarding_1"
    const val ONBOARDING_2 = "onboarding_2"
    const val ONBOARDING_3 = "onboarding_3"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val OTP = "otp/{phone}/{mode}"
    const val FORGOT_PASSWORD = "forgot_password"

    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val SEARCH = "search"
    const val WISHLIST = "wishlist"
    const val ACCOUNT = "account"

    const val CATEGORY_GRID = "category_grid/{slug}/{name}"
    const val PRODUCT_DETAIL = "product/{slug}"
    const val GALLERY_ZOOM = "gallery/{slug}"
    const val REVIEWS = "reviews/{slug}"
    const val SEARCH_RESULTS = "search_results/{query}"

    const val CART = "cart"
    const val CHECKOUT_ADDRESS = "checkout_address"
    const val CHECKOUT_DELIVERY = "checkout_delivery"
    const val CHECKOUT_PAYMENT = "checkout_payment"
    const val ORDER_SUCCESS = "order_success"

    const val ORDERS = "orders"
    const val ORDER_TRACKING = "order_tracking/{orderId}"
    const val ORDER_DETAIL = "order_detail/{orderId}"
    const val RETURN_EXCHANGE = "return_exchange/{orderId}"

    const val PROFILE_ADDRESSES = "profile_addresses"
    const val OUTLETS = "outlets"
    const val OUTLET_DETAIL = "outlet_detail/{outletId}"
    const val HELP_FAQ = "help_faq"
    const val CONTACT = "contact"
    const val ABOUT = "about"
    const val SETTINGS = "settings"
    const val LANGUAGE = "language"
}

@Composable
fun AppNavigation(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val state by vm.uiState.collectAsState()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    LaunchedEffect(backStack) {
        val route = backStack?.destination?.route ?: return@LaunchedEffect
        val args = backStack?.arguments
        val screenLabel = when {
            route.startsWith("product/") -> "product/${args?.getString("slug").orEmpty()}"
            route.startsWith("category_grid/") -> "category/${args?.getString("slug").orEmpty()}"
            route.startsWith("outlet_detail/") -> "outlet/${args?.getString("outletId").orEmpty()}"
            route.startsWith("order_tracking/") -> "order_tracking/${args?.getString("orderId").orEmpty()}"
            route.startsWith("order_detail/") -> "order_detail/${args?.getString("orderId").orEmpty()}"
            route.startsWith("search_results/") -> "search_results"
            else -> route
        }
        vm.trackScreenView(screenLabel)
    }

    val showBottomNav = currentRoute in setOf(
        Routes.HOME, Routes.CATEGORIES, Routes.SEARCH, Routes.WISHLIST, Routes.ACCOUNT
    )

    Scaffold(
        containerColor = DhakaTokens.BgSurface,
        bottomBar = {
            if (showBottomNav) {
                NeuBottomNavBar(
                    currentRoute = currentRoute ?: Routes.HOME,
                    wishlistCount = state.wishlist.size,
                    onSelect = { tab ->
                        if (tab.route == currentRoute) return@NeuBottomNavBar
                        if (tab == MainTab.HOME) {
                            val popped = nav.popBackStack(Routes.HOME, inclusive = false)
                            if (!popped) {
                                nav.navigate(Routes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        } else {
                            nav.navigate(tab.route) {
                                popUpTo(Routes.HOME) {
                                    saveState = true
                                    inclusive = false
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = nav, startDestination = Routes.SPLASH) {

                // 1. Splash
                composable(Routes.SPLASH) {
                    SplashScreen(onFinished = {
                        val next = if (state.onboarded) Routes.HOME else Routes.ONBOARDING_1
                        nav.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
                    })
                }

                // 2-4. Onboarding 1..3
                composable(Routes.ONBOARDING_1) {
                    OnboardingScreen(
                        step = 1,
                        onNext = { nav.navigate(Routes.ONBOARDING_2) },
                        onSkip = {
                            vm.completeOnboarding()
                            nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING_1) { inclusive = true } }
                        }
                    )
                }
                composable(Routes.ONBOARDING_2) {
                    OnboardingScreen(
                        step = 2,
                        onNext = { nav.navigate(Routes.ONBOARDING_3) },
                        onSkip = {
                            vm.completeOnboarding()
                            nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING_1) { inclusive = true } }
                        }
                    )
                }
                composable(Routes.ONBOARDING_3) {
                    OnboardingScreen(
                        step = 3,
                        onNext = {
                            vm.completeOnboarding()
                            nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING_1) { inclusive = true } }
                        },
                        onSkip = {
                            vm.completeOnboarding()
                            nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING_1) { inclusive = true } }
                        }
                    )
                }

                // 5-8. Auth
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onLoginSuccess = { name, phone ->
                            vm.loginOrRegister(name, phone)
                            nav.popBackStack()
                        },
                        onGoogleIdToken = { token, onDone ->
                            vm.signInWithGoogleToken(token) { ok, err ->
                                onDone(ok, err)
                                if (ok) nav.popBackStack()
                            }
                        },
                        onContinueWithOtp = { phone ->
                            nav.navigate("otp/${Uri.encode(phone)}/login")
                        },
                        onGoRegister = { nav.navigate(Routes.REGISTER) },
                        onGoForgot = { nav.navigate(Routes.FORGOT_PASSWORD) },
                        onContinueGuest = { nav.popBackStack() },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onRegisterSuccess = { name, phone ->
                            vm.loginOrRegister(name, phone)
                            nav.navigate(Routes.ACCOUNT) { popUpTo(Routes.LOGIN) { inclusive = true } }
                        },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(
                    route = Routes.OTP,
                    arguments = listOf(
                        navArgument("phone") { type = NavType.StringType },
                        navArgument("mode") { type = NavType.StringType }
                    )
                ) { entry ->
                    val phone = Uri.decode(entry.arguments?.getString("phone") ?: "")
                    val mode = entry.arguments?.getString("mode") ?: "login"
                    OtpVerificationScreen(
                        phone = phone,
                        title = if (mode == "reset") "Reset Password OTP" else "Verify OTP",
                        onVerified = {
                            vm.loginOrRegister("Dhaka Mart Member", phone)
                            nav.navigate(Routes.ACCOUNT) { popUpTo(Routes.LOGIN) { inclusive = true } }
                        },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.FORGOT_PASSWORD) {
                    ForgotPasswordScreen(
                        onSendOtp = { phone -> nav.navigate("otp/${Uri.encode(phone)}/reset") },
                        onBack = { nav.popBackStack() }
                    )
                }

                // 9. Home
                composable(Routes.HOME) {
                    HomeScreen(
                        state = state,
                        onOpenSearch = { nav.navigate(Routes.SEARCH) },
                        onOpenWishlist = { nav.navigate(Routes.WISHLIST) },
                        onOpenCart = { nav.navigate(Routes.CART) },
                        onOpenCategory = { slug, name ->
                            nav.navigate("category_grid/${Uri.encode(slug)}/${Uri.encode(name)}")
                        },
                        onOpenProduct = { p -> nav.navigate("product/${Uri.encode(p.slug)}") },
                        onToggleWishlist = { vm.toggleWishlist(it) },
                        onOpenOutlets = { nav.navigate(Routes.OUTLETS) },
                        onOpenOutletDetail = { o -> nav.navigate("outlet_detail/${Uri.encode(o.id)}") }
                    )
                }

                // 10. Category List
                composable(Routes.CATEGORIES) {
                    CategoryListScreen(
                        state = state,
                        onOpenCategory = { slug, name ->
                            nav.navigate("category_grid/${Uri.encode(slug)}/${Uri.encode(name)}")
                        },
                        onOpenSearch = { nav.navigate(Routes.SEARCH) },
                        onOpenCart = { nav.navigate(Routes.CART) }
                    )
                }

                // 11-13. Category Grid + Filter Sheet + Sort Sheet
                composable(
                    route = Routes.CATEGORY_GRID,
                    arguments = listOf(
                        navArgument("slug") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType }
                    )
                ) { entry ->
                    val slug = Uri.decode(entry.arguments?.getString("slug") ?: "saree")
                    val name = Uri.decode(entry.arguments?.getString("name") ?: "Saree")
                    CategoryGridScreen(
                        categorySlug = slug,
                        categoryName = name,
                        state = state,
                        onSearchAsync = vm::searchProductsAsync,
                        onBack = { nav.popBackStack() },
                        onOpenSearch = { nav.navigate(Routes.SEARCH) },
                        onOpenCart = { nav.navigate(Routes.CART) },
                        onOpenProduct = { p -> nav.navigate("product/${Uri.encode(p.slug)}") },
                        onToggleWishlist = { vm.toggleWishlist(it) }
                    )
                }

                // 14-16. Product Detail + Gallery Zoom + Reviews
                composable(
                    route = Routes.PRODUCT_DETAIL,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType })
                ) { entry ->
                    val slug = Uri.decode(entry.arguments?.getString("slug") ?: "")
                    ProductDetailScreen(
                        slug = slug,
                        state = state,
                        onViewItem = vm::trackViewItem,
                        onLoadGallery = vm::loadProductGallery,
                        onBack = { nav.popBackStack() },
                        onOpenCart = { nav.navigate(Routes.CART) },
                        onOpenGallery = { p -> nav.navigate("gallery/${Uri.encode(p.slug)}") },
                        onOpenReviews = { p -> nav.navigate("reviews/${Uri.encode(p.slug)}") },
                        onToggleWishlist = { vm.toggleWishlist(it) },
                        onAddToCart = { p, col, qty -> vm.addToCart(p, col, qty) },
                        onBuyNow = { p, col, qty ->
                            vm.addToCart(p, col, qty)
                            vm.prefillCheckoutForUser()
                            vm.trackBeginCheckout()
                            nav.navigate(Routes.CHECKOUT_ADDRESS)
                        },
                        onOpenProduct = { p -> nav.navigate("product/${Uri.encode(p.slug)}") }
                    )
                }
                composable(
                    route = Routes.GALLERY_ZOOM,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType })
                ) { entry ->
                    ImageGalleryZoomScreen(
                        slug = Uri.decode(entry.arguments?.getString("slug") ?: ""),
                        onLoadGallery = vm::loadProductGallery,
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(
                    route = Routes.REVIEWS,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType })
                ) { entry ->
                    ReviewsScreen(
                        slug = Uri.decode(entry.arguments?.getString("slug") ?: ""),
                        onBack = { nav.popBackStack() }
                    )
                }

                // 17-18. Search & Search Results
                composable(Routes.SEARCH) {
                    SearchScreen(
                        state = state,
                        onSearchAsync = vm::searchProductsAsync,
                        onSubmitSearch = { q ->
                            vm.addRecentSearch(q)
                            nav.navigate("search_results/${Uri.encode(q)}")
                        },
                        onSelectProduct = { p -> nav.navigate("product/${Uri.encode(p.slug)}") },
                        onRemoveRecent = { vm.removeRecentSearch(it) },
                        onOpenCart = { nav.navigate(Routes.CART) }
                    )
                }
                composable(
                    route = Routes.SEARCH_RESULTS,
                    arguments = listOf(navArgument("query") { type = NavType.StringType })
                ) { entry ->
                    val q = Uri.decode(entry.arguments?.getString("query") ?: "")
                    SearchResultsScreen(
                        initialQuery = q,
                        state = state,
                        onSearchAsync = vm::searchProductsAsync,
                        onBack = { nav.popBackStack() },
                        onOpenCart = { nav.navigate(Routes.CART) },
                        onOpenProduct = { p -> nav.navigate("product/${Uri.encode(p.slug)}") },
                        onToggleWishlist = { vm.toggleWishlist(it) }
                    )
                }

                // 19. Cart
                composable(Routes.CART) {
                    CartScreen(
                        state = state,
                        onBack = { nav.popBackStack() },
                        onUpdateQty = { slug, col, delta -> vm.updateCartQuantity(slug, col, delta) },
                        onRemove = { slug, col -> vm.removeFromCart(slug, col) },
                        onApplyCoupon = vm::applyCoupon,
                        onCheckout = {
                            vm.prefillCheckoutForUser()
                            vm.trackBeginCheckout()
                            nav.navigate(Routes.CHECKOUT_ADDRESS)
                        },
                        onContinueShopping = {
                            nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                        }
                    )
                }

                // 20-23. Checkout Flow + Order Success
                composable(Routes.CHECKOUT_ADDRESS) {
                    CheckoutAddressScreen(
                        state = state,
                        onUpdateDraft = { vm.updateCheckoutDraft(it) },
                        onNext = { nav.navigate(Routes.CHECKOUT_DELIVERY) },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.CHECKOUT_DELIVERY) {
                    CheckoutDeliveryScreen(
                        state = state,
                        onUpdateDraft = { vm.updateCheckoutDraft(it) },
                        onNext = { nav.navigate(Routes.CHECKOUT_PAYMENT) },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.CHECKOUT_PAYMENT) {
                    CheckoutPaymentScreen(
                        state = state,
                        onUpdateDraft = { vm.updateCheckoutDraft(it) },
                        onPlaceOrder = {
                            vm.placeOrder(
                                onSuccess = {
                                    nav.navigate(Routes.ORDER_SUCCESS) {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                },
                                onFailure = {}
                            )
                        },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.ORDER_SUCCESS) {
                    OrderSuccessScreen(
                        order = state.lastPlacedOrder,
                        onTrackOrder = { id -> nav.navigate("order_tracking/${Uri.encode(id)}") },
                        onContinueShopping = {
                            nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                        }
                    )
                }

                // 24-27. Orders List, Tracking, Detail, Return/Exchange
                composable(Routes.ORDERS) {
                    OrderListScreen(
                        orders = state.orders,
                        onBack = { nav.popBackStack() },
                        onOpenOrder = { id -> nav.navigate("order_detail/${Uri.encode(id)}") },
                        onShopNow = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } }
                    )
                }
                composable(
                    route = Routes.ORDER_TRACKING,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                ) { entry ->
                    OrderTrackingScreen(
                        orderId = Uri.decode(entry.arguments?.getString("orderId") ?: ""),
                        orders = state.orders,
                        shopSettings = state.shopSettings,
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(
                    route = Routes.ORDER_DETAIL,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                ) { entry ->
                    val id = Uri.decode(entry.arguments?.getString("orderId") ?: "")
                    OrderDetailScreen(
                        orderId = id,
                        orders = state.orders,
                        onBack = { nav.popBackStack() },
                        onTrackOrder = { oid -> nav.navigate("order_tracking/${Uri.encode(oid)}") },
                        onBuyAgain = { order ->
                            vm.buyAgain(order)
                            nav.navigate(Routes.CART)
                        },
                        onReturnExchange = { oid -> nav.navigate("return_exchange/${Uri.encode(oid)}") }
                    )
                }
                composable(
                    route = Routes.RETURN_EXCHANGE,
                    arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                ) { entry ->
                    val id = Uri.decode(entry.arguments?.getString("orderId") ?: "")
                    ReturnExchangeScreen(
                        orderId = id,
                        orders = state.orders,
                        shopSettings = state.shopSettings,
                        onBack = { nav.popBackStack() },
                        onSubmit = { oid, prodName, reason -> vm.submitReturnRequest(oid, prodName, reason) }
                    )
                }

                // 28. Wishlist
                composable(Routes.WISHLIST) {
                    WishlistScreen(
                        state = state,
                        onOpenProduct = { p -> nav.navigate("product/${Uri.encode(p.slug)}") },
                        onMoveToCart = { p ->
                            vm.moveWishlistToCart(p)
                            nav.navigate(Routes.CART)
                        },
                        onRemove = { vm.toggleWishlist(it) },
                        onOpenCart = { nav.navigate(Routes.CART) },
                        onStartShopping = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } }
                    )
                }

                // 29-30. Account & Profile/Addresses
                composable(Routes.ACCOUNT) {
                    AccountScreen(
                        state = state,
                        onOpenLogin = { nav.navigate(Routes.LOGIN) },
                        onOpenProfileAddresses = { nav.navigate(Routes.PROFILE_ADDRESSES) },
                        onOpenOrders = { nav.navigate(Routes.ORDERS) },
                        onOpenWishlist = { nav.navigate(Routes.WISHLIST) },
                        onOpenOutlets = { nav.navigate(Routes.OUTLETS) },
                        onOpenLanguage = { nav.navigate(Routes.LANGUAGE) },
                        onOpenHelp = { nav.navigate(Routes.HELP_FAQ) },
                        onOpenContact = { nav.navigate(Routes.CONTACT) },
                        onOpenAbout = { nav.navigate(Routes.ABOUT) },
                        onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                        onOpenCart = { nav.navigate(Routes.CART) },
                        onLogout = { vm.logout() }
                    )
                }
                composable(Routes.PROFILE_ADDRESSES) {
                    ProfileAddressesScreen(
                        state = state,
                        onSaveProfile = { name, phone -> vm.loginOrRegister(name, phone) },
                        onSaveAddress = { vm.saveAddress(it) },
                        onDeleteAddress = { vm.deleteAddress(it) },
                        onBack = { nav.popBackStack() }
                    )
                }

                // 31. Outlets List & Detail
                composable(Routes.OUTLETS) {
                    OutletsListScreen(
                        outlets = state.outlets,
                        shopSettings = state.shopSettings,
                        onBack = { nav.popBackStack() },
                        onOpenOutlet = { o -> nav.navigate("outlet_detail/${Uri.encode(o.id)}") }
                    )
                }
                composable(
                    route = Routes.OUTLET_DETAIL,
                    arguments = listOf(navArgument("outletId") { type = NavType.StringType })
                ) { entry ->
                    OutletDetailScreen(
                        outletId = Uri.decode(entry.arguments?.getString("outletId") ?: ""),
                        outlets = state.outlets,
                        shopSettings = state.shopSettings,
                        onBack = { nav.popBackStack() }
                    )
                }

                // 32. Help / FAQ, Contact, About, Settings, Language
                composable(Routes.HELP_FAQ) {
                    HelpFaqScreen(
                        language = state.language,
                        shopSettings = state.shopSettings,
                        outlets = state.outlets,
                        onBack = { nav.popBackStack() },
                        onOpenContact = { nav.navigate(Routes.CONTACT) }
                    )
                }
                composable(Routes.CONTACT) {
                    ContactScreen(onBack = { nav.popBackStack() })
                }
                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { nav.popBackStack() })
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        state = state,
                        onOpenLanguage = { nav.navigate(Routes.LANGUAGE) },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.LANGUAGE) {
                    LanguageScreen(
                        current = state.language,
                        onSelect = { vm.setLanguage(it) },
                        onBack = { nav.popBackStack() }
                    )
                }
            }
        }
    }
}
