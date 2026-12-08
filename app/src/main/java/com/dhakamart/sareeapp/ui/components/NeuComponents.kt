package com.dhakamart.sareeapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhakamart.sareeapp.core.RustCore
import com.dhakamart.sareeapp.model.Product
import com.dhakamart.sareeapp.ui.theme.*

@Composable
fun AssetOrUrlImage(
    model: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val req = remember(model, context) {
        ImageRequest.Builder(context)
            .data(model)
            .crossfade(false)
            .error(android.R.drawable.ic_menu_gallery)
            .build()
    }
    AsyncImage(
        model = req,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun NeuPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .height(DhakaTokens.ButtonHeight)
            .then(
                when {
                    !enabled -> Modifier.background(DhakaTokens.BgSurface, cardShape(DhakaTokens.RadiusPill))
                    pressed -> Modifier.neuPressed(DhakaTokens.RadiusPill)
                    else -> Modifier.neuRaised(DhakaTokens.RadiusPill)
                }
            )
            .clip(cardShape(DhakaTokens.RadiusPill))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = DhakaTokens.ButtonLabel.copy(
                color = if (enabled) DhakaTokens.AccentRed else DhakaTokens.DisabledGrey,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NeuSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .height(DhakaTokens.ButtonHeight)
            .then(
                when {
                    !enabled -> Modifier.background(DhakaTokens.BgSurface, cardShape(DhakaTokens.RadiusPill))
                    pressed -> Modifier.neuPressed(DhakaTokens.RadiusPill)
                    else -> Modifier.neuRaised(DhakaTokens.RadiusPill)
                }
            )
            .clip(cardShape(DhakaTokens.RadiusPill))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = DhakaTokens.ButtonLabel.copy(
                color = if (enabled) DhakaTokens.TextCharcoal else DhakaTokens.DisabledGrey
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NeuGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(cardShape(DhakaTokens.RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = DhakaTokens.ButtonLabel.copy(color = DhakaTokens.AccentRed)
        )
    }
}

@Composable
fun NeuIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = DhakaTokens.TextCharcoal,
    size: Dp = 40.dp,
    badgeCount: Int = 0
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .neuSmall(size / 2)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
                    .clip(CircleShape)
                    .background(DhakaTokens.AccentRed)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = DhakaTokens.ShadowLight,
                    lineHeight = 12.sp
                )
            }
        }
    }
}

@Composable
fun NeuChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .then(
                if (selected) Modifier.neuPressed(DhakaTokens.RadiusPill)
                else Modifier.neuRaised(DhakaTokens.RadiusPill, offset = 4.dp, blur = 8.dp)
            )
            .clip(cardShape(DhakaTokens.RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) DhakaTokens.AccentRed else DhakaTokens.TextCharcoal,
            maxLines = 1
        )
    }
}

@Composable
fun NeuBadge(
    text: String,
    color: Color = DhakaTokens.TextCharcoal,
    goldDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .neuSmall(12.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (goldDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(DhakaTokens.AccentGold)
            )
        }
        Text(text = text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
fun NeuTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .neuPressed(DhakaTokens.RadiusPill)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = DhakaTokens.TextMuted, modifier = Modifier.size(18.dp))
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = DhakaTokens.Body,
                singleLine = singleLine,
                cursorBrush = SolidColor(DhakaTokens.AccentRed),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailingIcon != null) {
            trailingIcon()
        }
    }
}

@Composable
fun NeuProductCard(
    product: Product,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onWishlistToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(DhakaTokens.RadiusCard)
            .clip(cardShape(DhakaTokens.RadiusCard))
            .clickable(onClick = onClick)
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
                model = product.displayImageModel,
                contentDescription = product.name,
                modifier = Modifier.fillMaxSize()
            )

            if (!product.isInStock) {
                NeuBadge(
                    text = "Out of Stock",
                    color = DhakaTokens.AlertRed,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            } else if (product.verified) {
                NeuBadge(
                    text = "NEW",
                    color = DhakaTokens.TextCharcoal,
                    goldDot = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(32.dp)
                    .neuSmall(16.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onWishlistToggle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Wishlist",
                    tint = if (isWishlisted) DhakaTokens.AccentRed else DhakaTokens.TextCharcoal,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = product.name,
            style = DhakaTokens.Body.copy(fontWeight = FontWeight.Medium),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val metaLine = listOf(product.fabric, product.colour).filter { it.isNotBlank() }.joinToString(" • ")
        if (metaLine.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = metaLine,
                style = DhakaTokens.Caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = RustCore.formatPriceTk(product.priceTk),
            style = DhakaTokens.Price
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = if (product.isInStock) "In Stock" else "Out of Stock",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (product.isInStock) DhakaTokens.SuccessGreen else DhakaTokens.AlertRed
        )
    }
}

@Composable
fun NeuTopBar(
    title: String? = null,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    onSearchClick: (() -> Unit)? = null,
    onWishlistClick: (() -> Unit)? = null,
    onCartClick: (() -> Unit)? = null,
    cartCount: Int = 0
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DhakaTokens.BgSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (showBack) {
                NeuIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            if (title != null) {
                Text(
                    text = title,
                    style = DhakaTokens.Heading1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Box(
                    modifier = Modifier
                        .neuSmall(14.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    AssetOrUrlImage(
                        model = "file:///android_asset/brand/logo.png",
                        contentDescription = "Dhaka Mart",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(24.dp).widthIn(max = 140.dp)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onSearchClick != null) {
                NeuIconButton(icon = Icons.Outlined.Search, contentDescription = "Search", onClick = onSearchClick)
            }
            if (onWishlistClick != null) {
                NeuIconButton(icon = Icons.Outlined.FavoriteBorder, contentDescription = "Wishlist", onClick = onWishlistClick)
            }
            if (onCartClick != null) {
                NeuIconButton(
                    icon = Icons.Outlined.ShoppingBag,
                    contentDescription = "Cart",
                    onClick = onCartClick,
                    badgeCount = cartCount
                )
            }
        }
    }
}

enum class MainTab(val route: String, val label: String, val icon: ImageVector, val activeIcon: ImageVector) {
    HOME("home", "Home", Icons.Outlined.Home, Icons.Filled.Home),
    CATEGORIES("categories", "Categories", Icons.Outlined.GridView, Icons.Filled.GridView),
    SEARCH("search", "Search", Icons.Outlined.Search, Icons.Filled.Search),
    WISHLIST("wishlist", "Wishlist", Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
    ACCOUNT("account", "Account", Icons.Outlined.PersonOutline, Icons.Filled.Person)
}

@Composable
fun NeuBottomNavBar(
    currentRoute: String,
    wishlistCount: Int = 0,
    onSelect: (MainTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DhakaTokens.BgSurface)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .neuRaised(DhakaTokens.RadiusPill, offset = 4.dp, blur = 10.dp)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MainTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (selected) Modifier
                            .neuPressed(18.dp)
                            .background(DhakaTokens.AccentRed.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                        else Modifier
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(tab) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (selected) tab.activeIcon else tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) DhakaTokens.AccentRed else DhakaTokens.TextMuted,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(22.dp)
                        )
                        if (tab == MainTab.WISHLIST && wishlistCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 2.dp, y = (-4).dp)
                                    .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                    .clip(CircleShape)
                                    .background(DhakaTokens.AccentRed)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (wishlistCount > 99) "99+" else wishlistCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DhakaTokens.ShadowLight,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) DhakaTokens.AccentRed else DhakaTokens.TextMuted,
                        maxLines = 1
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(DhakaTokens.AccentRed)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeuEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaText: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .neuRaised(42.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = DhakaTokens.AccentRed, modifier = Modifier.size(36.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = title, style = DhakaTokens.Heading1, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = subtitle, style = DhakaTokens.Body.copy(color = DhakaTokens.TextMuted), textAlign = TextAlign.Center)
        if (ctaText != null && onCtaClick != null) {
            Spacer(modifier = Modifier.height(20.dp))
            NeuPrimaryButton(text = ctaText, onClick = onCtaClick)
        }
    }
}

@Composable
fun NeuSkeletonGrid(modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(2) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .neuPressed(DhakaTokens.RadiusCard)
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 4f)
                                .neuPressed(DhakaTokens.RadiusImage)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth(0.85f).height(14.dp).neuPressed(8.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp).neuPressed(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun GoldAccentRule(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(DhakaTokens.AccentGold.copy(alpha = 0.45f))
    )
}
