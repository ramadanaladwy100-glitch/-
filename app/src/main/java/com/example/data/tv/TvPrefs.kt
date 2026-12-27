package com.example.data.tv

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/** نمط عرض الآيات في وضع التلفزيون */
enum class TvDisplayMode { SINGLE, MULTI }

/** خلفيات وضع التلفزيون — كلها مرسومة بالكود، مفيش صور ولا ذوات أرواح */
enum class TvBackground(val id: String, val label: String) {
    /** صورة المسجد (أزرق وذهبي) — الخلفية الافتراضية */
    MOSQUE("mosque", "مسجد (أزرق وذهبي)"),
    /** المسجد الحرام — مكة المكرمة */
    KAABA("kaaba", "الحرم المكي"),
    /** المسجد النبوي — المدينة المنورة */
    MADINAH("madinah", "المسجد النبوي"),
    /** فوانيس رمضانية دافئة */
    LANTERNS("lanterns", "فوانيس هادئة"),
    NIGHT_GOLD("night_gold", "كحلي وذهبي"),
    EMERALD("emerald", "أخضر زمردي"),
    ROYAL("royal", "بنفسجي ملكي"),
    SAND("sand", "رملي داكن"),
    BLACK_GOLD("black_gold", "أسود وذهب")
}

/**
 * إعدادات العرض في وضع التلفزيون، محفوظة على الجهاز (بتفضل زي ما هي لما يخرج ويرجع).
 */
data class TvSettings(
    val background: TvBackground = TvBackground.MOSQUE,
    val mode: TvDisplayMode = TvDisplayMode.SINGLE,
    val fontScale: Float = 1f,
    val showClock: Boolean = true,
    val night: Boolean = false,
    val showTranslation: Boolean = false
)

object TvPrefs {
    private const val FILE = "tarteeli_tv_mode"
    private const val K_BG = "background"
    private const val K_MODE = "mode"
    private const val K_FONT = "font_scale"
    private const val K_CLOCK = "show_clock"
    private const val K_NIGHT = "night"
    private const val K_SURAH = "last_surah"
    private const val K_AYAH = "last_ayah"
    private const val K_RECITER = "last_reciter"

    fun load(context: Context): TvSettings {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return TvSettings(
            background = TvBackground.entries.firstOrNull { it.id == p.getString(K_BG, null) } ?: TvBackground.MOSQUE,
            mode = if (p.getString(K_MODE, null) == TvDisplayMode.MULTI.name) TvDisplayMode.MULTI else TvDisplayMode.SINGLE,
            fontScale = p.getFloat(K_FONT, 1f).coerceIn(0.7f, 1.6f),
            showClock = p.getBoolean(K_CLOCK, true),
            night = p.getBoolean(K_NIGHT, false)
        )
    }

    fun save(context: Context, s: TvSettings) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(K_BG, s.background.id)
            .putString(K_MODE, s.mode.name)
            .putFloat(K_FONT, s.fontScale)
            .putBoolean(K_CLOCK, s.showClock)
            .putBoolean(K_NIGHT, s.night)
            .apply()
    }

    /** آخر موضع تلاوة، عشان الوضع يفتح من نفس المكان */
    fun lastPosition(context: Context): Triple<Int, Int, String?> {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return Triple(p.getInt(K_SURAH, 1), p.getInt(K_AYAH, 1), p.getString(K_RECITER, null))
    }

    fun savePosition(context: Context, surah: Int, ayah: Int, reciterId: String?) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putInt(K_SURAH, surah)
            .putInt(K_AYAH, ayah)
            .putString(K_RECITER, reciterId)
            .apply()
    }
}
