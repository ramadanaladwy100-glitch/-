package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// Islamic Emerald & Gold Palette
val EmeraldPrimaryBase = Color(0xFF0C4E3B)
val EmeraldLightBase = Color(0xFF156D53)
val EmeraldDarkBase = Color(0xFF083327)
val EmeraldContainer = Color(0xFFD4ECD5)
val OnEmeraldContainer = Color(0xFF03261C)

val GoldAccentBase = Color(0xFFC9972C)
val GoldAccent: Color get() = Brand.gold
val GoldLight = Color(0xFFF5E4B0)
val GoldDark = Color(0xFFA07218)
val GoldContainer = Color(0xFFFDF4DC)
val OnGoldContainer = Color(0xFF422E00)

val ParchmentBg = Color(0xFFFBF8F1)
val ParchmentSurface = Color(0xFFF4EEDF)
val ParchmentSurfaceVariant = Color(0xFFECE4D0)
val ParchmentBorder = Color(0xFFDCD2BD)

val TextPrimaryDark = Color(0xFF1A2621)
val TextSecondaryDark = Color(0xFF4A5C54)
val TextTertiaryDark = Color(0xFF748880)

// Night mode palette
val NightBg = Color(0xFF0E1613)
val NightSurface = Color(0xFF15221D)
val NightSurfaceVariant = Color(0xFF1F2F29)
val NightBorder = Color(0xFF2C4239)
val NightTextPrimary = Color(0xFFE8EFEA)
val NightTextSecondary = Color(0xFFA8BBB2)

// Sepia Reading Palette
val SepiaBg = Color(0xFFF5ECE0)
val SepiaSurface = Color(0xFFEBDDCB)
val SepiaText = Color(0xFF382A1D)

// Brand colours that follow the chosen theme (default emerald = the Base values, unchanged)
object Brand {
    var primary by androidx.compose.runtime.mutableStateOf(EmeraldPrimaryBase)
    var light by androidx.compose.runtime.mutableStateOf(EmeraldLightBase)
    var dark by androidx.compose.runtime.mutableStateOf(EmeraldDarkBase)
    /** لون اللمسات الذهبية — بيتبع الثيم عشان التصميم الفاتح يبقى تركواز بالكامل */
    var gold by androidx.compose.runtime.mutableStateOf(GoldAccentBase)
    fun set(p: Color, l: Color, d: Color, g: Color = GoldAccentBase) {
        if (primary != p) primary = p
        if (light != l) light = l
        if (dark != d) dark = d
        if (gold != g) gold = g
    }
}
val EmeraldPrimary: Color get() = Brand.primary
val EmeraldLight: Color get() = Brand.light
val EmeraldDark: Color get() = Brand.dark
