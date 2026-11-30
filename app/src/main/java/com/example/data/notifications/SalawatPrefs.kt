package com.example.data.notifications

import android.content.Context

object SalawatPrefs {
    private const val PREFS = "tarteeli_salawat"

    val PHRASES = listOf(
        "اللهم صلِّ وسلِّم على نبينا محمد ﷺ",
        "صلِّ على محمد ﷺ",
        "اللهم صلِّ على محمد وعلى آل محمد",
        "صلى الله عليه وسلم",
        "اللهم صلِّ وسلم وبارك على سيدنا محمد",
        "من صلى عليّ صلاةً صلى الله عليه بها عشرًا"
    )
    val INTERVALS = listOf(15, 30, 60, 120)
    const val SOUND_DEFAULT = 0
    const val SOUND_VIBRATE = 1
    const val SOUND_SILENT = 2

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(c: Context) = p(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("enabled", v).apply()

    fun intervalMinutes(c: Context) = p(c).getInt("interval", 30)
    fun setIntervalMinutes(c: Context, v: Int) = p(c).edit().putInt("interval", v).apply()

    fun quietEnabled(c: Context) = p(c).getBoolean("quiet", true)
    fun setQuietEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("quiet", v).apply()
    fun quietStartHour(c: Context) = p(c).getInt("quiet_start", 23)
    fun setQuietStartHour(c: Context, v: Int) = p(c).edit().putInt("quiet_start", ((v % 24) + 24) % 24).apply()
    fun quietEndHour(c: Context) = p(c).getInt("quiet_end", 5)
    fun setQuietEndHour(c: Context, v: Int) = p(c).edit().putInt("quiet_end", ((v % 24) + 24) % 24).apply()

    fun soundMode(c: Context) = p(c).getInt("sound", SOUND_DEFAULT)
    fun setSoundMode(c: Context, v: Int) = p(c).edit().putInt("sound", v).apply()

    /** indexes of the phrases the user selected (at least one) */
    fun selectedPhrases(c: Context): Set<Int> {
        val s = p(c).getString("phrases", null) ?: return setOf(0, 1)
        val set = s.split(",").mapNotNull { it.toIntOrNull() }.filter { it in PHRASES.indices }.toSet()
        return if (set.isEmpty()) setOf(0) else set
    }
    fun setSelectedPhrases(c: Context, v: Set<Int>) =
        p(c).edit().putString("phrases", (if (v.isEmpty()) setOf(0) else v).joinToString(",")).apply()
}
