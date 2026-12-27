package com.example.data.more

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar

/**
 * ويدجت الساعة الرقمية والتاريخ الهجري والميلادي:
 * تدعم تنسيق ١٢/٢٤ ساعة، عرض الساعة التناظرية اختياريًا، آية اليوم،
 * وتستخدم TextClock المدمج في أندرويد بأقل استهلاك للبطارية.
 */
class DigitalClockWidgetProvider : AppWidgetProvider() {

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
                val ids = mgr.getAppWidgetIds(ComponentName(context, DigitalClockWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, id))
            } catch (_: Throwable) {}
        }

        fun build(context: Context, appWidgetId: Int = 0): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_digital_clock)
            val cfg = WidgetConfigStore.load(context, appWidgetId, WidgetConfigStore.TYPE_DIGITAL_CLOCK)
            val pal = WidgetConfigStore.resolveColor(context, cfg.colorTheme)

            v.setImageViewBitmap(R.id.dc_bg, WidgetCanvasArt.renderCardBackground(context, 760, 400, cfg, 24f))

            val showAnalog = cfg.clockStyle == WidgetConfigStore.CLOCK_ANALOG || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            val showDigital = cfg.clockStyle == WidgetConfigStore.CLOCK_DIGITAL || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            v.setViewVisibility(R.id.dc_analog, if (showAnalog) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.dc_time, if (showDigital) View.VISIBLE else View.GONE)
            if (showAnalog) {
                v.setImageViewBitmap(R.id.dc_analog, WidgetCanvasArt.renderAnalogClock(context, 160, cfg))
            }

            val fmt = if (cfg.use24Hour) "HH:mm" else "h:mm a"
            v.setCharSequence(R.id.dc_time, "setFormat12Hour", fmt)
            v.setCharSequence(R.id.dc_time, "setFormat24Hour", fmt)
            v.setTextColor(R.id.dc_time, pal.textPrimary)

            if (cfg.showDate) {
                v.setViewVisibility(R.id.dc_hijri, View.VISIBLE)
                v.setViewVisibility(R.id.dc_gregorian, View.VISIBLE)
                v.setTextViewText(R.id.dc_hijri, WidgetConfigStore.hijriString(context, short = false))
                v.setTextColor(R.id.dc_hijri, pal.accent)
                v.setTextViewText(R.id.dc_gregorian, WidgetConfigStore.gregorianArabic(withWeekday = true))
                v.setTextColor(R.id.dc_gregorian, pal.textSecondary)
            } else {
                v.setViewVisibility(R.id.dc_hijri, View.GONE)
                v.setViewVisibility(R.id.dc_gregorian, View.GONE)
            }

            val times = WidgetConfigStore.fivePrayers(context)
            val nextInfo = WidgetConfigStore.nextPrayerDetails(times)
            v.setTextColor(R.id.dc_next_prayer, pal.accent)
            v.setTextViewText(
                R.id.dc_next_prayer,
                if (nextInfo != null) {
                    val p = times[nextInfo.first]
                    "القادمة: ${p.first} • ${WidgetConfigStore.formatPrayerTime(p.second, p.third, cfg.use24Hour)}"
                } else {
                    "افتح ترتيلي لتحديث المواقيت"
                }
            )

            val code = appWidgetId.coerceAtLeast(0) % 100
            if (cfg.showVerse) {
                val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                val verse = WidgetConfigStore.VERIFIED_VERSES[day.mod(WidgetConfigStore.VERIFIED_VERSES.size)]
                v.setViewVisibility(R.id.dc_verse, View.VISIBLE)
                v.setTextViewText(R.id.dc_verse, "﴿ ${verse.text} ﴾ • ${verse.ref}")
                v.setTextColor(R.id.dc_verse, pal.textSecondary)
                v.setOnClickPendingIntent(R.id.dc_verse, WidgetConfigStore.openQuranPagePi(context, 7250 + code, verse.pageNumber))
            } else {
                v.setViewVisibility(R.id.dc_verse, View.GONE)
            }

            v.setOnClickPendingIntent(R.id.w_root, WidgetConfigStore.openClockPi(context, 7200 + code))
            return v
        }
    }
}
