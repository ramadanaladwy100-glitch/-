package com.example.data.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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

    /** شاشة عرض افتراضية: أي منبه من غير شاشة كان بيتحجز بالطريقة الأضعف. بندّي كلهم واحدة. */
    private fun launchShow(c: Context): PendingIntent {
        val intent = c.packageManager.getLaunchIntentForPackage(c.packageName)
            ?: Intent(c, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(c, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    @Synchronized
    fun arm(c: Context, key: String, at: Long, operation: PendingIntent, show: PendingIntent? = null, tracked: Boolean = true): Boolean {
        if (tracked) AlarmClock.noteMiss(c, key, replacing = true)
        val alarm = c.getSystemService(AlarmManager::class.java)
        val exact = exactAllowed(c)
        val showPi = show ?: runCatching { launchShow(c) }.getOrNull()
        try {
            // الترتيب الصح: أقوى طريقة متاحة الأول. setAlarmClock بيعدّي Doze وبيبان كمنبه في النظام،
            // وبعده الدقيق-مع-Idle، والدقيق العادي لو مش مسموح، وأخيرًا غير الدقيق كسقوط أخير.
            // (الترتيب القديم كان بيسقط على غير الدقيق أول ما الإذن يبقى مقفول، حتى للأذان.)
            val mode = when {
                exact && showPi != null -> {
                    alarm.setAlarmClock(AlarmManager.AlarmClockInfo(at, showPi), operation); "alarmclock"
                }
                exact -> { alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation); "exact_idle" }
                else -> { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation); "inexact" }
            }
            if (tracked) AlarmClock.set(c, key, at)
            ApiDiag.record(c, key, mode)
            issue(c, key, if (mode == "inexact") "إذن المنبهات الدقيقة مقفول؛ التنبيه ممكن يتأخر" else null)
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
