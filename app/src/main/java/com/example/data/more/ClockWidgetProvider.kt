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
import java.util.Calendar

/** ويدجت الساعة الإسلامية: ساعة كبيرة + التاريخ الهجري + الصلاة القادمة بعدّاد تنازلي حي + الصلوات الخمس. */
open class ClockWidgetProvider : AppWidgetProvider() {
    protected open val small: Boolean = false

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context, small))
        if (!small) {
            val smallIds = appWidgetManager.getAppWidgetIds(ComponentName(context, ClockSmallWidgetProvider::class.java))
            for (id in smallIds) appWidgetManager.updateAppWidget(id, build(context, true))
        }
        scheduleNext(context)
    }

    companion object {
        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                for ((cls, sm) in listOf(ClockWidgetProvider::class.java to false, ClockSmallWidgetProvider::class.java to true)) {
                    val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
                    for (id in ids) mgr.updateAppWidget(id, build(context, sm))
                }
                scheduleNext(context)
            } catch (_: Exception) {}
        }

        /** (اسم الصلاة القادمة، الساعة، الدقيقة، دقائق متبقية) أو null لو مفيش مواقيت محفوظة */
        fun nextPrayer(times: List<Triple<String, Int, Int>>, now: Calendar): Pair<Int, Int>? {
            if (times.isEmpty()) return null
            val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val idx = times.indexOfFirst { it.second * 60 + it.third > nowMin }.let { if (it < 0) 0 else it }
            val remain = ((times[idx].second * 60 + times[idx].third) - nowMin).let { if (it <= 0) it + 1440 else it }
            return idx to remain
        }

        private fun scheduleNext(context: Context) {
            try {
                val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
                val n = nextPrayer(times, Calendar.getInstance()) ?: return
                val at = System.currentTimeMillis() + n.second * 60_000L + 5_000L
                val i = Intent(context, ClockWidgetProvider::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java)))
                val pi = PendingIntent.getBroadcast(context, 460, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).set(AlarmManager.RTC, at, pi)
            } catch (_: Exception) {}
        }

        /** 12 ساعة دائمًا: 5:07 م */
        fun fmt12(h: Int, m: Int): String {
            val h12 = ((h + 11) % 12) + 1
            return String.format(java.util.Locale.ROOT, "%d:%02d %s", h12, m, if (h < 12) "ص" else "م")
        }

        fun build(context: Context, small: Boolean): RemoteViews {
            val v = RemoteViews(context.packageName, if (small) R.layout.widget_clock_small else R.layout.widget_clock)
            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            val n = nextPrayer(times, Calendar.getInstance())
            v.setTextViewText(R.id.c_hijri, hijri(context))
            if (n == null) {
                v.setTextViewText(R.id.c_next, "افتح ترتيلي مرة")
                if (!small) v.setTextViewText(R.id.c_after, "")
            } else {
                val next = times[n.first]
                v.setTextViewText(R.id.c_next, next.first)
                v.setChronometerCountDown(R.id.c_count, true)
                v.setChronometer(R.id.c_count, SystemClock.elapsedRealtime() + n.second * 60_000L, null, true)
                if (!small) {
                    v.setTextViewText(R.id.c_after, fmt12(next.second, next.third) + "  ·  بعد")
                    val chips = listOf(R.id.c_t1, R.id.c_t2, R.id.c_t3, R.id.c_t4, R.id.c_t5)
                    for (i in chips.indices) {
                        if (i < times.size) {
                            val t = times[i]
                            v.setTextViewText(chips[i], t.first + "\n" + fmt12(t.second, t.third))
                            v.setTextColor(chips[i], if (i == n.first) 0xFF0B3D35.toInt() else 0xFFF6EBC8.toInt())
                            v.setInt(chips[i], "setBackgroundResource", if (i == n.first) R.drawable.bg_clock_chip_next else R.drawable.bg_clock_chip)
                        }
                    }
                }
            }
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = PendingIntent.getActivity(context, 461, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.c_root, pi)
            if (!small) {
                // ميدالية الصلاة على النبي جوه الويدجت: بتفتح قسم «الصلاة على النبي» على طول
                v.setImageViewResource(R.id.c_medallion, R.drawable.salawat_calligraphy)
                val openSalawat = Intent(context, com.example.MainActivity::class.java)
                    .putExtra("open_more", "SALAWAT")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val mpi = PendingIntent.getActivity(
                    context, 462, openSalawat,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                v.setOnClickPendingIntent(R.id.c_medallion, mpi)
            }
            return v
        }

        private fun hijri(context: Context): String = try {
            val adjust = context.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE).getInt("hijri_adjust", 0)
            val cal = android.icu.util.IslamicCalendar().apply {
                calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                add(android.icu.util.Calendar.DAY_OF_MONTH, adjust)
            }
            "${cal.get(android.icu.util.Calendar.DAY_OF_MONTH)} ${HijriUtils.MONTHS_AR[cal.get(android.icu.util.Calendar.MONTH)]} ${cal.get(android.icu.util.Calendar.YEAR)}هـ"
        } catch (_: Exception) { "" }
    }
}

class ClockSmallWidgetProvider : ClockWidgetProvider() {
    override val small: Boolean = true
}
