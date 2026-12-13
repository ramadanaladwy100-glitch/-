package com.example.data.more

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/** شكل صفحة المصحف: القديم (افتراضي) أو ملء الشاشة. بيتحفظ وبيتطبق فورًا. */
object MushafLayoutPrefs {
    const val CLASSIC = "classic"
    const val IMMERSIVE = "immersive"
    private const val PREFS = "tarteeli_mushaf"
    private const val KEY = "page_layout"

    val layout = MutableStateFlow(CLASSIC)

    fun load(c: Context) {
        layout.value = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, CLASSIC) ?: CLASSIC
    }

    fun set(c: Context, id: String) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, id).apply()
        layout.value = id
    }
}
