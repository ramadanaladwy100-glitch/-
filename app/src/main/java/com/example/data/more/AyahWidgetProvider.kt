package com.example.data.more

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R

/**
 * ويدجت آية اليوم (مُطوّر):
 * - آيات قرآنية موثقة بنصها واسم السورة ورقم الآية.
 * - زر «آية أخرى» مستقل لكل ويدجت.
 * - النقر على الآية يفتح صفحة المصحف المطابقة مباشرة.
 * - يدعم تخصيص الألوان والخلفيات الإسلامية والتصميم.
 */
class AyahWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, build(context, id))
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        appWidgetManager.updateAppWidget(appWidgetId, build(context, appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetConfigStore.deleteForWidget(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WidgetConfigStore.nextAyah(context, id)
                AppWidgetManager.getInstance(context).updateAppWidget(id, build(context, id))
            } else {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, AyahWidgetProvider::class.java))
                ids.forEach { wid ->
                    WidgetConfigStore.nextAyah(context, wid)
                    mgr.updateAppWidget(wid, build(context, wid))
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_NEXT = "com.example.action.AYAH_WIDGET_NEXT"

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, AyahWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, id))
            } catch (_: Throwable) {}
        }

        fun build(context: Context, appWidgetId: Int = 0): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_ayah)
            val cfg = WidgetConfigStore.load(context, appWidgetId, WidgetConfigStore.TYPE_AYAH)
            val pal = WidgetConfigStore.resolveColor(context, cfg.colorTheme)

            v.setImageViewBitmap(R.id.ay_bg, WidgetCanvasArt.renderCardBackground(context, 720, 380, cfg, 24f))
            v.setTextColor(R.id.w_ayah_label, pal.accent)
            v.setTextColor(R.id.w_ayah, pal.textPrimary)
            v.setTextColor(R.id.w_ref, pal.accent)
            v.setTextColor(R.id.ay_next, pal.textPrimary)

            val verses = WidgetConfigStore.VERIFIED_VERSES
            val verse = verses[WidgetConfigStore.ayahIndex(context, appWidgetId).mod(verses.size)]
            v.setTextViewText(R.id.w_ayah, "﴿ ${verse.text} ﴾")
            v.setTextViewText(R.id.w_ref, "${verse.ref} • ص ${verse.pageNumber}")

            val code = appWidgetId.coerceAtLeast(0) % 100
            val nextIntent = Intent(context, AyahWidgetProvider::class.java)
                .setAction(ACTION_NEXT)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            val nextPi = PendingIntent.getBroadcast(
                context, 6200 + code, nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            v.setOnClickPendingIntent(R.id.ay_next, nextPi)

            v.setOnClickPendingIntent(
                R.id.w_root,
                WidgetConfigStore.openQuranPagePi(context, 6300 + code, verse.pageNumber)
            )
            return v
        }
    }
}
