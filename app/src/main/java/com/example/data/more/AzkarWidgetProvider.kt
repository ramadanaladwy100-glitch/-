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
 * ويدجت الأذكار اليومية التفاعلي:
 * - يعرض أذكار الصباح والمساء والتسبيح الصحيحة مع عدد التكرار ومصدر كل ذكر.
 * - زر «سبّح» يزيد العدّاد مباشرة من الشاشة الرئيسية وينتقل تلقائيًا للذكر التالي عند إتمام العدد.
 * - زر «التالي» للانتقال اليدوي للذكر التالي، مستقل لكل ويدجت.
 */
class AzkarWidgetProvider : AppWidgetProvider() {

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
        val action = intent.action
        if (action == ACTION_NEXT || action == ACTION_COUNT) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val mgr = AppWidgetManager.getInstance(context)
            val targets = if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                intArrayOf(id)
            } else {
                mgr.getAppWidgetIds(ComponentName(context, AzkarWidgetProvider::class.java))
            }
            val pool = WidgetConfigStore.currentAzkarPool()
            targets.forEach { wid ->
                val (idx, cnt) = WidgetConfigStore.azkarState(context, wid)
                val safeIdx = idx.mod(pool.size)
                val targetCount = pool[safeIdx].targetCount.coerceAtLeast(1)
                if (action == ACTION_NEXT) {
                    WidgetConfigStore.setAzkarState(context, wid, (safeIdx + 1).mod(pool.size), 0)
                } else {
                    val nextCnt = cnt + 1
                    if (nextCnt >= targetCount) {
                        WidgetConfigStore.setAzkarState(context, wid, (safeIdx + 1).mod(pool.size), 0)
                    } else {
                        WidgetConfigStore.setAzkarState(context, wid, safeIdx, nextCnt)
                    }
                }
                mgr.updateAppWidget(wid, build(context, wid))
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_NEXT = "com.example.action.AZKAR_WIDGET_NEXT"
        const val ACTION_COUNT = "com.example.action.AZKAR_WIDGET_COUNT"

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, AzkarWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, id))
            } catch (_: Throwable) {}
        }

        fun build(context: Context, appWidgetId: Int = 0): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_azkar)
            val cfg = WidgetConfigStore.load(context, appWidgetId, WidgetConfigStore.TYPE_AZKAR)
            val pal = WidgetConfigStore.resolveColor(context, cfg.colorTheme)

            v.setImageViewBitmap(R.id.az_bg, WidgetCanvasArt.renderCardBackground(context, 760, 420, cfg, 24f))
            v.setTextColor(R.id.az_title, pal.accent)
            v.setTextColor(R.id.az_next, pal.textPrimary)
            v.setTextColor(R.id.az_text, pal.textPrimary)
            v.setTextColor(R.id.az_ref, pal.textSecondary)
            v.setTextColor(R.id.az_count_btn, pal.accent)

            val pool = WidgetConfigStore.currentAzkarPool()
            val (rawIdx, rawCnt) = WidgetConfigStore.azkarState(context, appWidgetId)
            val entry = pool[rawIdx.mod(pool.size)]
            val cnt = rawCnt.coerceIn(0, entry.targetCount)

            v.setTextViewText(R.id.az_title, entry.group)
            v.setTextViewText(R.id.az_text, entry.text)
            v.setTextViewText(R.id.az_ref, entry.source)
            v.setTextViewText(R.id.az_count_btn, "سبّح • $cnt / ${entry.targetCount}")

            val code = appWidgetId.coerceAtLeast(0) % 100
            val nextPi = PendingIntent.getBroadcast(
                context, 7300 + code,
                Intent(context, AzkarWidgetProvider::class.java)
                    .setAction(ACTION_NEXT)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val countPi = PendingIntent.getBroadcast(
                context, 7400 + code,
                Intent(context, AzkarWidgetProvider::class.java)
                    .setAction(ACTION_COUNT)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            v.setOnClickPendingIntent(R.id.az_next, nextPi)
            v.setOnClickPendingIntent(R.id.az_count_btn, countPi)
            v.setOnClickPendingIntent(R.id.az_header, WidgetConfigStore.openAzkarPi(context, 7500 + code))
            v.setOnClickPendingIntent(R.id.az_text, WidgetConfigStore.openAzkarPi(context, 7500 + code))
            return v
        }
    }
}
