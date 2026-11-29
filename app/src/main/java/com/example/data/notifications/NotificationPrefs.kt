package com.example.data.notifications

import android.content.Context

object NotificationPrefs {
    private const val PREFS = "tarteeli_notifications"
    private const val KEY_AZKAR = "azkar_reminders_enabled"

    fun isAzkarRemindersEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AZKAR, true)

    fun setAzkarRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AZKAR, enabled).apply()
    }
}
