package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import com.example.data.notifications.SalawatPrefs

/** ويدجت الصلاة على النبي: ميدالية + عدّاد، والدوسة بتزوّد العداد من غير ما تفتح التطبيق. */
class SalawatWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TAP) {
            SalawatPrefs.addMedallionTap(context)
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TAP = "com.example.action.SALAWAT_WIDGET_TAP"

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, SalawatWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context))
            } catch (_: Exception) {}
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_salawat)
            val pal = WidgetThemeHelper.current(context)
            views.setInt(R.id.w_root, "setBackgroundResource", WidgetThemeHelper.bgDrawableRes(pal))
            views.setTextColor(R.id.w_count, pal.textPrimary)
            views.setTextColor(R.id.w_hint, pal.accentColor)
            views.setTextViewText(R.id.w_count, SalawatPrefs.medallionTaps(context).toString())
            val tap = PendingIntent.getBroadcast(
                context, 610,
                Intent(context, SalawatWidgetProvider::class.java).setAction(ACTION_TAP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.w_root, tap)
            views.setOnClickPendingIntent(R.id.w_medallion, tap)
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi = PendingIntent.getActivity(context, 611, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.w_hint, pi)
            return views
        }
    }
}
