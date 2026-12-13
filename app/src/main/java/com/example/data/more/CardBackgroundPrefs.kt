package com.example.data.more

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/** خلفية كارت مواقيت الصلاة: القديمة (افتراضي) أو سماء بتتغيّر مع الوقت. */
object CardBackgroundPrefs {
    private const val PREFS = "tarteeli_more"
    private const val KEY = "prayer_card_sky"

    val sky = MutableStateFlow(false)

    fun load(c: Context) {
        sky.value = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun set(c: Context, on: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
        sky.value = on
    }
}
