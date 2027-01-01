package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * إعدادات مستقلة لكل ويدجت على حدة (بـ appWidgetId) + قالب افتراضي لكل نوع.
 * جميع البيانات محفوظة محليًا وتعمل دون إنترنت أو حساب.
 */
data class WidgetConfig(
    val colorTheme: String = WidgetConfigStore.THEME_EMERALD,
    val backgroundId: String = WidgetConfigStore.BG_ARCH_EMERALD,
    val clockStyle: String = WidgetConfigStore.CLOCK_BOTH,
    val use24Hour: Boolean = false,
    val showDate: Boolean = true,
    val showVerse: Boolean = true,
    val designVariant: Int = 0,
    val arabicNumerals: Boolean = true,
    val showMinuteTicks: Boolean = true,
    val showSecondHand: Boolean = true,
    val analogDialStyle: String = WidgetConfigStore.DIAL_ROYAL,
    val customNumeralColor: Int = 0,
    val customHandColor: Int = 0,
    val customBgColor: Int = 0,
    val transparentBg: Boolean = false,
    val designId: String = WidgetDesigns.ID_ROYAL
)

data class WidgetColorSpec(
    val id: String,
    val title: String,
    val bgTop: Int,
    val bgBottom: Int,
    val cardColor: Int,
    val cardNextBg: Int,
    val accent: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val border: Int,
    val isLight: Boolean = false
)

data class WidgetBgSpec(
    val id: String,
    val title: String,
    val drawableRes: Int?,
    val scrimAlpha: Int
)

data class VerifiedVerse(
    val text: String,
    val surahName: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int
) {
    val ref: String get() = "سورة $surahName • آية $ayahNumber"
}

data class VerifiedZikr(
    val group: String,
    val text: String,
    val targetCount: Int,
    val source: String
)

object WidgetConfigStore {
    private const val PREFS = "tarteeli_widget_configs"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Color theme IDs
    const val THEME_EMERALD = "emerald"
    const val THEME_CRIMSON = "crimson"
    const val THEME_MIDNIGHT = "midnight"
    const val THEME_IVORY = "ivory"
    const val THEME_GOLD_NOIR = "gold_noir"
    const val THEME_AUTO = "auto"

    // Background IDs (strictly architecture/geometric/no animate beings)
    const val BG_ARCH_EMERALD = "arch_emerald"
    const val BG_ARCH_CRIMSON = "arch_crimson"
    const val BG_MADINAH = "madinah_night"
    const val BG_KAABA = "kaaba"
    const val BG_LANTERNS = "lanterns"
    const val BG_BLUE_MIHRAB = "blue_mihrab"
    const val BG_GRADIENT = "gradient_only"

    // Clock styles
    const val CLOCK_DIGITAL = "digital"
    const val CLOCK_ANALOG = "analog"
    const val CLOCK_BOTH = "both"

    // Design variants
    val DESIGN_TITLES = listOf("ملكي مذهّب", "عصري هادئ", "معماري إسلامي")

    // Analog clock dial styles
    const val DIAL_ROYAL = "royal"
    const val DIAL_IVORY = "ivory"
    const val DIAL_SAPPHIRE = "sapphire"
    const val DIAL_GOLD_NOIR = "gold_noir"
    const val DIAL_TRANSPARENT = "transparent"

    val ANALOG_DIAL_STYLES = listOf(
        DIAL_ROYAL to "ملكي زمردي",
        DIAL_IVORY to "عاجي كلاسيكي",
        DIAL_SAPPHIRE to "ياقوت ليلي",
        DIAL_GOLD_NOIR to "أسود مذهّب",
        DIAL_TRANSPARENT to "شفاف للخلفية"
    )

    /** لوحة ألوان سريعة لتخصيص أرقام وعقارب وخلفية ساعة العقارب (0 = افتراضي حسب السمة). */
    val CUSTOM_NUMERAL_COLORS = listOf(
        0 to "تلقائي",
        Color.parseColor("#F0C85C") to "ذهبي",
        Color.parseColor("#FFFFFF") to "أبيض",
        Color.parseColor("#0B5D4B") to "زمردي",
        Color.parseColor("#1A2624") to "داكن",
        Color.parseColor("#7DD3FC") to "سماوي"
    )

    val CUSTOM_HAND_COLORS = listOf(
        0 to "تلقائي",
        Color.parseColor("#F0C85C") to "ذهبي",
        Color.parseColor("#FFFDF5") to "عاجي",
        Color.parseColor("#10B981") to "زمردي",
        Color.parseColor("#E11D48") to "قرمزي",
        Color.parseColor("#38BDF8") to "أزرق"
    )

    val CUSTOM_BG_COLORS = listOf(
        0 to "تلقائي",
        Color.parseColor("#06382C") to "زمردي",
        Color.parseColor("#0D1B2A") to "ليلي",
        Color.parseColor("#141210") to "فحمي",
        Color.parseColor("#F7F1E3") to "عاجي",
        Color.parseColor("#3E0B16") to "قرمزي"
    )

    // Widget type template keys
    const val TYPE_PRAYER_SMALL = "prayer_small"
    const val TYPE_PRAYER_MEDIUM = "prayer_medium"
    const val TYPE_PRAYER_LARGE = "prayer_large"
    const val TYPE_AYAH = "ayah"
    const val TYPE_AZKAR = "azkar"
    const val TYPE_KHATMA = "khatma"
    const val TYPE_DIGITAL_CLOCK = "digital_clock"

    val COLOR_SPECS = listOf(
        WidgetColorSpec(
            id = THEME_EMERALD,
            title = "زمردي",
            bgTop = Color.parseColor("#0B5D4B"),
            bgBottom = Color.parseColor("#042820"),
            cardColor = Color.parseColor("#6606382C"),
            cardNextBg = Color.parseColor("#CC146652"),
            accent = Color.parseColor("#F0C85C"),
            textPrimary = Color.parseColor("#FFFDF5"),
            textSecondary = Color.parseColor("#D8E6DC"),
            border = Color.parseColor("#99E8B93C")
        ),
        WidgetColorSpec(
            id = THEME_CRIMSON,
            title = "قرمزي",
            bgTop = Color.parseColor("#6E1726"),
            bgBottom = Color.parseColor("#2A0810"),
            cardColor = Color.parseColor("#663E0B16"),
            cardNextBg = Color.parseColor("#CC7E1B2E"),
            accent = Color.parseColor("#F0CA73"),
            textPrimary = Color.parseColor("#FFF8EE"),
            textSecondary = Color.parseColor("#EAD7CC"),
            border = Color.parseColor("#99E8C069")
        ),
        WidgetColorSpec(
            id = THEME_MIDNIGHT,
            title = "ليلي",
            bgTop = Color.parseColor("#132A43"),
            bgBottom = Color.parseColor("#07111C"),
            cardColor = Color.parseColor("#660B1D31"),
            cardNextBg = Color.parseColor("#CC1D4168"),
            accent = Color.parseColor("#E8C468"),
            textPrimary = Color.parseColor("#F4F8FC"),
            textSecondary = Color.parseColor("#B9C9DA"),
            border = Color.parseColor("#88E8C468")
        ),
        WidgetColorSpec(
            id = THEME_IVORY,
            title = "عاجي",
            bgTop = Color.parseColor("#FCF8F0"),
            bgBottom = Color.parseColor("#ECE3D1"),
            cardColor = Color.parseColor("#B3FFFFFF"),
            cardNextBg = Color.parseColor("#E6F4E7C3"),
            accent = Color.parseColor("#145C50"),
            textPrimary = Color.parseColor("#1A2624"),
            textSecondary = Color.parseColor("#536460"),
            border = Color.parseColor("#88B88E34"),
            isLight = true
        ),
        WidgetColorSpec(
            id = THEME_GOLD_NOIR,
            title = "ذهبي داكن",
            bgTop = Color.parseColor("#1D1A15"),
            bgBottom = Color.parseColor("#0C0B09"),
            cardColor = Color.parseColor("#77181511"),
            cardNextBg = Color.parseColor("#CC342B1A"),
            accent = Color.parseColor("#F2CD6E"),
            textPrimary = Color.parseColor("#FAF4E4"),
            textSecondary = Color.parseColor("#C9BEA3"),
            border = Color.parseColor("#AAF2CD6E")
        ),
        WidgetColorSpec(
            id = THEME_AUTO,
            title = "تلقائي",
            bgTop = Color.parseColor("#0B5D4B"),
            bgBottom = Color.parseColor("#042820"),
            cardColor = Color.parseColor("#6606382C"),
            cardNextBg = Color.parseColor("#CC146652"),
            accent = Color.parseColor("#F0C85C"),
            textPrimary = Color.parseColor("#FFFDF5"),
            textSecondary = Color.parseColor("#D8E6DC"),
            border = Color.parseColor("#99E8B93C")
        )
    )

    val BACKGROUNDS = listOf(
        WidgetBgSpec(BG_ARCH_EMERALD, "المسجد الزمردي", R.drawable.tarteeli_clock_bg, 0),
        WidgetBgSpec(BG_ARCH_CRIMSON, "المسجد القرمزي", R.drawable.tarteeli_clock_bg_crimson, 0),
        WidgetBgSpec(BG_MADINAH, "المسجد النبوي", R.drawable.bg_madinah, 130),
        WidgetBgSpec(BG_KAABA, "المسجد الحرام", R.drawable.bg_kaaba, 140),
        WidgetBgSpec(BG_LANTERNS, "فوانيس إسلامية", R.drawable.bg_lanterns, 120),
        WidgetBgSpec(BG_BLUE_MIHRAB, "محراب أزرق", R.drawable.tv_mosque_bg, 145),
        WidgetBgSpec(BG_GRADIENT, "متدرج هادئ", null, 0)
    )

    fun resolveColor(context: Context, themeId: String): WidgetColorSpec {
        val effective = if (themeId == THEME_AUTO) {
            val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            if (night) THEME_EMERALD else THEME_IVORY
        } else themeId
        return COLOR_SPECS.firstOrNull { it.id == effective } ?: COLOR_SPECS.first()
    }

    fun resolveBg(bgId: String): WidgetBgSpec =
        BACKGROUNDS.firstOrNull { it.id == bgId } ?: BACKGROUNDS.first()

    /** يعيد لوحة الألوان الفعلية للتصميم المختار من مكتبة التصميمات الـ 14. */
    fun resolveDesignColor(context: Context, cfg: WidgetConfig): WidgetColorSpec {
        val design = WidgetDesigns.byId(cfg.designId)
        return WidgetDesigns.toColorSpec(design)
    }

    /** يعيد إعدادات جديدة عند تطبيق تصميم مع الحفاظ على جميع تفضيلات المستخدم الأخرى. */
    fun applyDesignPreservingSettings(cfg: WidgetConfig, designId: String): WidgetConfig {
        val d = WidgetDesigns.byId(designId)
        return cfg.copy(designId = d.id)
    }

    /** يقرأ إعدادات ويدجت معيّنة بـ [appWidgetId]، أو يرجّع القالب الافتراضي لنوعها. */
    fun load(context: Context, appWidgetId: Int, typeKey: String): WidgetConfig {
        val pr = p(context)
        val hasInstance = appWidgetId > 0 && pr.contains("cfg_${appWidgetId}_theme")
        val prefix = if (hasInstance) "cfg_${appWidgetId}_" else "tpl_${typeKey}_"
        val defTheme = when (typeKey) {
            TYPE_DIGITAL_CLOCK -> THEME_EMERALD
            else -> DashboardPrefs.widgetTheme.value.takeIf { it in listOf(THEME_EMERALD, THEME_CRIMSON) }
                ?: THEME_EMERALD
        }
        val defBg = when (typeKey) {
            TYPE_PRAYER_LARGE -> if (defTheme == THEME_CRIMSON) BG_ARCH_CRIMSON else BG_ARCH_EMERALD
            TYPE_AYAH, TYPE_AZKAR -> BG_LANTERNS
            TYPE_KHATMA -> BG_MADINAH
            TYPE_DIGITAL_CLOCK -> BG_MADINAH
            else -> if (defTheme == THEME_CRIMSON) BG_ARCH_CRIMSON else BG_LANTERNS
        }
        return WidgetConfig(
            colorTheme = pr.getString("${prefix}theme", defTheme) ?: defTheme,
            backgroundId = pr.getString("${prefix}bg", defBg) ?: defBg,
            clockStyle = pr.getString("${prefix}clock", CLOCK_BOTH) ?: CLOCK_BOTH,
            use24Hour = pr.getBoolean("${prefix}24h", false),
            showDate = pr.getBoolean("${prefix}date", true),
            showVerse = pr.getBoolean("${prefix}verse", true),
            designVariant = pr.getInt("${prefix}variant", 0).coerceIn(0, 2),
            arabicNumerals = pr.getBoolean("${prefix}ar_num", true),
            showMinuteTicks = pr.getBoolean("${prefix}min_ticks", true),
            showSecondHand = pr.getBoolean("${prefix}sec_hand", true),
            analogDialStyle = pr.getString("${prefix}dial", DIAL_ROYAL) ?: DIAL_ROYAL,
            customNumeralColor = pr.getInt("${prefix}num_color", 0),
            customHandColor = pr.getInt("${prefix}hand_color", 0),
            customBgColor = pr.getInt("${prefix}bg_color", 0),
            transparentBg = pr.getBoolean("${prefix}trans_bg", false),
            designId = pr.getString("${prefix}design_id", WidgetDesigns.ID_ROYAL) ?: WidgetDesigns.ID_ROYAL
        )
    }

    fun saveForWidget(context: Context, appWidgetId: Int, typeKey: String, cfg: WidgetConfig) {
        val ed = p(context).edit()
        if (appWidgetId > 0) writePrefix(ed, "cfg_${appWidgetId}_", cfg)
        writePrefix(ed, "tpl_${typeKey}_", cfg)
        ed.apply()
    }

    fun saveTemplate(context: Context, typeKey: String, cfg: WidgetConfig) {
        val ed = p(context).edit()
        writePrefix(ed, "tpl_${typeKey}_", cfg)
        ed.apply()
    }

    fun deleteForWidget(context: Context, appWidgetId: Int) {
        val prefix = "cfg_${appWidgetId}_"
        p(context).edit()
            .remove("${prefix}theme")
            .remove("${prefix}bg")
            .remove("${prefix}clock")
            .remove("${prefix}24h")
            .remove("${prefix}date")
            .remove("${prefix}verse")
            .remove("${prefix}variant")
            .remove("${prefix}ar_num")
            .remove("${prefix}min_ticks")
            .remove("${prefix}sec_hand")
            .remove("${prefix}dial")
            .remove("${prefix}num_color")
            .remove("${prefix}hand_color")
            .remove("${prefix}bg_color")
            .remove("${prefix}trans_bg")
            .remove("${prefix}design_id")
            .remove("az_idx_$appWidgetId")
            .remove("az_cnt_$appWidgetId")
            .remove("ay_idx_$appWidgetId")
            .apply()
    }

    private fun writePrefix(ed: android.content.SharedPreferences.Editor, prefix: String, cfg: WidgetConfig) {
        ed.putString("${prefix}theme", cfg.colorTheme)
        ed.putString("${prefix}bg", cfg.backgroundId)
        ed.putString("${prefix}clock", cfg.clockStyle)
        ed.putBoolean("${prefix}24h", cfg.use24Hour)
        ed.putBoolean("${prefix}date", cfg.showDate)
        ed.putBoolean("${prefix}verse", cfg.showVerse)
        ed.putInt("${prefix}variant", cfg.designVariant)
        ed.putBoolean("${prefix}ar_num", cfg.arabicNumerals)
        ed.putBoolean("${prefix}min_ticks", cfg.showMinuteTicks)
        ed.putBoolean("${prefix}sec_hand", cfg.showSecondHand)
        ed.putString("${prefix}dial", cfg.analogDialStyle)
        ed.putInt("${prefix}num_color", cfg.customNumeralColor)
        ed.putInt("${prefix}hand_color", cfg.customHandColor)
        ed.putInt("${prefix}bg_color", cfg.customBgColor)
        ed.putBoolean("${prefix}trans_bg", cfg.transparentBg)
        ed.putString("${prefix}design_id", cfg.designId)
    }

    // ---- Per-widget interactive states (Azkar counter & Ayah index) ----
    fun ayahIndex(context: Context, appWidgetId: Int): Int =
        p(context).getInt("ay_idx_$appWidgetId", Calendar.getInstance().get(Calendar.DAY_OF_YEAR))

    fun nextAyah(context: Context, appWidgetId: Int) {
        val next = (ayahIndex(context, appWidgetId) + 1).mod(VERIFIED_VERSES.size)
        p(context).edit().putInt("ay_idx_$appWidgetId", next).apply()
    }

    fun azkarState(context: Context, appWidgetId: Int): Pair<Int, Int> {
        val pr = p(context)
        val idx = pr.getInt("az_idx_$appWidgetId", Calendar.getInstance().get(Calendar.DAY_OF_YEAR))
        val cnt = pr.getInt("az_cnt_$appWidgetId", 0)
        return idx to cnt
    }

    fun setAzkarState(context: Context, appWidgetId: Int, index: Int, count: Int) {
        p(context).edit()
            .putInt("az_idx_$appWidgetId", index)
            .putInt("az_cnt_$appWidgetId", count)
            .apply()
    }

    // ---- Real-time Islamic dates (always honors hijri_adjust) ----
    fun hijriAdjust(context: Context): Int = try {
        context.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE).getInt("hijri_adjust", 0)
    } catch (_: Throwable) { 0 }

    fun hijriString(context: Context, short: Boolean = false): String = try {
        val adjust = hijriAdjust(context)
        val cal = android.icu.util.IslamicCalendar().apply {
            calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            add(android.icu.util.Calendar.DAY_OF_MONTH, adjust)
        }
        val d = cal.get(android.icu.util.Calendar.DAY_OF_MONTH)
        val m = HijriUtils.MONTHS_AR[cal.get(android.icu.util.Calendar.MONTH)]
        val y = cal.get(android.icu.util.Calendar.YEAR)
        if (short) "$d $m" else "$d $m $y هـ"
    } catch (_: Throwable) { "" }

    fun weekdayArabic(): String = try {
        SimpleDateFormat("EEEE", Locale.forLanguageTag("ar")).format(Calendar.getInstance().time)
    } catch (_: Throwable) { "" }

    fun gregorianArabic(withWeekday: Boolean = true): String = try {
        val pat = if (withWeekday) "EEEE d MMMM yyyy" else "d MMMM yyyy"
        SimpleDateFormat(pat, Locale.forLanguageTag("ar")).format(Calendar.getInstance().time)
    } catch (_: Throwable) { "" }

    fun formatPrayerTime(hour24: Int, minute: Int, use24Hour: Boolean): String = if (use24Hour) {
        String.format(Locale.ROOT, "%02d:%02d", hour24, minute)
    } else {
        val h12 = ((hour24 + 11) % 12) + 1
        String.format(Locale.ROOT, "%d:%02d %s", h12, minute, if (hour24 < 12) "ص" else "م")
    }

    /** يعيد قائمة الصلوات الخمس الحقيقية المحفوظة من نظام المواقيت (بدون بيانات وهمية). */
    fun fivePrayers(context: Context): List<Triple<String, Int, Int>> {
        val wanted = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
        val all = MoreStore.loadPrayerTimes(context)
        return wanted.mapNotNull { w -> all.firstOrNull { it.first == w } }
    }

    /** يرجع (فهرس الصلاة القادمة، الميلي ثانية حتى وقتها، الدقائق المتبقية) */
    fun nextPrayerDetails(times: List<Triple<String, Int, Int>>): Triple<Int, Long, Int>? {
        if (times.isEmpty()) return null
        val now = Calendar.getInstance()
        val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val idx = times.indexOfFirst { it.second * 60 + it.third > nowMin }.let { if (it < 0) 0 else it }
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, times[idx].second)
            set(Calendar.MINUTE, times[idx].third)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        val diffMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(1000L)
        val diffMin = ((diffMs + 59_999L) / 60_000L).toInt()
        return Triple(idx, target.timeInMillis, diffMin)
    }

    // ---- Khatma & Last-Read Snapshot Helpers (synced from MainActivity & QuranScreen) ----
    fun saveLastReadSnapshot(context: Context, page: Int, surahName: String) {
        p(context).edit()
            .putInt("last_read_page", page.coerceIn(1, 604))
            .putString("last_read_surah", surahName)
            .apply()
    }

    fun lastReadPage(context: Context): Int {
        val fromCfg = p(context).getInt("last_read_page", 0)
        if (fromCfg in 1..604) return fromCfg
        return context.getSharedPreferences("tarteeli_mushaf", Context.MODE_PRIVATE)
            .getInt("last_page", 1).coerceIn(1, 604)
    }

    fun lastReadSurah(context: Context): String =
        p(context).getString("last_read_surah", null)?.takeIf { it.isNotBlank() } ?: "الفاتحة"

    fun saveKhatmaDetails(
        context: Context,
        pagesToday: Int,
        pagesRead: Int,
        totalPages: Int,
        daysLeft: Int,
        percent: Int,
        rangeText: String
    ) {
        p(context).edit()
            .putInt("kh_pages_today", pagesToday)
            .putInt("kh_pages_read", pagesRead)
            .putInt("kh_total_pages", totalPages)
            .putInt("kh_days_left", daysLeft)
            .putInt("kh_percent", percent)
            .putString("kh_range", rangeText)
            .apply()
    }

    data class KhatmaSnapshot(
        val pagesToday: Int,
        val pagesRead: Int,
        val totalPages: Int,
        val daysLeft: Int,
        val percent: Int,
        val rangeText: String
    )

    fun loadKhatmaDetails(context: Context): KhatmaSnapshot {
        val pr = p(context)
        return KhatmaSnapshot(
            pagesToday = pr.getInt("kh_pages_today", 0),
            pagesRead = pr.getInt("kh_pages_read", 0),
            totalPages = pr.getInt("kh_total_pages", 604),
            daysLeft = pr.getInt("kh_days_left", 0),
            percent = pr.getInt("kh_percent", MoreStore.khatmaPercent(context)),
            rangeText = pr.getString("kh_range", "") ?: ""
        )
    }

    // ---- Deep Link PendingIntents ----
    fun openClockPi(context: Context, reqCode: Int): PendingIntent =
        launchPi(context, reqCode) { putExtra("open_more", "CLOCK") }

    fun openAdhanPi(context: Context, reqCode: Int): PendingIntent =
        launchPi(context, reqCode) { putExtra("open_tab", "ADHAN") }

    fun openAzkarPi(context: Context, reqCode: Int): PendingIntent =
        launchPi(context, reqCode) { putExtra("open_tab", "AZKAR") }

    fun openWirdPi(context: Context, reqCode: Int): PendingIntent =
        launchPi(context, reqCode) { putExtra("open_more", "WIRD") }

    fun openQuranPagePi(context: Context, reqCode: Int, page: Int): PendingIntent =
        launchPi(context, reqCode) { putExtra("open_quran_page", page.coerceIn(1, 604)) }

    private fun launchPi(context: Context, reqCode: Int, extra: Intent.() -> Unit): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            extra()
        }
        return PendingIntent.getActivity(context, reqCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** يحصل على قائمة جميع الويدجت المضافة حاليًا على الشاشة الرئيسية */
    fun activeWidgets(context: Context): List<Triple<Int, String, String>> {
        val mgr = AppWidgetManager.getInstance(context)
        val mapping = listOf(
            Triple(PrayerClockSmallWidgetProvider::class.java, TYPE_PRAYER_SMALL, "ساعة الصلاة (صغيرة)"),
            Triple(PrayerClockMediumWidgetProvider::class.java, TYPE_PRAYER_MEDIUM, "ساعة الصلاة (متوسطة)"),
            Triple(PrayerClockLargeWidgetProvider::class.java, TYPE_PRAYER_LARGE, "ساعة الصلاة (كبيرة فاخرة)"),
            Triple(AyahWidgetProvider::class.java, TYPE_AYAH, "آية اليوم"),
            Triple(AzkarWidgetProvider::class.java, TYPE_AZKAR, "الأذكار اليومية"),
            Triple(KhatmaWidgetProvider::class.java, TYPE_KHATMA, "ورد القرآن والختمة"),
            Triple(DigitalClockWidgetProvider::class.java, TYPE_DIGITAL_CLOCK, "الساعة والتاريخ الإسلامي")
        )
        val out = ArrayList<Triple<Int, String, String>>()
        for ((cls, type, label) in mapping) {
            try {
                mgr.getAppWidgetIds(ComponentName(context, cls)).forEach { id ->
                    out.add(Triple(id, type, label))
                }
            } catch (_: Throwable) {}
        }
        return out
    }

    fun refreshType(context: Context, typeKey: String) {
        when (typeKey) {
            TYPE_PRAYER_SMALL -> PrayerClockSmallWidgetProvider.refresh(context)
            TYPE_PRAYER_MEDIUM -> PrayerClockMediumWidgetProvider.refresh(context)
            TYPE_PRAYER_LARGE -> PrayerClockLargeWidgetProvider.refresh(context)
            TYPE_AYAH -> AyahWidgetProvider.refresh(context)
            TYPE_AZKAR -> AzkarWidgetProvider.refresh(context)
            TYPE_KHATMA -> KhatmaWidgetProvider.refresh(context)
            TYPE_DIGITAL_CLOCK -> DigitalClockWidgetProvider.refresh(context)
        }
    }

    fun refreshAll(context: Context) {
        runCatching { PrayerClockSmallWidgetProvider.refresh(context) }
        runCatching { PrayerClockMediumWidgetProvider.refresh(context) }
        runCatching { PrayerClockLargeWidgetProvider.refresh(context) }
        runCatching { PrayerWidgetProvider.refresh(context) }
        runCatching { ClockWidgetProvider.refresh(context) }
        runCatching { TarteeliClockWidgetProvider.refreshAll(context) }
        runCatching { AyahWidgetProvider.refresh(context) }
        runCatching { AzkarWidgetProvider.refresh(context) }
        runCatching { KhatmaWidgetProvider.refresh(context) }
        runCatching { DigitalClockWidgetProvider.refresh(context) }
        runCatching { NextPrayerWidgetProvider.refresh(context) }
        runCatching { SalawatWidgetProvider.refresh(context) }
    }

    // ---- آيات قرآنية موثقة بنصها واسم السورة ورقم الآية ورقم الصفحة (مصحف المدينة) ----
    val VERIFIED_VERSES = listOf(
        VerifiedVerse("إِنَّ مَعَ الْعُسْرِ يُسْرًا", "الشرح", 94, 6, 596),
        VerifiedVerse("أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", "الرعد", 13, 28, 252),
        VerifiedVerse("فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ", "البقرة", 2, 152, 23),
        VerifiedVerse("وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ", "الطلاق", 65, 3, 558),
        VerifiedVerse("وَقُل رَّبِّ زِدْنِي عِلْمًا", "طه", 20, 114, 320),
        VerifiedVerse("إِنَّ اللَّهَ مَعَ الصَّابِرِينَ", "البقرة", 2, 153, 23),
        VerifiedVerse("وَاصْبِرْ فَإِنَّ اللَّهَ لَا يُضِيعُ أَجْرَ الْمُحْسِنِينَ", "هود", 11, 115, 234),
        VerifiedVerse("وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ", "الحديد", 57, 4, 538),
        VerifiedVerse("لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا", "البقرة", 2, 286, 49),
        VerifiedVerse("إِنَّ اللَّهَ يُحِبُّ الْمُتَوَكِّلِينَ", "آل عمران", 3, 159, 71),
        VerifiedVerse("وَمَا تَوْفِيقِي إِلَّا بِاللَّهِ عَلَيْهِ تَوَكَّلْتُ وَإِلَيْهِ أُنِيبُ", "هود", 11, 88, 231),
        VerifiedVerse("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِينَا عَذَابَ النَّارِ", "البقرة", 2, 201, 31),
        VerifiedVerse("إِنَّ اللَّهَ يَأْمُرُ بِالْعَدْلِ وَالْإِحْسَانِ", "النحل", 16, 90, 277),
        VerifiedVerse("وَأَقِمِ الصَّلَاةَ لِذِكْرِي", "طه", 20, 14, 313),
        VerifiedVerse("لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ", "إبراهيم", 14, 7, 256),
        VerifiedVerse("وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا", "الطلاق", 65, 2, 558),
        VerifiedVerse("إِنَّ الصَّلَاةَ تَنْهَىٰ عَنِ الْفَحْشَاءِ وَالْمُنكَرِ", "العنكبوت", 29, 45, 401),
        VerifiedVerse("قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ", "الزمر", 39, 53, 464),
        VerifiedVerse("وَقُل رَّبِّ اغْفِرْ وَارْحَمْ وَأَنتَ خَيْرُ الرَّاحِمِينَ", "المؤمنون", 23, 118, 349),
        VerifiedVerse("إِنَّ اللَّهَ مَعَ الَّذِينَ اتَّقَوا وَّالَّذِينَ هُم مُّحْسِنُونَ", "النحل", 16, 128, 281)
    )

    // ---- أذكار الصباح والمساء اليومية الصحيحة بعدد مرات التكرار ومصدر كل ذكر ----
    val MORNING_AZKAR = listOf(
        VerifiedZikr("أذكار الصباح", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.", 1, "رواه مسلم"),
        VerifiedZikr("أذكار الصباح", "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ وَإِلَيْكَ النُّشُورُ.", 1, "رواه الترمذي"),
        VerifiedZikr("أذكار الصباح", "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.", 3, "رواه أبو داود"),
        VerifiedZikr("أذكار الصباح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.", 3, "رواه مسلم"),
        VerifiedZikr("أذكار الصباح", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", 3, "رواه أبو داود والترمذي"),
        VerifiedZikr("أذكار الصباح", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.", 1, "صحيح الترغيب")
    )

    val EVENING_AZKAR = listOf(
        VerifiedZikr("أذكار المساء", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.", 1, "رواه مسلم"),
        VerifiedZikr("أذكار المساء", "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ وَإِلَيْكَ الْمَصِيرُ.", 1, "رواه الترمذي"),
        VerifiedZikr("أذكار المساء", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.", 3, "رواه مسلم"),
        VerifiedZikr("أذكار المساء", "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.", 7, "سورة التوبة: 129"),
        VerifiedZikr("أذكار المساء", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ.", 1, "رواه أبو داود"),
        VerifiedZikr("أذكار المساء", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", 3, "رواه أبو داود والترمذي")
    )

    val GENERAL_AZKAR = listOf(
        VerifiedZikr("تسبيح وذكر", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ.", 33, "متفق عليه"),
        VerifiedZikr("تسبيح وذكر", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ.", 33, "رواه البخاري"),
        VerifiedZikr("تسبيح وذكر", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.", 10, "متفق عليه"),
        VerifiedZikr("الصلاة على النبي", "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ.", 10, "رواه مسلم")
    )

    fun currentAzkarPool(): List<VerifiedZikr> {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            h in 4..11 -> MORNING_AZKAR + GENERAL_AZKAR
            h in 15..22 -> EVENING_AZKAR + GENERAL_AZKAR
            else -> GENERAL_AZKAR + MORNING_AZKAR
        }
    }
}
