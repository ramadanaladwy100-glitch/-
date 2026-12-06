package com.example.data.more

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * حجم صفحة القراءة (الخط والمساحة). بيتخزن على الجهاز وبيتطبّق على الأذكار والمكتبة
 * وكتب الحديث والمحاضرات وشاشة التفسير. الافتراضي أكبر من القديم.
 */
object ReadingPrefs {
    private const val PREFS = "tarteeli_reading"
    private const val KEY = "font_step"

    val STEPS = listOf(1.0f, 1.15f, 1.3f, 1.5f, 1.75f, 2.0f)
    const val DEFAULT = 2

    var step by mutableStateOf(DEFAULT)
        private set

    val scale: Float get() = STEPS[step.coerceIn(0, STEPS.lastIndex)]
    val canBigger: Boolean get() = step < STEPS.lastIndex
    val canSmaller: Boolean get() = step > 0

    fun load(c: Context) {
        val v = try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, DEFAULT)
        } catch (_: Exception) { DEFAULT }
        val i = v.coerceIn(0, STEPS.lastIndex)
        if (i != step) step = i
    }

    fun set(c: Context, v: Int) {
        val i = v.coerceIn(0, STEPS.lastIndex)
        try { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, i).apply() } catch (_: Exception) {}
        step = i
    }

    fun bigger(c: Context) = set(c, step + 1)
    fun smaller(c: Context) = set(c, step - 1)
}
