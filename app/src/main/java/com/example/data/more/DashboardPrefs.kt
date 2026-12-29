package com.example.data.more

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * تفضيلات مركز تخصيص التطبيق والواجهة الرئيسية والويدجت.
 * تحفظ محليًا بالكامل (بدون حساب وبدون إنترنت).
 */
object DashboardPrefs {
    private const val PREFS = "tarteeli_dashboard"

    const val HOME_TARTEELY = "tarteely"
    const val HOME_MUSLIM = "muslim"
    const val HOME_MODERN = "modern"
    const val HOME_CLASSIC = "classic"

    const val WIDGET_THEME_EMERALD = "emerald"
    const val WIDGET_THEME_DARK = "dark"
    const val WIDGET_THEME_CREAM = "cream"
    const val WIDGET_THEME_CRIMSON = "crimson"

    // معرفات أقسام الصفحة الرئيسية العصرية
    const val SEC_PRAYER_TIMES = "prayer_times"
    const val SEC_QUICK_SHORTCUTS = "quick_shortcuts"
    const val SEC_WIRD_KHATMA = "wird_khatma"
    const val SEC_LAST_READ = "last_read"
    const val SEC_DAILY_VERSE = "daily_verse"
    const val SEC_TODAY_BOARD = "today_board"
    const val SEC_RADIO = "radio"
    const val SEC_HADITH = "hadith"
    const val SEC_DUA = "dua"
    const val SEC_TASBEEH = "tasbeeh"
    const val SEC_RAMADAN = "ramadan"

    val ALL_SECTIONS = listOf(
        SEC_PRAYER_TIMES to "مواقيت الصلاة والصلاة القادمة",
        SEC_QUICK_SHORTCUTS to "الاختصارات السريعة",
        SEC_WIRD_KHATMA to "متابعة الورد والختمة",
        SEC_LAST_READ to "آخر ما تم قراءته والعلامات",
        SEC_DAILY_VERSE to "آية اليوم",
        SEC_TODAY_BOARD to "لوحة اليوم (الأذكار والختمة)",
        SEC_RADIO to "إذاعة القرآن الكريم المباشرة",
        SEC_HADITH to "حديث اليوم ومصدره",
        SEC_DUA to "دعاء اليوم ومصدره",
        SEC_TASBEEH to "السبحة الإلكترونية",
        SEC_RAMADAN to "العد التنازلي لرمضان"
    )

    // معرفات الاختصارات السريعة القابلة لإعادة الترتيب
    const val SC_QURAN = "quran"
    const val SC_AZKAR = "azkar"
    const val SC_QIBLA = "qibla"
    const val SC_TASBEEH = "tasbeeh"
    const val SC_AUDIO = "audio"
    const val SC_HADITH = "hadith"
    const val SC_WIRD = "wird"
    const val SC_SEARCH = "search"
    const val SC_FAVORITES = "favorites"
    const val SC_NOTIFICATIONS = "notifications"
    const val SC_CUSTOMIZE = "customize"
    const val SC_WIDGETS = "widgets"

    val DEFAULT_SHORTCUT_ORDER = listOf(
        SC_QURAN,
        SC_AZKAR,
        SC_QIBLA,
        SC_TASBEEH,
        SC_AUDIO,
        SC_HADITH,
        SC_WIRD,
        SC_SEARCH,
        SC_FAVORITES,
        SC_NOTIFICATIONS,
        SC_CUSTOMIZE,
        SC_WIDGETS
    )

    val SHORTCUT_LABELS = mapOf(
        SC_QURAN to "المصحف",
        SC_AZKAR to "الأذكار",
        SC_QIBLA to "القبلة",
        SC_TASBEEH to "التسبيح",
        SC_AUDIO to "التلاوات",
        SC_HADITH to "الحديث",
        SC_WIRD to "الختمة",
        SC_SEARCH to "البحث",
        SC_FAVORITES to "المفضلة",
        SC_NOTIFICATIONS to "الإشعارات",
        SC_CUSTOMIZE to "التخصيص",
        SC_WIDGETS to "الويدجت"
    )

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _homeStyle = MutableStateFlow(HOME_TARTEELY)
    val homeStyle: StateFlow<String> = _homeStyle.asStateFlow()

    private val _widgetTheme = MutableStateFlow(WIDGET_THEME_EMERALD)
    val widgetTheme: StateFlow<String> = _widgetTheme.asStateFlow()

    private val _uiFontScale = MutableStateFlow(1.0f)
    val uiFontScale: StateFlow<Float> = _uiFontScale.asStateFlow()

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _hiddenSections = MutableStateFlow<Set<String>>(emptySet())
    val hiddenSections: StateFlow<Set<String>> = _hiddenSections.asStateFlow()

    private val _shortcutOrder = MutableStateFlow(DEFAULT_SHORTCUT_ORDER)
    val shortcutOrder: StateFlow<List<String>> = _shortcutOrder.asStateFlow()

    fun load(c: Context) {
        val p = prefs(c)
        _homeStyle.value = p.getString("home_style", HOME_TARTEELY) ?: HOME_TARTEELY
        _widgetTheme.value = p.getString("widget_theme", WIDGET_THEME_EMERALD) ?: WIDGET_THEME_EMERALD
        _uiFontScale.value = p.getFloat("ui_font_scale", 1.0f).coerceIn(0.85f, 1.35f)
        _showSplash.value = p.getBoolean("show_splash", true)
        _hiddenSections.value = (p.getString("hidden_sections", "") ?: "")
            .split(",")
            .filter { it.isNotBlank() }
            .toSet()
        val savedOrder = (p.getString("shortcut_order", "") ?: "")
            .split(",")
            .filter { it in DEFAULT_SHORTCUT_ORDER }
        _shortcutOrder.value = if (savedOrder.isEmpty()) {
            DEFAULT_SHORTCUT_ORDER
        } else {
            savedOrder + DEFAULT_SHORTCUT_ORDER.filterNot { it in savedOrder }
        }
    }

    fun setHomeStyle(c: Context, style: String) {
        val safe = when (style) {
            HOME_TARTEELY, HOME_CLASSIC, HOME_MODERN, HOME_MUSLIM -> style
            else -> HOME_TARTEELY
        }
        _homeStyle.value = safe
        prefs(c).edit().putString("home_style", safe).commit()
    }

    fun setWidgetTheme(c: Context, theme: String) {
        val safe = when (theme) {
            WIDGET_THEME_DARK, WIDGET_THEME_CREAM, WIDGET_THEME_CRIMSON -> theme
            else -> WIDGET_THEME_EMERALD
        }
        _widgetTheme.value = safe
        prefs(c).edit().putString("widget_theme", safe).apply()
        refreshAllWidgets(c)
    }

    fun setUiFontScale(c: Context, scale: Float) {
        val safe = scale.coerceIn(0.85f, 1.35f)
        _uiFontScale.value = safe
        prefs(c).edit().putFloat("ui_font_scale", safe).apply()
    }

    fun setShowSplash(c: Context, enabled: Boolean) {
        _showSplash.value = enabled
        prefs(c).edit().putBoolean("show_splash", enabled).apply()
    }

    fun isSectionVisible(id: String): Boolean = id !in _hiddenSections.value

    fun setSectionVisible(c: Context, id: String, visible: Boolean) {
        val next = _hiddenSections.value.toMutableSet()
        if (visible) next.remove(id) else next.add(id)
        _hiddenSections.value = next
        prefs(c).edit().putString("hidden_sections", next.joinToString(",")).apply()
    }

    fun moveShortcut(c: Context, id: String, delta: Int) {
        val list = _shortcutOrder.value.toMutableList()
        val idx = list.indexOf(id)
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return
        val item = list.removeAt(idx)
        list.add(target, item)
        _shortcutOrder.value = list
        prefs(c).edit().putString("shortcut_order", list.joinToString(",")).apply()
    }

    fun resetShortcutsAndSections(c: Context) {
        _hiddenSections.value = emptySet()
        _shortcutOrder.value = DEFAULT_SHORTCUT_ORDER
        prefs(c).edit()
            .remove("hidden_sections")
            .remove("shortcut_order")
            .apply()
    }

    fun refreshAllWidgets(c: Context) {
        WidgetConfigStore.refreshAll(c)
    }
}
