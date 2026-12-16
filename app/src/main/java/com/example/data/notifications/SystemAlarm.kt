package com.example.data.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.Log

/** The ledger only shows an alarm as armed after AlarmManager accepts it. */
object SystemAlarm {
    internal const val PREFS = "tarteeli_alarm_errors"

    fun exactAllowed(c: Context): Boolean = Build.VERSION.SDK_INT < 31 ||
        runCatching { c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms() }.getOrDefault(false)

    fun issues(c: Context): Map<String, String> = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap()

    private fun issue(c: Context, key: String, value: String?) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, value).apply()
    }

    @Synchronized
    fun arm(c: Context, key: String, at: Long, operation: PendingIntent, show: PendingIntent? = null, tracked: Boolean = true): Boolean {
        if (tracked) AlarmClock.noteMiss(c, key, replacing = true)
        val alarm = c.getSystemService(AlarmManager::class.java)
        val exact = exactAllowed(c)
        try {
            when {
                !exact -> alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
                show != null -> alarm.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), operation)
                else -> alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
            }
            if (tracked) AlarmClock.set(c, key, at)
            issue(c, key, if (exact) null else "إذن المنبهات الدقيقة مقفول؛ التنبيه ممكن يتأخر")
            return true
        } catch (e: RuntimeException) {
            if (tracked) AlarmClock.clear(c, key)
            Log.w("TarteeliAlarm", "AlarmManager rejected $key", e)
            issue(c, key, if (e is SecurityException && !exactAllowed(c)) "إذن المنبهات الدقيقة مقفول؛ التنبيه ما اتسجلش" else "تعذّرت جدولة التنبيه (${e.javaClass.simpleName})")
            return false
        }
    }

    @Synchronized
    fun cancel(c: Context, key: String, operation: PendingIntent?) {
        if (operation != null) c.getSystemService(AlarmManager::class.java).cancel(operation)
        AlarmClock.clear(c, key)
        issue(c, key, null)
    }
}
