package com.example.data.notifications

import android.content.Context

object NotificationPrefs {
    private const val PREFS = "tarteeli_notifications"
    fun prayerEnabled(c: Context, index: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("prayer_$index", true)
    fun setPrayerEnabled(c: Context, index: Int, enabled: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("prayer_$index", enabled).apply()
    fun voice(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("adhan_voice", "egypt") ?: "egypt"
    fun setVoice(c: Context, id: String) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("adhan_voice", id).apply()
    fun voiceRaw(c: Context) = if (voice(c) == "tobar") com.example.R.raw.adhan_tobar else com.example.R.raw.adhan_egypt
    fun voiceChannel(c: Context) = if (voice(c) == "tobar") "adhan_tobar_v1" else AdhanNotificationScheduler.CHANNEL_ADHAN

    private const val KEY_AZKAR = "azkar_reminders_enabled"

    fun isAzkarRemindersEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AZKAR, true)

    fun setAzkarRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AZKAR, enabled).apply()
    }
}
