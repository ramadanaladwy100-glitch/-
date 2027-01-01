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
import java.util.Calendar

/**
 * ويدجت ساعة الصلاة — الحجم الكبير الفاخر (4×3):
 * مستوحى مباشرة من تصميم ترتيلي المرجعي: شعار ترتيلي، خلفية المسجد الليلي بإضاءة دافئة،
 * ساعة رقمية كبيرة + ساعة عقارب، التاريخ الهجري والميلادي والمدينة،
 * مواقيت الصلوات الخمس مع إطار ذهبي مضيء للصلاة القادمة، وشريط آية قرآنية تفاعلي.
 */
class PrayerClockLargeWidgetProvider : AppWidgetProvider() {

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
                val ids = mgr.getAppWidgetIds(ComponentName(context, PrayerClockLargeWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, id))
            } catch (_: Throwable) {}
        }

        fun build(context: Context, appWidgetId: Int): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_prayer_clock_large)
            val cfg = WidgetConfigStore.load(context, appWidgetId, WidgetConfigStore.TYPE_PRAYER_LARGE)
            val pal = WidgetConfigStore.resolveDesignColor(context, cfg)

            val times = WidgetConfigStore.fivePrayers(context)
            val next = WidgetConfigStore.nextPrayerDetails(times)
            val nextIdx = next?.first ?: -1
            val city = MoreStore.locationLabel(context)
            val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val verse = WidgetConfigStore.VERIFIED_VERSES[day.mod(WidgetConfigStore.VERIFIED_VERSES.size)]

            val backdrop = WidgetCanvasArt.renderLargePrayerClockBackdrop(
                context = context,
                w = 880,
                h = 560,
                cfg = cfg,
                times = times,
                nextIdx = nextIdx,
                city = city,
                verse = verse
            )
            v.setImageViewBitmap(R.id.pcl_bg, backdrop)

            // Clock style (native launcher-driven AnalogClock with live second hand on API 31+)
            val showAnalog = cfg.clockStyle == WidgetConfigStore.CLOCK_ANALOG || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            val showDigital = cfg.clockStyle == WidgetConfigStore.CLOCK_DIGITAL || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
            v.setViewVisibility(R.id.pcl_analog, if (showAnalog) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.pcl_time, if (showDigital) View.VISIBLE else View.GONE)
            if (showAnalog) {
                WidgetCanvasArt.applyLiveAnalogClock(context, v, R.id.pcl_analog, 240, cfg)
            }
            val fmt = if (cfg.use24Hour) "HH:mm" else "h:mm a"
            v.setCharSequence(R.id.pcl_time, "setFormat12Hour", fmt)
            v.setCharSequence(R.id.pcl_time, "setFormat24Hour", fmt)
            v.setTextColor(R.id.pcl_time, pal.textPrimary)

            // Dates
            if (cfg.showDate) {
                v.setViewVisibility(R.id.pcl_hijri, View.VISIBLE)
                v.setViewVisibility(R.id.pcl_gregorian, View.VISIBLE)
                v.setTextViewText(R.id.pcl_hijri, WidgetConfigStore.hijriString(context, short = false))
                v.setTextColor(R.id.pcl_hijri, pal.accent)
                v.setTextViewText(R.id.pcl_gregorian, WidgetConfigStore.gregorianArabic(withWeekday = true))
                v.setTextColor(R.id.pcl_gregorian, pal.textSecondary)
            } else {
                v.setViewVisibility(R.id.pcl_hijri, View.GONE)
                v.setViewVisibility(R.id.pcl_gregorian, View.GONE)
            }

            // Next prayer pill & live countdown
            if (next != null) {
                val (idx, targetMs, _) = next
                v.setTextViewText(R.id.pcl_next_name, times[idx].first)
                v.setTextColor(R.id.pcl_next_name, pal.accent)
                val diffMs = (targetMs - System.currentTimeMillis()).coerceAtLeast(1000L)
                v.setChronometerCountDown(R.id.pcl_count, true)
                v.setChronometer(R.id.pcl_count, SystemClock.elapsedRealtime() + diffMs, "%s", true)
                v.setTextColor(R.id.pcl_count, pal.textPrimary)
            } else {
                v.setTextViewText(R.id.pcl_next_name, "افتح ترتيلي لتحديث المواقيت")
                v.setChronometer(R.id.pcl_count, SystemClock.elapsedRealtime(), "", false)
            }

            // Quran verse bar with exact deep link to Mushaf page
            val code = appWidgetId.coerceAtLeast(0) % 50
            if (cfg.showVerse) {
                v.setViewVisibility(R.id.pcl_verse_bar, View.VISIBLE)
                v.setTextViewText(R.id.pcl_verse, "﴿ ${verse.text} ﴾  •  ${verse.ref}")
                v.setTextColor(R.id.pcl_verse, pal.accent)
                v.setOnClickPendingIntent(
                    R.id.pcl_verse_bar,
                    WidgetConfigStore.openQuranPagePi(context, 8360 + code, verse.pageNumber)
                )
            } else {
                v.setViewVisibility(R.id.pcl_verse_bar, View.GONE)
            }

            v.setOnClickPendingIntent(R.id.pcl_clock_area, WidgetConfigStore.openClockPi(context, 8300 + code))
            v.setOnClickPendingIntent(R.id.pcl_prayers_hit, WidgetConfigStore.openAdhanPi(context, 8330 + code))
            return v
        }
    }
}
