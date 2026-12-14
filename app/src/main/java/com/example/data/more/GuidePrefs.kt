package com.example.data.more

import android.content.Context

/** هل المستخدم شاف دليل الاستخدام أول تشغيل؟ */
object GuidePrefs {
    private const val PREFS = "tarteeli_guide"
    private const val KEY = "guide_seen"

    fun seen(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun markSeen(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply()
    }
}
