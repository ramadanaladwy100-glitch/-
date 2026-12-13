package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LightIslamicColorScheme = lightColorScheme(
    primary = EmeraldPrimaryBase,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = EmeraldLightBase,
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

/** سجل الثيمات: كل ثيم له id واسم ونسخة فاتحة ونسخة داكنة. ثيم جديد = سطر واحد هنا. */
data class AppThemeSpec(
    val id: String,
    val title: String,
    val light: androidx.compose.material3.ColorScheme,
    val dark: androidx.compose.material3.ColorScheme,
    val ornate: Boolean = false
)

val GreenLightScheme = lightColorScheme(
    primary = Color(0xFF1B8A3A), onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F0CF), onPrimaryContainer = Color(0xFF00210B),
    secondary = Color(0xFF7CB342), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F3CC), onSecondaryContainer = Color(0xFF1A2A00),
    tertiary = Color(0xFF2E7D32), onTertiary = Color.White,
    background = Color(0xFFF1FAF1), onBackground = Color(0xFF14231A),
    surface = Color(0xFFFAFFFA), onSurface = Color(0xFF14231A),
    surfaceVariant = Color(0xFFDDEFDD), onSurfaceVariant = Color(0xFF3E5646),
    outline = Color(0xFFB5D2B8), outlineVariant = Color(0xFFCFE3D1)
)
val GreenDarkScheme = darkColorScheme(
    primary = Color(0xFF6FDC8C), onPrimary = Color(0xFF003914),
    primaryContainer = Color(0xFF0F5326), onPrimaryContainer = Color(0xFFC8F0CF),
    secondary = Color(0xFFB2D97F), onSecondary = Color(0xFF233600),
    secondaryContainer = Color(0xFF38501A), onSecondaryContainer = Color(0xFFD9F2B0),
    tertiary = Color(0xFF8BD79A), onTertiary = Color(0xFF00391B),
    background = Color(0xFF0C1710), onBackground = Color(0xFFE2EFE5),
    surface = Color(0xFF13211A), onSurface = Color(0xFFE2EFE5),
    surfaceVariant = Color(0xFF1D3025), onSurfaceVariant = Color(0xFFA9C4B0),
    outline = Color(0xFF2D4A39), outlineVariant = Color(0xFF3A5A47)
)

// عثماني: عنابي وفيروزي وذهبي
val OttomanLightScheme = lightColorScheme(
    primary = Color(0xFF7A1F2B), onPrimary = Color.White,
    primaryContainer = Color(0xFFF6D9DC), onPrimaryContainer = Color(0xFF3A0A12),
    secondary = Color(0xFFB8860B), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBEFC8), onSecondaryContainer = Color(0xFF3A2900),
    tertiary = Color(0xFF127C86), onTertiary = Color.White,
    background = Color(0xFFFBF5EA), onBackground = Color(0xFF2A1A1D),
    surface = Color(0xFFFFFAF2), onSurface = Color(0xFF2A1A1D),
    surfaceVariant = Color(0xFFF0E2CC), onSurfaceVariant = Color(0xFF5B4440),
    outline = Color(0xFFD9BE8A), outlineVariant = Color(0xFFE6D3AE)
)
val OttomanDarkScheme = darkColorScheme(
    primary = Color(0xFFE08A97), onPrimary = Color(0xFF4A0F1A),
    primaryContainer = Color(0xFF6A1826), onPrimaryContainer = Color(0xFFF6D9DC),
    secondary = Color(0xFFE7C15A), onSecondary = Color(0xFF3A2900),
    secondaryContainer = Color(0xFF5C4300), onSecondaryContainer = Color(0xFFFFE08B),
    tertiary = Color(0xFF5CC8D0), onTertiary = Color(0xFF00363A),
    background = Color(0xFF1B0E11), onBackground = Color(0xFFF1E3E0),
    surface = Color(0xFF26151A), onSurface = Color(0xFFF1E3E0),
    surfaceVariant = Color(0xFF3A2429), onSurfaceVariant = Color(0xFFD1B9B3),
    outline = Color(0xFF5A3B40), outlineVariant = Color(0xFF6E4A50)
)

const val THEME_EMERALD = "emerald"
const val THEME_GREEN = "green"
const val THEME_OTTOMAN = "ottoman"

val AppThemes: List<AppThemeSpec> = listOf(
    AppThemeSpec(THEME_EMERALD, "الزمردي (الحالي)", LightIslamicColorScheme, DarkIslamicColorScheme),
    AppThemeSpec(THEME_GREEN, "أخضر إسلامي", GreenLightScheme, GreenDarkScheme),
    AppThemeSpec(THEME_OTTOMAN, "عثماني", OttomanLightScheme, OttomanDarkScheme, ornate = true)
)

fun themeSpec(id: String?): AppThemeSpec = AppThemes.firstOrNull { it.id == id } ?: AppThemes.first()

val LocalAppTheme = androidx.compose.runtime.compositionLocalOf { AppThemes.first() }

private val OttomanTypography = Typography.copy(
    headlineLarge = Typography.headlineLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
    headlineMedium = Typography.headlineMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
    titleLarge = Typography.titleLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
    titleMedium = Typography.titleMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
    titleSmall = Typography.titleSmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
)

/** بترجّع نفس الخطوط بس بخط المستخدم المختار */
private fun androidx.compose.material3.Typography.withFontFamily(f: androidx.compose.ui.text.font.FontFamily): androidx.compose.material3.Typography = androidx.compose.material3.Typography(
    displayLarge = displayLarge.copy(fontFamily = f),
    displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f),
    headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f),
    titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f),
    bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f),
    labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeId: String = THEME_EMERALD,
    /** الخط اللي المستخدم اختاره من شاشة الخطوط (null = خط النظام) */
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    content: @Composable () -> Unit
) {
    val spec = themeSpec(themeId)
    val colorScheme = if (darkTheme) spec.dark else spec.light
    when (spec.id) {
        THEME_OTTOMAN -> if (darkTheme) Brand.set(Color(0xFF9B2F3E), Color(0xFFB4455A), Color(0xFF5A1420))
                         else Brand.set(Color(0xFF7A1F2B), Color(0xFF9B2F3E), Color(0xFF4A0F1A))
        THEME_GREEN -> if (darkTheme) Brand.set(Color(0xFF1B8A3A), Color(0xFF2FA24F), Color(0xFF0F5326))
                       else Brand.set(Color(0xFF1B8A3A), Color(0xFF2FA24F), Color(0xFF0F5326))
        else -> Brand.set(EmeraldPrimaryBase, EmeraldLightBase, EmeraldDarkBase)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAppTheme provides spec) {
        val baseTypography = if (spec.ornate) OttomanTypography else Typography
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (fontFamily != null) baseTypography.withFontFamily(fontFamily) else baseTypography,
            content = content
        )
    }
}
