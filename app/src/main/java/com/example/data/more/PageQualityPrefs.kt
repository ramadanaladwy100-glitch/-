package com.example.data.more

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * جودة عرض صفحات المصحف. الصفحات متجهة (SVG) فالجودة بتتحسب وقت الرسم،
 * ومش بتنزّل أي بايت زيادة — الفرق في وضوح الخط لما يكبّر.
 */
object PageQualityPrefs {
    private const val PREFS = "tarteeli_mushaf"
    private const val KEY = "page_quality_high"

    val high = MutableStateFlow(false)

    fun load(c: Context) {
        high.value = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun set(c: Context, on: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
        high.value = on
    }
}
