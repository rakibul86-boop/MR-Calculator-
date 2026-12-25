package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = SapphireDark,
    onPrimary = Color(0xFF04142B),
    primaryContainer = Color(0xFF17325C),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = SolarAmberDark,
    onSecondary = Color(0xFF2B1200),
    secondaryContainer = Color(0xFF42220B),
    onSecondaryContainer = Color(0xFFFFDEC2),
    tertiary = VaultEmeraldDark,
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
    primary = SapphireLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0A2E6E),
    secondary = SolarAmberLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5D4),
    onSecondaryContainer = Color(0xFF541C00),
    tertiary = VaultEmeraldLight,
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
    val navBarFill: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color
)

val LocalGlassStyle = staticCompositionLocalOf {
    GlassStyle(
        isDark = false,
        liquidGlassEnabled = true,
        bgTop = LightBgTop,
        bgBottom = LightBgBottom,
        cardFill = LightSurfaceGlass,
        keyFill = LightKeyGlass,
        keyOperatorFill = Color(0x22EA580C),
        keyFunctionFill = Color(0x1F1A6BFF),
        borderColor = LightBorderGlass,
        borderHighlightTop = Color(0xF5FFFFFF),
        navBarFill = Color(0xCCFFFFFF),
        orbPrimary = Color(0x551A6BFF),
        orbSecondary = Color(0x4000B4D8),
        orbTertiary = Color(0x33FF7A1A)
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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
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
            keyOperatorFill = if (liquidGlassEnabled) Color(0x38FF9238) else Color(0xFF3A2312),
            keyFunctionFill = if (liquidGlassEnabled) Color(0x2E4C9AFF) else Color(0xFF192B4A),
            borderColor = if (liquidGlassEnabled) DarkBorderGlass else DarkOutline,
            borderHighlightTop = if (liquidGlassEnabled) Color(0x4DFFFFFF) else DarkOutline,
            navBarFill = if (liquidGlassEnabled) Color(0xCC0D1424) else DarkSurfaceSolid,
            orbPrimary = Color(0x441A6BFF),
            orbSecondary = Color(0x3300B4D8),
            orbTertiary = Color(0x297C3AED)
        )
    } else {
        GlassStyle(
            isDark = false,
            liquidGlassEnabled = liquidGlassEnabled,
            bgTop = LightBgTop,
            bgBottom = LightBgBottom,
            cardFill = if (liquidGlassEnabled) LightSurfaceGlass else LightSurfaceSolid,
            keyFill = if (liquidGlassEnabled) LightKeyGlass else LightSurfaceVariantSolid,
            keyOperatorFill = if (liquidGlassEnabled) Color(0x21EA580C) else Color(0xFFFFEADF),
            keyFunctionFill = if (liquidGlassEnabled) Color(0x1C1A6BFF) else Color(0xFFE1ECFF),
            borderColor = if (liquidGlassEnabled) LightBorderGlass else LightOutline,
            borderHighlightTop = if (liquidGlassEnabled) Color(0xFFFFFFFF) else LightOutline,
            navBarFill = if (liquidGlassEnabled) Color(0xD9F4F8FD) else LightSurfaceSolid,
            orbPrimary = Color(0x441A6BFF),
            orbSecondary = Color(0x3800B4D8),
            orbTertiary = Color(0x29FF7A1A)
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
