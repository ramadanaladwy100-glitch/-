package com.example.data.notifications

import android.content.Context

object NotificationPrefs {
    private const val PREFS = "tarteeli_notifications"
    fun prayerEnabled(c: Context, index: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("prayer_$index", true)
    fun setPrayerEnabled(c: Context, index: Int, enabled: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("prayer_$index", enabled).apply()
    fun voice(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("adhan_voice", "egypt") ?: "egypt"
    fun setVoice(c: Context, id: String) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("adhan_voice", id).apply()
    val voices = listOf("egypt" to "الأذان المصري", "tobar" to "نصر الدين طوبار", "refaat" to "محمد رفعت", "minshawi" to "محمد صديق المنشاوي", "abdulbasit" to "عبد الباسط عبد الصمد")
    fun rawForVoice(id: String): Int = when(id) {
        "tobar" -> com.example.R.raw.adhan_tobar
        "refaat" -> com.example.R.raw.adhan_refaat
        "minshawi" -> com.example.R.raw.adhan_minshawi
        "abdulbasit" -> com.example.R.raw.adhan_abdulbasit
        else -> com.example.R.raw.adhan_egypt
    }
    fun soundUri(c: Context, id: String = voice(c)): android.net.Uri = android.net.Uri.parse("android.resource://${c.packageName}/raw/adhan_${if (id == "egypt") "egypt" else id}")
    fun voiceRaw(c: Context) = rawForVoice(voice(c))
    fun voiceChannel(c: Context) = if (voice(c) == "egypt") AdhanNotificationScheduler.CHANNEL_ADHAN else "adhan_${voice(c)}_v2"

    private const val KEY_AZKAR = "azkar_reminders_enabled"

    fun isAzkarRemindersEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AZKAR, true)

    fun setAzkarRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AZKAR, enabled).apply()
    }
}
