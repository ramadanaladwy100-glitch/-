package com.example.data.more

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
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

        /**
         * الويدجت بيتظبط على المقاس اللي النظام مديهوله فعلاً (مش مقاس واحد مكتوب في الكود):
         * كل عنصر مكانه ومقاسه وخطه نسبة من عرض/ارتفاع الويدجت، فـ 3x2 و4x2 و5x2 كلهم يظبطوا.
         */
        private fun applyGeometry(v: RemoteViews, wDp: Int, hDp: Int) {
            if (Build.VERSION.SDK_INT < 31) return
            fun margin(id: Int, start: Float, top: Float) {
                v.setViewLayoutMargin(id, RemoteViews.MARGIN_START, start * wDp, TypedValue.COMPLEX_UNIT_DIP)
                v.setViewLayoutMargin(id, RemoteViews.MARGIN_TOP, top * hDp, TypedValue.COMPLEX_UNIT_DIP)
            }
            fun box(id: Int, start: Float, top: Float, w: Float, h: Float, textH: Float) {
                margin(id, start, top)
                v.setViewLayoutWidth(id, w * wDp, TypedValue.COMPLEX_UNIT_DIP)
                v.setViewLayoutHeight(id, h * hDp, TypedValue.COMPLEX_UNIT_DIP)
                v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, textH * hDp)
            }
            // وجه الساعة في التصميم: مركزه (0.236، 0.334) وقطره 0.2666 من العرض
            val dial = (0.2666f * wDp).coerceAtMost(0.62f * hDp)
            margin(R.id.tw_hands, 0.236f * wDp - dial / 2f, 0.334f * hDp - dial / 2f)
            v.setViewLayoutWidth(R.id.tw_hands, dial, TypedValue.COMPLEX_UNIT_DIP)
            v.setViewLayoutHeight(R.id.tw_hands, dial, TypedValue.COMPLEX_UNIT_DIP)

            box(R.id.tw_hijri, 0.355f, 0.055f, 0.40f, 0.09f, 0.055f)
            box(R.id.tw_time, 0.34f, 0.235f, 0.42f, 0.15f, 0.088f)
            box(R.id.tw_next, 0.28f, 0.415f, 0.44f, 0.10f, 0.072f)
            box(R.id.tw_count, 0.25f, 0.505f, 0.50f, 0.10f, 0.062f)

            val chips = intArrayOf(R.id.tw_t1, R.id.tw_t2, R.id.tw_t3, R.id.tw_t4, R.id.tw_t5)
            for (i in chips.indices) {
                box(chips[i], 0.045f + i * 0.185f, 0.735f, 0.130f, 0.09f, 0.048f)
            }
            box(R.id.tw_city, 0.28f, 0.815f, 0.36f, 0.08f, 0.046f)

            // الميدالية في الفراغ أسفل يمين التصميم: مثبتة على الركن (end|bottom) بحجم نسبي
            val med = (0.105f * wDp).coerceAtMost(0.22f * hDp)
            v.setViewLayoutMargin(R.id.tw_medallion, RemoteViews.MARGIN_END, 0.20f * wDp, TypedValue.COMPLEX_UNIT_DIP)
            v.setViewLayoutMargin(R.id.tw_medallion, RemoteViews.MARGIN_BOTTOM, 0.02f * hDp, TypedValue.COMPLEX_UNIT_DIP)
            v.setViewLayoutWidth(R.id.tw_medallion, med, TypedValue.COMPLEX_UNIT_DIP)
            v.setViewLayoutHeight(R.id.tw_medallion, med, TypedValue.COMPLEX_UNIT_DIP)
        }

        private fun updateOne(context: Context, mgr: AppWidgetManager, id: Int) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_tarteeli_clock)
                val opts = try { mgr.getAppWidgetOptions(id) } catch (_: Throwable) { null }
                val wDp = (opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0).let { if (it in 100..800) it else 320 }
                val hDp = (opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 0).let { if (it in 60..600) it else 213 }
                applyGeometry(v, wDp, hDp)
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
                // الدوس على الميدالية يفتح قسم «الصلاة على النبي» زي «الساعة الإسلامية»
                val salawat = Intent(context, com.example.MainActivity::class.java)
                    .putExtra("open_more", "SALAWAT")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val salawatPi = PendingIntent.getActivity(
                    context, 462, salawat,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                v.setOnClickPendingIntent(R.id.tw_medallion, salawatPi)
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
