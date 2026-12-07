package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R

/** ويدجت الورد والختمة: وردك النهاردة ونسبة تقدمك في الختمة. */
class KhatmaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context))
    }

    companion object {
        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, KhatmaWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context))
            } catch (_: Exception) {}
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_khatma)
            val summary = MoreStore.khatmaSummary(context).ifBlank { "افتح التطبيق مرة عشان يظهر وردك" }
            val percent = MoreStore.khatmaPercent(context)
            views.setTextViewText(R.id.w_today, summary)
            views.setProgressBar(R.id.w_progress, 100, percent, false)
            views.setTextViewText(R.id.w_percent, if (percent > 0) "$percent٪ من الختمة" else "")
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (open != null) {
                val pi = PendingIntent.getActivity(context, 630, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                views.setOnClickPendingIntent(R.id.w_root, pi)
            }
            return views
        }
    }
}
