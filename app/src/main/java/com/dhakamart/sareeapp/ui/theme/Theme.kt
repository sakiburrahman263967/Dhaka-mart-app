package com.dhakamart.sareeapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dhaka Mart Design Tokens — Master Prompt Section 5:
 * Light-Red Neumorphism, Old Classic Vibe.
 */
object DhakaTokens {
    // Section 5.1 Colour Palette (exact tokens)
    val BgSurface = Color(0xFFFBEDEA)
    val ShadowLight = Color(0xFFFFF6F4)
    val ShadowDark = Color(0xFFE3C4BE)
    val AccentRed = Color(0xFFA31621)
    val AccentGold = Color(0xFFC9A227)
    val TextCharcoal = Color(0xFF222222)
    val TextMuted = Color(0xFF555555)
    val SuccessGreen = Color(0xFF1E7B34)
    val AlertRed = Color(0xFFC62828)
    val SaleOrange = Color(0xFFE65100)
    val DisabledGrey = Color(0xFF9AA0A6)

    // Section 5.3 Spacing & Radius
    val Space8 = 8.dp
    val Space16 = 16.dp
    val Space24 = 24.dp
    val RadiusCard = 20.dp
    val RadiusImage = 16.dp
    val RadiusPill = 24.dp
    val RadiusSheet = 24.dp
    val ButtonHeight = 48.dp

    // Section 5.2 Typography
    val ClassicSerif = FontFamily.Serif
    val CleanSans = FontFamily.SansSerif

    val DisplayHero = TextStyle(
        fontFamily = ClassicSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        color = TextCharcoal
    )
    val Heading1 = TextStyle(
        fontFamily = ClassicSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = TextCharcoal
    )
    val Heading2 = TextStyle(
        fontFamily = CleanSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextCharcoal
    )
    val Body = TextStyle(
        fontFamily = CleanSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextCharcoal
    )
    val Caption = TextStyle(
        fontFamily = CleanSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TextMuted
    )
    val Price = TextStyle(
        fontFamily = CleanSans,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        color = AccentRed
    )
    val ButtonLabel = TextStyle(
        fontFamily = CleanSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    )
}

private val DhakaColorScheme = lightColorScheme(
    primary = DhakaTokens.AccentRed,
    onPrimary = DhakaTokens.BgSurface,
    secondary = DhakaTokens.AccentGold,
    onSecondary = DhakaTokens.TextCharcoal,
    background = DhakaTokens.BgSurface,
    onBackground = DhakaTokens.TextCharcoal,
    surface = DhakaTokens.BgSurface,
    onSurface = DhakaTokens.TextCharcoal,
    surfaceVariant = DhakaTokens.BgSurface,
    onSurfaceVariant = DhakaTokens.TextMuted,
    error = DhakaTokens.AlertRed
)

private val DhakaTypography = Typography(
    displaySmall = DhakaTokens.DisplayHero,
    headlineSmall = DhakaTokens.Heading1,
    titleMedium = DhakaTokens.Heading2,
    bodyMedium = DhakaTokens.Body,
    bodySmall = DhakaTokens.Caption,
    labelLarge = DhakaTokens.ButtonLabel
)

@Composable
fun DhakaMartTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DhakaColorScheme,
        typography = DhakaTypography,
        content = content
    )
}

/**
 * Neu / Raised, Neu / Small, Neu / Large — two soft shadows, NO border, same #FBEDEA fill.
 */
fun Modifier.neuRaised(
    cornerRadius: Dp = DhakaTokens.RadiusCard,
    offset: Dp = 6.dp,
    blur: Dp = 12.dp,
    surfaceColor: Color = DhakaTokens.BgSurface
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val offsetPx = offset.toPx()
    val blurPx = blur.toPx()

    drawIntoCanvas { canvas ->
        val lightPaint = Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                color = surfaceColor.toArgb()
                setShadowLayer(blurPx, -offsetPx, -offsetPx, DhakaTokens.ShadowLight.toArgb())
            }
        }
        val darkPaint = Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                color = surfaceColor.toArgb()
                setShadowLayer(blurPx, offsetPx, offsetPx, DhakaTokens.ShadowDark.toArgb())
            }
        }
        canvas.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, darkPaint)
        canvas.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, lightPaint)
    }
    drawRoundRect(
        color = surfaceColor,
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )
}

fun Modifier.neuSmall(cornerRadius: Dp = 16.dp): Modifier =
    neuRaised(cornerRadius = cornerRadius, offset = 3.dp, blur = 6.dp)

fun Modifier.neuLarge(cornerRadius: Dp = 24.dp): Modifier =
    neuRaised(cornerRadius = cornerRadius, offset = 8.dp, blur = 16.dp)

/**
 * Neu / Pressed (inset) — pushed-in effect for active bottom nav pill, selected chips, search bar.
 */
fun Modifier.neuPressed(
    cornerRadius: Dp = DhakaTokens.RadiusPill,
    offset: Dp = 4.dp,
    blur: Dp = 8.dp,
    surfaceColor: Color = DhakaTokens.BgSurface
): Modifier = this.drawWithContent {
    val radiusPx = cornerRadius.toPx()
    val offsetPx = offset.toPx()
    val blurPx = blur.toPx()

    drawRoundRect(
        color = surfaceColor,
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )

    drawContent()

    val clip = Path().apply {
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius(radiusPx, radiusPx)))
    }
    clipPath(clip, clipOp = ClipOp.Intersect) {
        drawIntoCanvas { canvas ->
            val darkInset = Paint().apply {
                asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.TRANSPARENT
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = blurPx * 1.5f
                    setShadowLayer(blurPx, offsetPx, offsetPx, DhakaTokens.ShadowDark.toArgb())
                }
            }
            val lightInset = Paint().apply {
                asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.TRANSPARENT
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = blurPx * 1.5f
                    setShadowLayer(blurPx, -offsetPx, -offsetPx, DhakaTokens.ShadowLight.toArgb())
                }
            }
            val pad = blurPx * 0.65f
            canvas.drawRoundRect(
                -pad, -pad, size.width + pad, size.height + pad,
                radiusPx + pad, radiusPx + pad, darkInset
            )
            canvas.drawRoundRect(
                -pad, -pad, size.width + pad, size.height + pad,
                radiusPx + pad, radiusPx + pad, lightInset
            )
        }
    }
}

fun cardShape(radius: Dp = DhakaTokens.RadiusCard) = RoundedCornerShape(radius)
