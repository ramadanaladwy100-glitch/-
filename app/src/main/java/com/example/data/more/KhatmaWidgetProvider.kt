package com.example.data.more

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R

/**
 * ويدجت ورد القرآن والختمة:
 * يعرض الورد اليومي، الصفحات المقروءة من ٦٠٤، نسبة الإنجاز، الأيام المتبقية،
 * وآخر موضع قراءة مع زر «أكمل القراءة» لفتح المصحف في نفس الصفحة فورًا.
 */
class KhatmaWidgetProvider : AppWidgetProvider() {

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
                val ids = mgr.getAppWidgetIds(ComponentName(context, KhatmaWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, id))
            } catch (_: Throwable) {}
        }

        fun build(context: Context, appWidgetId: Int = 0): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_khatma)
            val cfg = WidgetConfigStore.load(context, appWidgetId, WidgetConfigStore.TYPE_KHATMA)
            val pal = WidgetConfigStore.resolveColor(context, cfg.colorTheme)

            v.setImageViewBitmap(R.id.kh_bg, WidgetCanvasArt.renderCardBackground(context, 760, 400, cfg, 24f))
            v.setTextColor(R.id.w_khatma_label, pal.accent)
            v.setTextColor(R.id.kh_days, pal.textSecondary)
            v.setTextColor(R.id.w_today, pal.textPrimary)
            v.setTextColor(R.id.w_percent, pal.accent)
            v.setTextColor(R.id.kh_last_read, pal.textSecondary)
            v.setTextColor(R.id.kh_open_btn, pal.accent)

            val snap = WidgetConfigStore.loadKhatmaDetails(context)
            val summary = MoreStore.khatmaSummary(context).ifBlank {
                if (snap.pagesToday > 0) "ورد اليوم: ${snap.pagesToday} صفحة ${snap.rangeText}"
                else "ابدأ خطة ختمة من قسم الورد"
            }
            val pct = snap.percent.coerceIn(0, 100)
            val lastPage = WidgetConfigStore.lastReadPage(context)
            val lastSurah = WidgetConfigStore.lastReadSurah(context)

            v.setTextViewText(R.id.w_today, summary)
            v.setProgressBar(R.id.w_progress, 100, pct, false)
            v.setTextViewText(
                R.id.w_percent,
                if (snap.pagesRead > 0) "${snap.pagesRead} / ${snap.totalPages} صفحة  •  $pct٪" else "$pct٪ من الختمة"
            )
            v.setTextViewText(
                R.id.kh_days,
                when {
                    snap.daysLeft > 0 -> "متبقي ${snap.daysLeft} يوم"
                    pct >= 100 -> "اكتملت ✓"
                    else -> ""
                }
            )
            v.setTextViewText(R.id.kh_last_read, "آخر قراءة: سورة $lastSurah • ص $lastPage")

            val code = appWidgetId.coerceAtLeast(0) % 100
            v.setOnClickPendingIntent(R.id.w_root, WidgetConfigStore.openWirdPi(context, 6600 + code))
            v.setOnClickPendingIntent(R.id.kh_open_btn, WidgetConfigStore.openQuranPagePi(context, 6700 + code, lastPage))
            return v
        }
    }
}
