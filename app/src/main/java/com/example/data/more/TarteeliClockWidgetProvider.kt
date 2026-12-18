package com.example.data.more

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.R
import com.example.data.notifications.CrashLog
import java.util.Calendar

/**
 * ويدجت «ساعة ترتيلي» — نفس تصميم المستخدم كخلفية، لكن العناصر اللي بتتغيّر **عناصر حقيقية**
 * مش صورة: AnalogClock بعقارب بتلف، وTextClock بيعرض الوقت بالثانية، وChronometer بيعد تنازلي
 * للصلاة الجاية. التاريخ والصلاة القادمة والمواقيت والمدينة نصوص بتتحدّث من الـprovider
 * (عند فتح التطبيق، وعند تغيّر المواقيت، وبمنبّه تحديث كل ربع ساعة وعند وقت الصلاة الجاية).
 */
class TarteeliClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateOne(context, appWidgetManager, id)
        scheduleRefresh(context)
    }

    override fun onEnabled(context: Context) {
        scheduleRefresh(context)
    }

    override fun onDisabled(context: Context) {
        cancelRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAll(context)
    }

    companion object {
        const val ACTION_REFRESH = "com.example.action.TARTEELI_CLOCK_REFRESH"
        private const val REQ_REFRESH = 7601
        private const val REFRESH_EVERY_MS = 15 * 60 * 1000L

        /** تحديث كل النسخ الموجودة على الشاشة الرئيسية */
        fun refreshAll(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, TarteeliClockWidgetProvider::class.java))
                for (id in ids) updateOne(context, mgr, id)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/refresh", t)
            }
            scheduleRefresh(context)
        }

        private fun refreshPi(context: Context): PendingIntent {
            val i = Intent(context, TarteeliClockWidgetProvider::class.java).setAction(ACTION_REFRESH)
            return PendingIntent.getBroadcast(
                context, REQ_REFRESH, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /**
         * منبّه التحديث: بيربط نفسه على أقرب حاجة تحصل — إما ربع ساعة، أو وقت الصلاة الجاية.
         * منبّه عادي (مش دقيق) فمش محتاج إذن المنبهات الدقيقة، والعقارب والعدّاد مش محتاجينه أصلًا
         * لأنهم بيتحركوا لوحدهم.
         */
        fun scheduleRefresh(context: Context) {
            try {
                val am = context.getSystemService(AlarmManager::class.java) ?: return
                val now = System.currentTimeMillis()
                var at = now + REFRESH_EVERY_MS
                nextPrayerAt(context)?.let { prayerAt ->
                    if (prayerAt + 1000L in (now + 5000L)..at) at = prayerAt + 1000L
                }
                am.set(AlarmManager.RTC, at, refreshPi(context))
            } catch (_: Throwable) {
            }
        }

        private fun cancelRefresh(context: Context) {
            try {
                context.getSystemService(AlarmManager::class.java)?.cancel(refreshPi(context))
            } catch (_: Throwable) {
            }
        }

        /** وقت الصلاة الجاية بالميلي ثانية */
        fun nextPrayerAt(context: Context): Long? {
            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            if (times.isEmpty()) return null
            val now = Calendar.getInstance()
            val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val idx = times.indexOfFirst { it.second * 60 + it.third > minutesNow }.let { if (it < 0) 0 else it }
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, times[idx].second)
                set(Calendar.MINUTE, times[idx].third)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        private fun updateOne(context: Context, mgr: AppWidgetManager, id: Int) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_tarteeli_clock)
                val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
                val now = Calendar.getInstance()
                val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                val idx = times.indexOfFirst { it.second * 60 + it.third > minutesNow }.let { if (it < 0) 0 else it }

                // التاريخ الهجري
                val hijri = try {
                    val h = HijriUtils.of(now)
                    "${h.day} ${HijriUtils.MONTHS_AR[h.month]} ${h.year}هـ"
                } catch (_: Throwable) {
                    ""
                }
                v.setTextViewText(R.id.tw_hijri, hijri)
                v.setTextViewText(R.id.tw_city, MoreStore.locationLabel(context))

                if (times.isNotEmpty()) {
                    val next = times[idx]
                    v.setTextViewText(R.id.tw_next, next.first)
                    val remain = nextPrayerAt(context)?.let { it - System.currentTimeMillis() } ?: 0L
                    v.setChronometerCountDown(R.id.tw_count, true)
                    v.setChronometer(
                        R.id.tw_count,
                        SystemClock.elapsedRealtime() + remain.coerceAtLeast(0L),
                        null,
                        true
                    )
                    val chips = intArrayOf(R.id.tw_t1, R.id.tw_t2, R.id.tw_t3, R.id.tw_t4, R.id.tw_t5)
                    for (i in chips.indices) {
                        val t = times.getOrNull(i) ?: continue
                        v.setTextViewText(chips[i], fmt12(t.second, t.third))
                    }
                } else {
                    v.setTextViewText(R.id.tw_next, "افتح ترتيلي مرة")
                }

                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                if (launch != null) {
                    val pi = PendingIntent.getActivity(
                        context, 461, launch,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    v.setOnClickPendingIntent(R.id.tw_root, pi)
                }
                mgr.updateAppWidget(id, v)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/update", t)
            }
        }

        private fun fmt12(hour24: Int, minute: Int): String {
            val h = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val suffix = if (hour24 >= 12) "م" else "ص"
            return "$h:" + minute.toString().padStart(2, '0') + " " + suffix
        }
    }
}
