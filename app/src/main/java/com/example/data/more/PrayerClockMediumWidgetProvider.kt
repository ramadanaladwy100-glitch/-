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
 * ويدجت ساعة الصلاة — الحجم المتوسط (4×2):
 * الساعة الحالية (رقمية/عقارب/كلاهما) + المدينة والتاريخ الهجري والميلادي +
 * مواقيت الصلوات الخمس مع تمييز الصلاة القادمة بإطار ذهبي مضيء + عدّاد تنازلي حي.
 */
class PrayerClockMediumWidgetProvider : AppWidgetProvider() {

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
        private val PILL_IDS = intArrayOf(R.id.pcm_t1, R.id.pcm_t2, R.id.pcm_t3, R.id.pcm_t4, R.id.pcm_t5)

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerClockMediumWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, id))
            } catch (_: Throwable) {}
        }

        fun build(context: Context, appWidgetId: Int): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_prayer_clock_medium)
            val cfg = WidgetConfigStore.load(context, appWidgetId, WidgetConfigStore.TYPE_PRAYER_MEDIUM)
            val pal = WidgetConfigStore.resolveDesignColor(context, cfg)

            val bg = WidgetCanvasArt.renderCardBackground(context, 780, 380, cfg, 24f)
            v.setImageViewBitmap(R.id.pcm_bg, bg)

            // Clock style (native launcher-driven AnalogClock with live second hand on API 31+)
            val showAnalog = cfg.clockStyle == WidgetConfigStore.CLOCK_ANALOG || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            val showDigital = cfg.clockStyle == WidgetConfigStore.CLOCK_DIGITAL || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            v.setViewVisibility(R.id.pcm_analog, if (showAnalog) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.pcm_time, if (showDigital) View.VISIBLE else View.GONE)
            if (showAnalog) {
                WidgetCanvasArt.applyLiveAnalogClock(context, v, R.id.pcm_analog, 192, cfg)
            }
            val fmt = if (cfg.use24Hour) "HH:mm" else "h:mm a"
            v.setCharSequence(R.id.pcm_time, "setFormat12Hour", fmt)
            v.setCharSequence(R.id.pcm_time, "setFormat24Hour", fmt)
            v.setTextColor(R.id.pcm_time, pal.textPrimary)

            val city = MoreStore.locationLabel(context)
            v.setTextViewText(R.id.pcm_city, if (city.isNotBlank()) "📍 $city" else "")
            v.setTextColor(R.id.pcm_city, pal.accent)

            if (cfg.showDate) {
                v.setViewVisibility(R.id.pcm_dates, View.VISIBLE)
                val h = WidgetConfigStore.hijriString(context, short = false)
                val g = WidgetConfigStore.gregorianArabic(withWeekday = false)
                v.setTextViewText(R.id.pcm_dates, "$h  •  $g")
                v.setTextColor(R.id.pcm_dates, pal.textSecondary)
            } else {
                v.setViewVisibility(R.id.pcm_dates, View.GONE)
            }

            val times = WidgetConfigStore.fivePrayers(context)
            val next = WidgetConfigStore.nextPrayerDetails(times)
            val nextIdx = next?.first ?: -1

            if (next != null) {
                val (idx, targetMs, _) = next
                v.setTextViewText(R.id.pcm_next_label, "القادمة: ${times[idx].first} • ")
                v.setTextColor(R.id.pcm_next_label, pal.accent)
                val diffMs = (targetMs - System.currentTimeMillis()).coerceAtLeast(1000L)
                v.setChronometerCountDown(R.id.pcm_count, true)
                v.setChronometer(R.id.pcm_count, SystemClock.elapsedRealtime() + diffMs, "%s", true)
                v.setTextColor(R.id.pcm_count, pal.textPrimary)
            } else {
                v.setTextViewText(R.id.pcm_next_label, "افتح ترتيلي لتحديث المواقيت")
                v.setChronometer(R.id.pcm_count, SystemClock.elapsedRealtime(), "", false)
            }

            // 5 prayer pills (RTL order in layout: pcm_t1 is far right = Fajr)
            for (i in PILL_IDS.indices) {
                val pillId = PILL_IDS[i]
                if (i < times.size) {
                    val p = times[i]
                    val isNext = i == nextIdx
                    val timeTxt = WidgetConfigStore.formatPrayerTime(p.second, p.third, cfg.use24Hour)
                    v.setTextViewText(pillId, "${p.first}\n$timeTxt")
                    v.setInt(
                        pillId, "setBackgroundResource",
                        if (isNext) R.drawable.bg_prayer_pill_next else R.drawable.bg_prayer_pill
                    )
                    v.setTextColor(pillId, if (isNext) pal.accent else pal.textPrimary)
                    v.setViewVisibility(pillId, View.VISIBLE)
                } else {
                    v.setViewVisibility(pillId, View.INVISIBLE)
                }
            }

            val code = appWidgetId.coerceAtLeast(0) % 50
            v.setOnClickPendingIntent(R.id.pcm_clock_area, WidgetConfigStore.openClockPi(context, 8200 + code))
            v.setOnClickPendingIntent(R.id.pcm_times_row, WidgetConfigStore.openAdhanPi(context, 8250 + code))
            return v
        }
    }
}
