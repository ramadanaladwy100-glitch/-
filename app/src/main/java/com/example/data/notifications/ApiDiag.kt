package com.example.data.notifications

import android.content.Context

/** بيسجّل بأي واجهة اتحجز كل منبه (alarmclock / exact_idle / inexact) عشان الدليل يبقى مقروء. */
object ApiDiag {
    private const val PREFS = "tarteeli_alarm_api"

    fun record(c: Context, key: String, mode: String) {
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, mode).apply()
        } catch (_: Exception) {
        }
        android.util.Log.i("TarteeliAlarm", "ARM $key -> $mode")
    }

    fun mode(c: Context, key: String): String? = try {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null)
    } catch (_: Exception) { null }

    fun all(c: Context): Map<String, String> = try {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
    } catch (_: Exception) { emptyMap() }
}
