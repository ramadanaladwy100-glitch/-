package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context))
    }

    companion object {
        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context))
            } catch (_: Exception) {}
        }

        private fun build(context: Context): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_prayer)
            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            if (times.isEmpty()) {
                v.setTextViewText(R.id.w_title, "ترتيلي")
                v.setTextViewText(R.id.w_next, "افتح التطبيق مرة")
                v.setTextViewText(R.id.w_time, "")
            } else {
                val now = Calendar.getInstance()
                val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                val next = times.firstOrNull { it.second * 60 + it.third > nowMin } ?: times.first()
                val remain = ((next.second * 60 + next.third) - nowMin).let { if (it <= 0) it + 1440 else it }
                v.setTextViewText(R.id.w_title, "الصلاة القادمة")
                v.setTextViewText(R.id.w_next, next.first)
                v.setTextViewText(R.id.w_time, String.format("%02d:%02d  (بعد %d س %d د)", next.second, next.third, remain / 60, remain % 60))
            }
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (launch != null) {
                val pi = PendingIntent.getActivity(context, 450, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                v.setOnClickPendingIntent(R.id.w_root, pi)
            }
            return v
        }
    }
}
