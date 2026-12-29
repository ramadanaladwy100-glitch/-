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

// فاتح عصري (التصميم الجديد): خلفية كريمي/منت، أخضر مزرق هادي، كروت بيضا بحواف كبيرة
val CreamMint = Color(0xFFEFF7F5)
val CreamTeal = Color(0xFF1C6F6B)
val CreamTealDark = Color(0xFF14524F)

val CreamLightScheme = lightColorScheme(
    primary = CreamTeal, onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEDEA), onPrimaryContainer = Color(0xFF0C2E2C),
    secondary = Color(0xFF3E8E86), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F0ED), onSecondaryContainer = Color(0xFF0F3330),
    tertiary = Color(0xFFB08A4F), onTertiary = Color.White,
    background = Color(0xFFFBF9F4), onBackground = Color(0xFF17201F),
    surface = Color.White, onSurface = Color(0xFF17201F),
    surfaceVariant = Color(0xFFF0F5F3), onSurfaceVariant = Color(0xFF5C6B69),
    outline = Color(0xFFDDE6E3), outlineVariant = Color(0xFFEAF0EE)
)
val CreamDarkScheme = darkColorScheme(
    primary = Color(0xFF7FC9C2), onPrimary = Color(0xFF0B2725),
    primaryContainer = Color(0xFF235955), onPrimaryContainer = Color(0xFFD6EDEA),
    secondary = Color(0xFF9FD8D1), onSecondary = Color(0xFF0B2725),
    secondaryContainer = Color(0xFF1E4A47), onSecondaryContainer = Color(0xFFD6EDEA),
    tertiary = Color(0xFFE2C48E), onTertiary = Color(0xFF3A2A0C),
    background = Color(0xFF101716), onBackground = Color(0xFFE9EFED),
    surface = Color(0xFF182120), onSurface = Color(0xFFE9EFED),
    surfaceVariant = Color(0xFF22302E), onSurfaceVariant = Color(0xFFB8C6C3),
    outline = Color(0xFF33423F), outlineVariant = Color(0xFF3E4E4B)
)

// قرمزي: نفس عائلة العثماني الحمرا (عنابي) لكن أعمق وأدفأ — نبيتي وذهبي نحاسي،
// والأساسي القديم «عثماني» بيفضل زي ما هو.
val CrimsonLightScheme = lightColorScheme(
    primary = Color(0xFF8E1B2C), onPrimary = Color.White,
    primaryContainer = Color(0xFFFADCE0), onPrimaryContainer = Color(0xFF40060F),
    secondary = Color(0xFFC98A2E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBEBC6), onSecondaryContainer = Color(0xFF3D2A00),
    tertiary = Color(0xFF3D7A74), onTertiary = Color.White,
    background = Color(0xFFFDF4EF), onBackground = Color(0xFF2A1A1C),
    surface = Color(0xFFFFFBF7), onSurface = Color(0xFF2A1A1C),
    surfaceVariant = Color(0xFFF2E2D8), onSurfaceVariant = Color(0xFF5C433D),
    outline = Color(0xFFDDBEA8), outlineVariant = Color(0xFFEBD3C4)
)
val CrimsonDarkScheme = darkColorScheme(
    primary = Color(0xFFF08A96), onPrimary = Color(0xFF4E0A14),
    primaryContainer = Color(0xFF76121F), onPrimaryContainer = Color(0xFFFBD9DD),
    secondary = Color(0xFFE8C069), onSecondary = Color(0xFF3D2A00),
    secondaryContainer = Color(0xFF5C4200), onSecondaryContainer = Color(0xFFFFE39B),
    tertiary = Color(0xFF8ED2CB), onTertiary = Color(0xFF003733),
    background = Color(0xFF150D0F), onBackground = Color(0xFFF3E4E1),
    surface = Color(0xFF1F1417), onSurface = Color(0xFFF3E4E1),
    surfaceVariant = Color(0xFF33231F), onSurfaceVariant = Color(0xFFD8BDB0),
    outline = Color(0xFF5A3E38), outlineVariant = Color(0xFF6E4E47)
)

// أنا مسلم ومسلمونا: أخضر زمردي داكن هادئ مع ذهبي دافئ مضيء وخلفيات لؤلؤية/ليلية فخمة
val MuslimunaLightScheme = lightColorScheme(
    primary = Color(0xFF0B564D), onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EDE8), onPrimaryContainer = Color(0xFF052E29),
    secondary = Color(0xFFC89B3C), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFAF0D7), onSecondaryContainer = Color(0xFF3E2C00),
    tertiary = Color(0xFF1A7B6F), onTertiary = Color.White,
    background = Color(0xFFF3F7F5), onBackground = Color(0xFF102422),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF102422),
    surfaceVariant = Color(0xFFE4EEEC), onSurfaceVariant = Color(0xFF47605C),
    outline = Color(0xFFCEE0DC), outlineVariant = Color(0xFFE0ECE9)
)
val MuslimunaDarkScheme = darkColorScheme(
    primary = Color(0xFF56C7B3), onPrimary = Color(0xFF03302A),
    primaryContainer = Color(0xFF0E4D45), onPrimaryContainer = Color(0xFFD1F2EC),
    secondary = Color(0xFFE8C670), onSecondary = Color(0xFF3C2B00),
    secondaryContainer = Color(0xFF5A430C), onSecondaryContainer = Color(0xFFFFEBB0),
    tertiary = Color(0xFF7DD8C8), onTertiary = Color(0xFF003831),
    background = Color(0xFF071614), onBackground = Color(0xFFE8F3F0),
    surface = Color(0xFF0E2421), onSurface = Color(0xFFE8F3F0),
    surfaceVariant = Color(0xFF15332E), onSurfaceVariant = Color(0xFFA7C4BE),
    outline = Color(0xFF244A43), outlineVariant = Color(0xFF1B3A34)
)

// ترتيلي الأصلي: زمردي عميق هادئ + ذهبي عتيق دافئ + كريمي ناعم (فاتح) / ليلي زمردي عميق (داكن)
val TarteelyLightScheme = lightColorScheme(
    primary = Color(0xFF0B5B45), onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EDE4), onPrimaryContainer = Color(0xFF042B20),
    secondary = Color(0xFFC79A3B), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF9EED3), onSecondaryContainer = Color(0xFF3E2C00),
    tertiary = Color(0xFF1E7A61), onTertiary = Color.White,
    background = Color(0xFFF8F4EC), onBackground = Color(0xFF13241E),
    surface = Color(0xFFFFFDF9), onSurface = Color(0xFF13241E),
    surfaceVariant = Color(0xFFEDE6D8), onSurfaceVariant = Color(0xFF4B6057),
    outline = Color(0xFFD4C9B3), outlineVariant = Color(0xFFE5DCC9)
)
val TarteelyDarkScheme = darkColorScheme(
    primary = Color(0xFF5ACDA7), onPrimary = Color(0xFF023426),
    primaryContainer = Color(0xFF0D4E3B), onPrimaryContainer = Color(0xFFD1F3E6),
    secondary = Color(0xFFE6C26E), onSecondary = Color(0xFF3B2900),
    secondaryContainer = Color(0xFF5A420C), onSecondaryContainer = Color(0xFFFFECBB),
    tertiary = Color(0xFF7FDAC0), onTertiary = Color(0xFF003628),
    background = Color(0xFF0A1A15), onBackground = Color(0xFFEAF2EE),
    surface = Color(0xFF112620), onSurface = Color(0xFFEAF2EE),
    surfaceVariant = Color(0xFF1A362D), onSurfaceVariant = Color(0xFFAEC7BE),
    outline = Color(0xFF2B4D42), outlineVariant = Color(0xFF1F3B32)
)

const val THEME_TARTEELY = "tarteely"
const val THEME_MUSLIMUNA = "muslimuna"
const val THEME_CREAM = "cream"

const val THEME_EMERALD = "emerald"
const val THEME_GREEN = "green"
const val THEME_OTTOMAN = "ottoman"
const val THEME_CRIMSON = "crimson"

val AppThemes: List<AppThemeSpec> = listOf(
    AppThemeSpec(THEME_TARTEELY, "ترتيلي الأصلي (زمردي وذهبي)", TarteelyLightScheme, TarteelyDarkScheme),
    AppThemeSpec(THEME_MUSLIMUNA, "أنا مسلم ومسلمونا", MuslimunaLightScheme, MuslimunaDarkScheme),
    AppThemeSpec(THEME_EMERALD, "الزمردي (السابق)", LightIslamicColorScheme, DarkIslamicColorScheme),
    AppThemeSpec(THEME_GREEN, "أخضر إسلامي", GreenLightScheme, GreenDarkScheme),
    AppThemeSpec(THEME_OTTOMAN, "عثماني", OttomanLightScheme, OttomanDarkScheme, ornate = true),
    AppThemeSpec(THEME_CRIMSON, "قرمزي", CrimsonLightScheme, CrimsonDarkScheme, ornate = true),
    AppThemeSpec(THEME_CREAM, "فاتح عصري", CreamLightScheme, CreamDarkScheme)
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
    themeId: String = THEME_TARTEELY,
    /** الخط اللي المستخدم اختاره من شاشة الخطوط (null = خط النظام) */
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    /** معامل تكبير/تصغير خط الواجهة من مركز التخصيص */
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val spec = themeSpec(themeId)
    val colorScheme = if (darkTheme) spec.dark else spec.light
    when (spec.id) {
        THEME_TARTEELY -> if (darkTheme) Brand.set(Color(0xFF0E684E), Color(0xFF1E8769), Color(0xFF073A2B), Color(0xFFE6C26E))
                          else Brand.set(Color(0xFF0B5B45), Color(0xFF17785D), Color(0xFF073B2C), Color(0xFFC79A3B))
        THEME_MUSLIMUNA -> if (darkTheme) Brand.set(Color(0xFF0E685D), Color(0xFF1E867A), Color(0xFF073A34), Color(0xFFE8C670))
                           else Brand.set(Color(0xFF0B564D), Color(0xFF147569), Color(0xFF073A34), Color(0xFFC89B3C))
        THEME_OTTOMAN -> if (darkTheme) Brand.set(Color(0xFF9B2F3E), Color(0xFFB4455A), Color(0xFF5A1420))
                         else Brand.set(Color(0xFF7A1F2B), Color(0xFF9B2F3E), Color(0xFF4A0F1A))
        // البراند هو اللي بيرسم كارت المواقيت (تدرّج EmeraldDark→Primary→Light)،
        // فلازم يفضل كله في عائلة النبيتي — الذهبي لمسة في مكانه مش لون كارت
        THEME_CRIMSON -> if (darkTheme) Brand.set(Color(0xFFB03345), Color(0xFFC74758), Color(0xFF5A0E18))
                         else Brand.set(Color(0xFF8E1B2C), Color(0xFFA82437), Color(0xFF4A0A12))
        THEME_GREEN -> if (darkTheme) Brand.set(Color(0xFF1B8A3A), Color(0xFF2FA24F), Color(0xFF0F5326))
                       else Brand.set(Color(0xFF1B8A3A), Color(0xFF2FA24F), Color(0xFF0F5326))
        THEME_CREAM -> if (darkTheme) Brand.set(Color(0xFF7FC9C2), Color(0xFF9FD8D1), Color(0xFF235955), Color(0xFF9FD8D1))
                       else Brand.set(CreamTeal, Color(0xFF3E8E86), CreamTealDark, Color(0xFF2F7C76))
        else -> Brand.set(EmeraldPrimaryBase, EmeraldLightBase, EmeraldDarkBase)
    }
    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.ui.unit.Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScale).coerceIn(0.75f, 1.75f)
    )
    androidx.compose.runtime.CompositionLocalProvider(
        LocalAppTheme provides spec,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity
    ) {
        val baseTypography = if (spec.ornate) OttomanTypography else Typography
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (fontFamily != null) baseTypography.withFontFamily(fontFamily) else baseTypography,
            content = content
        )
    }
}
