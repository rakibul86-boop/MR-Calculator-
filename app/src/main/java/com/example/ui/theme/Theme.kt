package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = Color(0xFF061B3A),
    primaryContainer = Color(0xFF1E3761),
    onPrimaryContainer = Color(0xFFD8E8FF),
    secondary = BrandVioletDark,
    onSecondary = Color(0xFF1C0E45),
    secondaryContainer = Color(0xFF32255E),
    onSecondaryContainer = Color(0xFFE7DFFF),
    tertiary = SoftSuccessDark,
    onTertiary = Color(0xFF032116),
    background = DarkBgTop,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceSolid,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariantSolid,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = CoralErrorDark
)

private val LightColorScheme = lightColorScheme(
    primary = BrandBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EEFF),
    onPrimaryContainer = Color(0xFF0B357A),
    secondary = BrandVioletLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEE9FF),
    onSecondaryContainer = Color(0xFF372380),
    tertiary = SoftSuccessLight,
    onTertiary = Color.White,
    background = LightBgTop,
    onBackground = LightTextPrimary,
    surface = LightSurfaceSolid,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariantSolid,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = CoralErrorLight
)

@Immutable
data class GlassStyle(
    val isDark: Boolean,
    val liquidGlassEnabled: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardFill: Color,
    val keyFill: Color,
    val keyOperatorFill: Color,
    val keyFunctionFill: Color,
    val borderColor: Color,
    val borderHighlightTop: Color,
    val shadowColor: Color,
    val navBarFill: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val warningColor: Color
)

val LocalGlassStyle = staticCompositionLocalOf {
    GlassStyle(
        isDark = false,
        liquidGlassEnabled = true,
        bgTop = LightBgTop,
        bgBottom = LightBgBottom,
        cardFill = LightSurfaceGlass,
        keyFill = LightKeyGlass,
        keyOperatorFill = Color(0x1C8065E8),
        keyFunctionFill = Color(0x1A398BFF),
        borderColor = LightBorderSubtle,
        borderHighlightTop = Color(0xFFFFFFFF),
        shadowColor = Color(0x14111A2E),
        navBarFill = Color(0xE6FFFFFF),
        orbPrimary = Color(0x36398BFF),
        orbSecondary = Color(0x2E8065E8),
        orbTertiary = Color(0x1E5CC8FF),
        warningColor = SoftWarningLight
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MrCalculatorTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    liquidGlassEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val glassStyle = if (isDark) {
        GlassStyle(
            isDark = true,
            liquidGlassEnabled = liquidGlassEnabled,
            bgTop = DarkBgTop,
            bgBottom = DarkBgBottom,
            cardFill = if (liquidGlassEnabled) DarkSurfaceGlass else DarkSurfaceSolid,
            keyFill = if (liquidGlassEnabled) DarkKeyGlass else DarkSurfaceVariantSolid,
            keyOperatorFill = if (liquidGlassEnabled) Color(0x339F89F5) else Color(0xFF2D254D),
            keyFunctionFill = if (liquidGlassEnabled) Color(0x2B5FA3FF) else Color(0xFF1C3052),
            borderColor = if (liquidGlassEnabled) DarkBorderGlass else DarkOutline,
            borderHighlightTop = if (liquidGlassEnabled) Color(0x4DFFFFFF) else DarkOutline,
            shadowColor = Color(0x33000000),
            navBarFill = if (liquidGlassEnabled) Color(0xD9171F33) else DarkSurfaceSolid,
            orbPrimary = Color(0x38398BFF),
            orbSecondary = Color(0x2E8065E8),
            orbTertiary = Color(0x2238BDF8),
            warningColor = SoftWarningDark
        )
    } else {
        GlassStyle(
            isDark = false,
            liquidGlassEnabled = liquidGlassEnabled,
            bgTop = LightBgTop,
            bgBottom = LightBgBottom,
            cardFill = if (liquidGlassEnabled) LightSurfaceGlass else LightSurfaceSolid,
            keyFill = if (liquidGlassEnabled) LightKeyGlass else LightSurfaceVariantSolid,
            keyOperatorFill = if (liquidGlassEnabled) Color(0x1C8065E8) else Color(0xFFECE7FF),
            keyFunctionFill = if (liquidGlassEnabled) Color(0x1A398BFF) else Color(0xFFE3EEFF),
            borderColor = if (liquidGlassEnabled) LightBorderSubtle else LightOutline,
            borderHighlightTop = if (liquidGlassEnabled) Color(0xFFFFFFFF) else LightOutline,
            shadowColor = Color(0x14111A2E),
            navBarFill = if (liquidGlassEnabled) Color(0xE8FFFFFF) else LightSurfaceSolid,
            orbPrimary = Color(0x33398BFF),
            orbSecondary = Color(0x2A8065E8),
            orbTertiary = Color(0x2260A5FA),
            warningColor = SoftWarningLight
        )
    }

    CompositionLocalProvider(LocalGlassStyle provides glassStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
