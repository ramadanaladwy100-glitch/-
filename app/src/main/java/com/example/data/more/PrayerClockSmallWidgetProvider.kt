package com.example.data.more

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.example.R

/**
 * ويدجت ساعة الصلاة — الحجم الصغير (2×2):
 * ساعة رقمية كبيرة أو تناظرية + التاريخ الهجري المختصر + الصلاة القادمة وعدّاد تنازلي مباشر.
 */
class PrayerClockSmallWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context, id))
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        appWidgetManager.updateAppWidget(appWidgetId, build(context, appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetConfigStore.deleteForWidget(context, it) }
    }

    companion object {
        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerClockSmallWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, id))
            } catch (_: Throwable) {}
        }

        fun build(context: Context, appWidgetId: Int): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_prayer_clock_small)
            val cfg = WidgetConfigStore.load(context, appWidgetId, WidgetConfigStore.TYPE_PRAYER_SMALL)
            val pal = WidgetConfigStore.resolveDesignColor(context, cfg)

            val bg = WidgetCanvasArt.renderCardBackground(context, 420, 420, cfg, 26f)
            v.setImageViewBitmap(R.id.pcs_bg, bg)

            // Clock style (native launcher-driven AnalogClock with live second hand on API 31+)
            val showAnalog = cfg.clockStyle == WidgetConfigStore.CLOCK_ANALOG || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            val showDigital = cfg.clockStyle == WidgetConfigStore.CLOCK_DIGITAL || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            v.setViewVisibility(R.id.pcs_analog, if (showAnalog) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.pcs_time, if (showDigital) View.VISIBLE else View.GONE)
            if (showAnalog) {
                WidgetCanvasArt.applyLiveAnalogClock(context, v, R.id.pcs_analog, 180, cfg)
            }
            val fmt = if (cfg.use24Hour) "HH:mm" else "h:mm"
            v.setCharSequence(R.id.pcs_time, "setFormat12Hour", fmt)
            v.setCharSequence(R.id.pcs_time, "setFormat24Hour", fmt)
            v.setTextColor(R.id.pcs_time, pal.textPrimary)

            // Hijri date
            if (cfg.showDate) {
                v.setViewVisibility(R.id.pcs_hijri, View.VISIBLE)
                v.setTextViewText(R.id.pcs_hijri, WidgetConfigStore.hijriString(context, short = true))
                v.setTextColor(R.id.pcs_hijri, pal.textSecondary)
            } else {
                v.setViewVisibility(R.id.pcs_hijri, View.GONE)
            }

            // Next prayer & live countdown
            val times = WidgetConfigStore.fivePrayers(context)
            val next = WidgetConfigStore.nextPrayerDetails(times)
            if (next != null) {
                val (idx, targetMs, _) = next
                v.setTextViewText(R.id.pcs_next_name, times[idx].first)
                v.setTextColor(R.id.pcs_next_name, pal.accent)
                val diffMs = (targetMs - System.currentTimeMillis()).coerceAtLeast(1000L)
                v.setChronometerCountDown(R.id.pcs_count, true)
                v.setChronometer(R.id.pcs_count, SystemClock.elapsedRealtime() + diffMs, "%s", true)
                v.setTextColor(R.id.pcs_count, pal.textPrimary)
            } else {
                v.setTextViewText(R.id.pcs_next_name, "المواقيت")
                v.setChronometer(R.id.pcs_count, SystemClock.elapsedRealtime(), "—", false)
            }

            v.setOnClickPendingIntent(R.id.w_root, WidgetConfigStore.openClockPi(context, 8100 + appWidgetId.coerceAtLeast(0) % 50))
            v.setOnClickPendingIntent(R.id.pcs_next_pill, WidgetConfigStore.openAdhanPi(context, 8150 + appWidgetId.coerceAtLeast(0) % 50))
            return v
        }
    }
}
