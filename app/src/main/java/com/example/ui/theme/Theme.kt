package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LightIslamicColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = EmeraldLight,
    onTertiary = Color.White,
    background = Color(0xFFF4FCFA),
    onBackground = TextPrimaryDark,
    surface = Color(0xFFFCFFFE),
    onSurface = TextPrimaryDark,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = ParchmentBorder,
    outlineVariant = Color(0xFFD2C7B0)
)

val DarkIslamicColorScheme = darkColorScheme(
    primary = Color(0xFF55C7A2),
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF0F4E3B),
    onPrimaryContainer = Color(0xFFBCEFD8),
    secondary = GoldLight,
    onSecondary = Color(0xFF3F2E00),
    secondaryContainer = Color(0xFF5C4300),
    onSecondaryContainer = Color(0xFFFFE08B),
    tertiary = Color(0xFF80D4B6),
    onTertiary = Color(0xFF003829),
    background = NightBg,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightTextSecondary,
    outline = NightBorder,
    outlineVariant = Color(0xFF3A5348)
)

enum class QuranReadingMode {
    LIGHT, SEPIA, DARK
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkIslamicColorScheme else LightIslamicColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
