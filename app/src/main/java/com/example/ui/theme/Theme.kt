package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Deep Twilight Violet & Glowing Lavender palette from user's attached design
private val DarkColorScheme = darkColorScheme(
    primary = LilacPrimary,
    onPrimary = TwilightDark,
    primaryContainer = LilacContainer,
    onPrimaryContainer = LilacLight,
    secondary = LilacAccent,
    onSecondary = TextWhite,
    secondaryContainer = TwilightSurfaceElevated,
    onSecondaryContainer = LilacLight,
    tertiary = GlowSky,
    onTertiary = TwilightDark,
    tertiaryContainer = TwilightSurfaceElevated,
    onTertiaryContainer = TextWhite,
    error = GlowCoral,
    errorContainer = Color(0xFF450A0A),
    onError = TextWhite,
    onErrorContainer = Color(0xFFFECACA),
    background = TwilightDark,
    onBackground = TextWhite,
    surface = TwilightSurface,
    onSurface = TextWhite,
    surfaceVariant = TwilightSurfaceElevated,
    onSurfaceVariant = TextMutedLavender,
    outline = TwilightBorder,
    outlineVariant = Color(0xFF402882)
)

private val LightColorScheme = lightColorScheme(
    primary = LilacAccent,
    onPrimary = TextWhite,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF4C1D95),
    secondary = LilacPrimary,
    onSecondary = TextWhite,
    secondaryContainer = Color(0xFFF3E8FF),
    onSecondaryContainer = Color(0xFF581C87),
    tertiary = GlowSky,
    onTertiary = TextWhite,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0369A1),
    error = GlowCoral,
    errorContainer = Color(0xFFFEE2E2),
    onError = TextWhite,
    onErrorContainer = Color(0xFF991B1B),
    background = Color(0xFF0D0622), // Keep immersive dark twilight as primary brand aesthetic
    onBackground = TextWhite,
    surface = TwilightSurface,
    onSurface = TextWhite,
    surfaceVariant = TwilightSurfaceElevated,
    onSurfaceVariant = TextMutedLavender,
    outline = TwilightBorder,
    outlineVariant = Color(0xFF402882)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Default to stunning dark twilight UI
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
