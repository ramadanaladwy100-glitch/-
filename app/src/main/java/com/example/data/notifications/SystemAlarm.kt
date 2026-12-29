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

    /** هل التنبيه حرج زمنياً ويستحق خانة المنبه الرسمي في النظام (setAlarmClock)؟ */
    fun isTimeCritical(key: String, tracked: Boolean): Boolean {
        if (!tracked) return false // منبه الأمان يستخدم setExactAndAllowWhileIdle لتنويع مسار الاستيقاظ على أجهزة Transsion/itel
        if (key.startsWith("adhan_") || key == "qiyam" || key == "iqama_test" || key.startsWith("ramadan_")) return true
        if (key.startsWith("prayer_")) {
            val req = key.removePrefix("prayer_").toIntOrNull() ?: return false
            return req in 107..116 // التنبيه قبل الصلاة والإقامة
        }
        return false
    }

    /** شاشة عرض فريدة لكل منبه لتجنب تصادم PendingIntent مع requestCode = 0. */
    private fun launchShow(c: Context, key: String): PendingIntent {
        val intent = c.packageManager.getLaunchIntentForPackage(c.packageName)
            ?: Intent(c, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val reqCode = ((key.hashCode() and 0x7FFFFFFF).coerceAtLeast(1))
        return PendingIntent.getActivity(c, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    data class ArmResult(
        val ok: Boolean,
        val mode: String,
        val error: String? = null
    )

    @Synchronized
    fun arm(
        c: Context,
        key: String,
        at: Long,
        operation: PendingIntent,
        show: PendingIntent? = null,
        tracked: Boolean = true,
        logEvent: Boolean = tracked,
        skipIfIdentical: Boolean = true
    ): Boolean = armDetailed(c, key, at, operation, show, tracked, logEvent, skipIfIdentical).ok

    @Synchronized
    fun armDetailed(
        c: Context,
        key: String,
        at: Long,
        operation: PendingIntent,
        show: PendingIntent? = null,
        tracked: Boolean = true,
        logEvent: Boolean = tracked,
        skipIfIdentical: Boolean = false
    ): ArmResult {
        val exact = exactAllowed(c)
        val useAlarmClock = isTimeCritical(key, tracked)
        val expectedMode = when {
            exact && useAlarmClock -> "alarmclock"
            exact -> "exact_idle"
            else -> "inexact"
        }
        // عند الفحص الدوري (كل 15 دقيقة): لا نعيد حجز نفس الموعد المطابق حتى لا نُنهك AlarmManager ولا نغرق السجل.
        if (tracked && skipIfIdentical &&
            AlarmClock.get(c, key) == at &&
            ApiDiag.mode(c, key) == expectedMode &&
            !AlarmClock.isMissed(c, key)
        ) {
            return ArmResult(ok = true, mode = expectedMode, error = null)
        }

        if (tracked) AlarmClock.noteMiss(c, key, replacing = true)
        val alarm = c.getSystemService(AlarmManager::class.java)
        val showPi = if (useAlarmClock) (show ?: runCatching { launchShow(c, key) }.getOrNull()) else null
        try {
            // للمواعيد الحرجة نستخدم setAlarmClock، وللتذكيرات ومنبه الأمان نستخدم setExactAndAllowWhileIdle
            // لتحقيق ازدواجية حقيقية بين واجهتين مختلفتين في النظام (مهم جدًا على هواتف itel/Transsion).
            val mode = when {
                exact && useAlarmClock && showPi != null -> {
                    alarm.setAlarmClock(AlarmManager.AlarmClockInfo(at, showPi), operation); "alarmclock"
                }
                exact -> {
                    alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation); "exact_idle"
                }
                else -> {
                    alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation); "inexact"
                }
            }
            if (tracked) AlarmClock.set(c, key, at)
            if (tracked) ApiDiag.record(c, key, mode)
            val warning = if (mode == "inexact") "إذن المنبهات الدقيقة مقفول؛ التنبيه ممكن يتأخر أثناء السكون" else null
            issue(c, key, warning)
            if (logEvent) {
                AdhanEventLog.record(
                    c,
                    AdhanEventLog.STAGE_SCHEDULED,
                    key,
                    "الموعد ${AlarmClock.stamp(at)} • الوضع: $mode" + (warning?.let { " • تحذير: $it" } ?: "")
                )
            }
            return ArmResult(ok = true, mode = mode, error = warning)
        } catch (e: RuntimeException) {
            if (tracked) AlarmClock.clear(c, key)
            Log.w("TarteeliAlarm", "AlarmManager rejected $key", e)
            val msg = if (e is SecurityException && !exactAllowed(c)) {
                "إذن المنبهات الدقيقة مقفول؛ تعذرت جدولة التنبيه"
            } else {
                "تعذّرت جدولة التنبيه (${e.javaClass.simpleName})"
            }
            issue(c, key, msg)
            if (logEvent) {
                AdhanEventLog.record(c, AdhanEventLog.STAGE_FAILED, key, msg)
            }
            return ArmResult(ok = false, mode = "failed", error = msg)
        }
    }

    @Synchronized
    fun cancel(c: Context, key: String, operation: PendingIntent?, logEvent: Boolean = false) {
        if (operation != null) c.getSystemService(AlarmManager::class.java).cancel(operation)
        AlarmClock.clear(c, key)
        issue(c, key, null)
        if (logEvent) {
            AdhanEventLog.record(c, AdhanEventLog.STAGE_CANCELLED, key, "تم إلغاء المنبه")
        }
    }
}
