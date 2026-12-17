package com.example.data.more

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.data.notifications.CrashLog
import com.example.ui.clock.TarteeliClockDesign
import java.util.Calendar

/**
 * ويدجت ترتيلي بالتصميم اللي المستخدم بعته: نفس الصورة، بس الوقت والتاريخ والمواقيت حية.
 * بيرسم الصورة كلها بكود واحد (TarteeliClockDesign) عشان الشكل يبقى مطابق للشاشة اللي جوه التطبيق.
 */
class TarteeliClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateOne(context, appWidgetManager, id)
        scheduleNextMinute(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        updateOne(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // تحديث الدقيقة: نعيد الرسم كل دقيقة عشان العقارب والعداد
        try {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, TarteeliClockWidgetProvider::class.java))
            for (id in ids) updateOne(context, mgr, id)
        } catch (t: Throwable) {
            CrashLog.record(context, "widget/tick", t)
        }
        scheduleNextMinute(context)
    }

    companion object {
        private const val ACTION_TICK = "com.example.action.TARTEELI_WIDGET_TICK"
        private const val REQ_TICK = 7401

        /** أقصى عرض للصورة: أكبر من كده بيعدّي حد حجم الصورة في RemoteViews */
        private const val MAX_BITMAP_WIDTH = 620

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, TarteeliClockWidgetProvider::class.java))
                for (id in ids) updateOne(context, mgr, id)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/refresh", t)
            }
            scheduleNextMinute(context)
        }

        private fun updateOne(context: Context, mgr: AppWidgetManager, id: Int) {
            try {
                val density = context.resources.displayMetrics.density
                val options = try { mgr.getAppWidgetOptions(id) } catch (_: Throwable) { Bundle() }
                val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW)
                val widthDp = maxOf(minW, maxW).coerceAtLeast(180)
                val widthPx = (widthDp * density).toInt().coerceIn(240, MAX_BITMAP_WIDTH)

                val model = model(context)
                val bitmap = TarteeliClockDesign.render(context, widthPx, model)
                val views = RemoteViews(context.packageName, R.layout.widget_tarteeli_clock)
                if (bitmap != null) views.setImageViewBitmap(R.id.tw_design, bitmap)
                views.setOnClickPendingIntent(R.id.tw_root, openApp(context))
                mgr.updateAppWidget(id, views)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/update", t)
            }
        }

        /** بيجهّز القيم الحية من مواقيت التطبيق المحفوظة. */
        fun model(context: Context): TarteeliClockDesign.Model {
            val now = Calendar.getInstance()
            val all = MoreStore.loadPrayerTimes(context)
            val wanted = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
            val five = wanted.mapNotNull { name -> all.firstOrNull { it.first == name } }
            val next = TarteeliClockDesign.nextPrayer(five, now)
            val hijri = try {
                val h = HijriUtils.of(now)
                "${h.day} ${HijriUtils.MONTHS_AR[h.month]} ${h.year}هـ"
            } catch (_: Throwable) {
                ""
            }
            return TarteeliClockDesign.Model(
                hour24 = now.get(Calendar.HOUR_OF_DAY),
                minute = now.get(Calendar.MINUTE),
                second = now.get(Calendar.SECOND),
                gregorian = TarteeliClockDesign.gregorian(now),
                hijri = hijri,
                nextName = next?.first ?: "",
                countdown = TarteeliClockDesign.countdownText(next, now),
                times = five.map {
                    TarteeliClockDesign.formatTime(it.second, it.third) to TarteeliClockDesign.amPm(it.second)
                },
                city = MoreStore.locationLabel(context)
            )
        }

        private fun openApp(context: Context): PendingIntent {
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent().setClassName(context.packageName, "com.example.MainActivity")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context, 0, launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun scheduleNextMinute(context: Context) {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val pi = PendingIntent.getBroadcast(
                    context,
                    REQ_TICK,
                    Intent(context, TarteeliClockWidgetProvider::class.java).setAction(ACTION_TICK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val next = System.currentTimeMillis() / 60000 * 60000 + 60000 + 500
                am.set(AlarmManager.RTC, next, pi)
            } catch (_: Throwable) {
            }
        }
    }
}
