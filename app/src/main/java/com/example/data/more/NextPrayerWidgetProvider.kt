package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar

/**
 * ويدجت الصلاة القادمة والعدّاد التنازلي المباشر (يعتمد على Chronometer المدمج في النظام لأقل استهلاك بطارية).
 */
class NextPrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context))
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        appWidgetManager.updateAppWidget(appWidgetId, build(context))
    }

    companion object {
        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, NextPrayerWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context))
            } catch (_: Exception) {}
        }

        private fun hijriShort(context: Context): String = try {
            val adjust = context.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE).getInt("hijri_adjust", 0)
            val cal = android.icu.util.IslamicCalendar().apply {
                calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                add(android.icu.util.Calendar.DAY_OF_MONTH, adjust)
            }
            val months = HijriUtils.MONTHS_AR
            "${cal.get(android.icu.util.Calendar.DAY_OF_MONTH)} ${months[cal.get(android.icu.util.Calendar.MONTH)]}"
        } catch (_: Exception) { "" }

        private fun build(context: Context): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_next_prayer)
            val pal = WidgetThemeHelper.current(context)
            v.setInt(R.id.w_root, "setBackgroundResource", WidgetThemeHelper.bgDrawableRes(pal))
            v.setTextColor(R.id.np_label, pal.textSecondary)
            v.setTextColor(R.id.np_hijri, pal.accentColor)
            v.setTextColor(R.id.np_name, pal.textPrimary)
            v.setTextColor(R.id.np_time, pal.textSecondary)
            v.setTextColor(R.id.np_after_label, pal.textSecondary)
            v.setTextColor(R.id.np_chronometer, pal.accentColor)

            v.setTextViewText(R.id.np_hijri, hijriShort(context))

            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            val nextInfo = ClockWidgetProvider.nextPrayer(times, Calendar.getInstance())
            if (nextInfo == null) {
                v.setTextViewText(R.id.np_name, "ترتيلي")
                v.setTextViewText(R.id.np_time, "افتح التطبيق لحساب المواقيت")
                v.setChronometer(R.id.np_chronometer, SystemClock.elapsedRealtime(), "--:--", false)
            } else {
                val (idx, remainMin) = nextInfo
                val next = times[idx]
                v.setTextViewText(R.id.np_name, next.first)
                v.setTextViewText(R.id.np_time, ClockWidgetProvider.fmt12(next.second, next.third))
                v.setChronometerCountDown(R.id.np_chronometer, true)
                v.setChronometer(R.id.np_chronometer, SystemClock.elapsedRealtime() + remainMin * 60_000L, null, true)
            }

            val launch = (context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                .putExtra("open_tab", "ADHAN")
            val pi = PendingIntent.getActivity(context, 710, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.w_root, pi)
            return v
        }
    }
}
