package com.example.data.more

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/** اختيار الخطوط بيتحفظ في الجهاز وبيفضل بعد ما التطبيق يتقفل. */
object FontPrefs {
    private const val PREFS = "tarteeli_fonts"
    private const val K_APP = "app_font"
    private const val K_QURAN = "quran_font"
    private const val DEFAULT = "system"

    val appFont = MutableStateFlow(DEFAULT)
    val quranFont = MutableStateFlow(DEFAULT)

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(c: Context) {
        val p = prefs(c)
        appFont.value = p.getString(K_APP, DEFAULT) ?: DEFAULT
        quranFont.value = p.getString(K_QURAN, DEFAULT) ?: DEFAULT
    }

    fun setApp(c: Context, id: String) {
        prefs(c).edit().putString(K_APP, id).apply()
        appFont.value = id
    }

    fun setQuran(c: Context, id: String) {
        prefs(c).edit().putString(K_QURAN, id).apply()
        quranFont.value = id
    }
}
