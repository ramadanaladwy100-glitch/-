package com.example.data.more

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * ويدجت ترتيلي: ساعة عقارب حقيقية + وقت رقمي + التاريخ الهجري والميلادي
 * + الصلاة القادمة والعداد + الخمس مواقيت، بتحديث كل دقيقة.
 * كل البيانات من مواقيت التطبيق المحفوظة (MoreStore.savePrayerTimes).
 */
class TarteeliClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, build(context, appWidgetManager.getAppWidgetOptions(id)))
        }
        scheduleNextMinute(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        appWidgetManager.updateAppWidget(appWidgetId, build(context, newOptions))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // تحديث الدقيقة: نعيد بناء الويدجت كل دقيقة عشان العقارب والعداد
        try {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, TarteeliClockWidgetProvider::class.java))
            for (id in ids) mgr.updateAppWidget(id, build(context, mgr.getAppWidgetOptions(id)))
        } catch (_: Exception) {
        }
        scheduleNextMinute(context)
    }

    companion object {
        private const val ACTION_TICK = "com.example.action.TARTEELI_WIDGET_TICK"
        private const val REQ_TICK = 7401

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, TarteeliClockWidgetProvider::class.java))
                for (id in ids) mgr.updateAppWidget(id, build(context, mgr.getAppWidgetOptions(id)))
            } catch (_: Exception) {
            }
            scheduleNextMinute(context)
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
            } catch (_: Exception) {
            }
        }

        private fun build(context: Context, options: Bundle?): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_tarteeli_clock)
            val now = Calendar.getInstance()
            val times = MoreStore.loadPrayerTimes(context)

            // الساعة الرقمية
            val hh = if (now.get(Calendar.HOUR) == 0) 12 else now.get(Calendar.HOUR)
            val mm = now.get(Calendar.MINUTE).toString().padStart(2, '0')
            val amPm = if (now.get(Calendar.AM_PM) == Calendar.PM) "م" else "ص"
            v.setTextViewText(R.id.tw_bigtime, "$hh:$mm $amPm")

            // التاريخ الميلادي والهجري
            v.setTextViewText(
                R.id.tw_greg,
                SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar")).format(Date())
            )
            v.setTextViewText(R.id.tw_hijri, hijriToday(context))

            // الصلاة القادمة والعداد
            val five = times.filter { it.first in listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء") }
            val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val next = five.firstOrNull { it.second * 60 + it.third > minutesNow } ?: five.firstOrNull()
            if (next != null) {
                v.setTextViewText(R.id.tw_next, "الصلاة القادمة: ${next.first}")
                val target = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, next.second)
                    set(Calendar.MINUTE, next.third)
                    set(Calendar.SECOND, 0)
                }
                if (!target.after(now)) target.add(Calendar.DAY_OF_YEAR, 1)
                val left = (target.timeInMillis - now.timeInMillis) / 1000
                v.setTextViewText(
                    R.id.tw_countdown,
                    "باقي %d:%02d:%02d".format(left / 3600, (left % 3600) / 60, left % 60)
                )
            }

            // الخمس مواقيت
            val nameIds = intArrayOf(R.id.tw_n1, R.id.tw_n2, R.id.tw_n3, R.id.tw_n4, R.id.tw_n5)
            val timeIds = intArrayOf(R.id.tw_t1, R.id.tw_t2, R.id.tw_t3, R.id.tw_t4, R.id.tw_t5)
            for (i in 0 until 5) {
                val item = five.getOrNull(i)
                if (item != null) {
                    v.setTextViewText(nameIds[i], item.first)
                    v.setTextViewText(timeIds[i], formatTime(item.second, item.third))
                } else {
                    v.setTextViewText(nameIds[i], "")
                    v.setTextViewText(timeIds[i], "—")
                }
            }

            v.setTextViewText(R.id.tw_location, MoreStore.locationLabel(context))
            v.setImageViewBitmap(R.id.tw_clock, clockBitmap(now))
            return v
        }

        private fun formatTime(hour24: Int, minute: Int): String {
            val isPm = hour24 >= 12
            val h = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            return "%d:%02d %s".format(h, minute, if (isPm) "م" else "ص")
        }

        private fun hijriToday(context: Context): String {
            return try {
                val adjust = context.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE)
                    .getInt("hijri_adjust", 0)
                val cal = android.icu.util.IslamicCalendar().apply {
                    calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                    add(android.icu.util.Calendar.DAY_OF_MONTH, adjust)
                }
                val months = HijriUtils.MONTHS_AR
                "${cal.get(android.icu.util.Calendar.DAY_OF_MONTH)} ${months[cal.get(android.icu.util.Calendar.MONTH)]} ${cal.get(android.icu.util.Calendar.YEAR)}هـ"
            } catch (_: Exception) {
                ""
            }
        }

        /** يرسم الساعة العقارب كصورة (RemoteViews مش بتقبل Canvas مباشرة). */
        private fun clockBitmap(now: Calendar): Bitmap {
            val size = 240
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val r = size / 2f
            val center = size / 2f

            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A4630") }
            c.drawCircle(center, center, r - 4, bg)

            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = Color.parseColor("#B8912F")
            }
            c.drawCircle(center, center, r - 6, ring)

            val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 5f
                strokeCap = Paint.Cap.ROUND
                color = Color.parseColor("#E9C86A")
            }
            for (i in 0 until 12) {
                val a = Math.toRadians((i * 30 - 90).toDouble())
                val outer = 0.86f * (r - 6)
                val inner = 0.74f * (r - 6)
                c.drawLine(
                    center + (inner * cos(a)).toFloat(), center + (inner * sin(a)).toFloat(),
                    center + (outer * cos(a)).toFloat(), center + (outer * sin(a)).toFloat(),
                    tick
                )
            }

            val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 8f
                strokeCap = Paint.Cap.ROUND
                color = Color.WHITE
            }
            val red = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 3f
                strokeCap = Paint.Cap.ROUND
                color = Color.parseColor("#E05A4F")
            }
            fun hand(deg: Float, len: Float, paint: Paint) {
                val a = Math.toRadians((deg - 90).toDouble())
                c.drawLine(
                    center, center,
                    center + (len * cos(a)).toFloat(), center + (len * sin(a)).toFloat(),
                    paint
                )
            }
            val hour = now.get(Calendar.HOUR)
            val minute = now.get(Calendar.MINUTE)
            val second = now.get(Calendar.SECOND)
            hand((hour % 12) * 30f + minute * 0.5f, 0.5f * (r - 10), white)
            hand(minute * 6f, 0.72f * (r - 10), white)
            hand(second * 6f, 0.8f * (r - 10), red)

            val hub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E9C86A") }
            c.drawCircle(center, center, 8f, hub)
            return bmp
        }
    }
}
