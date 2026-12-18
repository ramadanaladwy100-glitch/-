package com.example.data.more

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import com.example.R
import com.example.data.notifications.CrashLog
import com.example.data.notifications.SystemAlarm
import java.util.Locale
import java.util.Calendar

/**
 * ويدجت «ساعة ترتيلي» — نفس تصميم المستخدم كخلفية، لكن العناصر اللي بتتغيّر **عناصر حقيقية**
 * مش صورة: AnalogClock بعقارب بتلف، وTextClock بيعرض الوقت بالثانية، وChronometer بيعد تنازلي
 * للصلاة الجاية. التاريخ والصلاة القادمة والمواقيت والمدينة نصوص بتتحدّث من الـprovider
 * (عند فتح التطبيق، وعند تغيّر المواقيت، وبمنبّه تحديث كل ربع ساعة وعند وقت الصلاة الجاية).
 */
class TarteeliClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateOne(context, appWidgetManager, id)
        scheduleRefresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle?
    ) {
        updateOne(context, appWidgetManager, appWidgetId)
        scheduleRefresh(context)
    }

    override fun onEnabled(context: Context) {
        scheduleRefresh(context)
    }

    override fun onDisabled(context: Context) {
        cancelRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAll(context)
    }

    companion object {
        const val ACTION_REFRESH = "com.example.action.TARTEELI_CLOCK_REFRESH"
        private const val REQ_REFRESH = 7601
        private const val REFRESH_EVERY_MS = 15 * 1000L

        /** تحديث كل النسخ الموجودة على الشاشة الرئيسية */
        fun refreshAll(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, TarteeliClockWidgetProvider::class.java))
                for (id in ids) updateOne(context, mgr, id)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/refresh", t)
            }
            scheduleRefresh(context)
        }

        private fun refreshPi(context: Context): PendingIntent {
            val i = Intent(context, TarteeliClockWidgetProvider::class.java).setAction(ACTION_REFRESH)
            return PendingIntent.getBroadcast(
                context, REQ_REFRESH, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /**
         * منبّه التحديث: بيربط نفسه على أقرب حاجة تحصل — إما ربع ساعة، أو وقت الصلاة الجاية.
         * منبّه عادي (مش دقيق) فمش محتاج إذن المنبهات الدقيقة، والعقارب والعدّاد مش محتاجينه أصلًا
         * لأنهم بيتحركوا لوحدهم.
         */
        fun scheduleRefresh(context: Context) {
            try {
                val am = context.getSystemService(AlarmManager::class.java) ?: return
                val now = System.currentTimeMillis()
                var at = now + REFRESH_EVERY_MS
                nextPrayerAt(context)?.let { prayerAt ->
                    if (prayerAt + 1000L in (now + 5000L)..at) at = prayerAt + 1000L
                }
                if (SystemAlarm.exactAllowed(context)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC, at, refreshPi(context))
                } else {
                    am.set(AlarmManager.RTC, at, refreshPi(context))
                }
            } catch (_: Throwable) {
            }
        }

        private fun cancelRefresh(context: Context) {
            try {
                context.getSystemService(AlarmManager::class.java)?.cancel(refreshPi(context))
            } catch (_: Throwable) {
            }
        }

        /** وقت الصلاة الجاية بالميلي ثانية */
        fun nextPrayerAt(context: Context): Long? {
            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            if (times.isEmpty()) return null
            val now = Calendar.getInstance()
            val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val idx = times.indexOfFirst { it.second * 60 + it.third > minutesNow }.let { if (it < 0) 0 else it }
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, times[idx].second)
                set(Calendar.MINUTE, times[idx].third)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        /** خلفية التصميم (بتتحمّل مرة واحدة) */
        private var bg: android.graphics.Bitmap? = null

        private fun background(context: Context): android.graphics.Bitmap? {
            bg?.let { return it }
            return try {
                val opts = android.graphics.BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
                val b = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.tarteeli_clock_bg_rounded, opts)
                bg = b
                b
            } catch (_: Throwable) {
                null
            }
        }

        /**
         * التصميم كله بيترسم على صورة بمقاس الويدجت الحقيقي (بالبكسل)، وكل عنصر مكانه وحجمه
         * نسبة من العرض/الارتفاع — فـ 3×2 و4×2 و5×2 وأي مقاس بيطلع مضبوط.
         */
        private fun render(context: Context, wPx: Int, hPx: Int, wDp: Int): android.graphics.Bitmap? {
            val base = background(context) ?: return null
            val bmp = android.graphics.Bitmap.createBitmap(wPx, hPx, android.graphics.Bitmap.Config.RGB_565)
            val c = android.graphics.Canvas(bmp)
            val dst = android.graphics.Rect(0, 0, wPx, hPx)
            c.drawBitmap(base, null, dst, android.graphics.Paint().apply { isFilterBitmap = true; isAntiAlias = true })

            val gold = android.graphics.Color.parseColor("#E8B93C")
            val cream = android.graphics.Color.parseColor("#F6EBC8")
            val white = android.graphics.Color.WHITE

            fun paint(color: Int, sizePx: Float, bold: Boolean = true) = android.graphics.Paint().apply {
                isAntiAlias = true
                this.color = color
                textSize = sizePx
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.DEFAULT, if (bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
                )
            }

            val now = Calendar.getInstance()
            // عقارب الساعة: مركزها (0.236، 0.334) ونصف قطرها 0.133 من العرض
            val cx = 0.236f * wPx
            val cy = 0.334f * hPx
            val r = 0.128f * wPx
            val handPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = gold
                strokeWidth = (0.018f * wPx).coerceAtLeast(2f)
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            fun hand(angleDeg: Float, len: Float, width: Float) {
                handPaint.strokeWidth = width
                val a = Math.toRadians(angleDeg - 90.0)
                c.drawLine(
                    cx, cy,
                    cx + (len * Math.cos(a)).toFloat(),
                    cy + (len * Math.sin(a)).toFloat(),
                    handPaint
                )
            }
            val minutes = now.get(Calendar.MINUTE)
            val hours = now.get(Calendar.HOUR) % 12
            hand((hours + minutes / 60f) * 30f, r * 0.62f, (0.022f * wPx).coerceAtLeast(3f))
            hand(minutes * 6f, r * 0.88f, (0.016f * wPx).coerceAtLeast(2f))
            hand(now.get(Calendar.SECOND) * 6f, r * 0.92f, (0.008f * wPx).coerceAtLeast(1.5f))

            // النصوص
            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val idx = times.indexOfFirst { it.second * 60 + it.third > minutesNow }.let { if (it < 0) 0 else it }

            val hijri = try {
                val h = HijriUtils.of(now)
                "${h.day} ${HijriUtils.MONTHS_AR[h.month]} ${h.year}هـ"
            } catch (_: Throwable) { "" }

            c.drawText(hijri, 0.555f * wPx, 0.145f * hPx, paint(gold, 0.055f * hPx, false))

            val clockText = String.format(
                Locale.US, "%d:%02d:%02d",
                if (now.get(Calendar.HOUR) == 0) 12 else now.get(Calendar.HOUR),
                now.get(Calendar.MINUTE), now.get(Calendar.SECOND)
            )
            c.drawText(clockText, 0.555f * wPx, 0.335f * hPx, paint(white, 0.098f * hPx))

            if (times.isNotEmpty()) {
                val next = times[idx]
                c.drawText(next.first, 0.50f * wPx, 0.465f * hPx, paint(gold, 0.075f * hPx))
                val remain = (nextPrayerAt(context) ?: System.currentTimeMillis()) - System.currentTimeMillis()
                val secs = (remain / 1000).coerceAtLeast(0)
                val count = String.format(Locale.US, "%d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60)
                c.drawText(count, 0.50f * wPx, 0.565f * hPx, paint(white, 0.062f * hPx))

                // الخمس شرائح في عرض الويدجت ناقص عمود الميدالية على اليمين
                for (i in 0 until 5) {
                    val t = times.getOrNull(i) ?: continue
                    c.drawText(
                        fmt12(t.second, t.third),
                        (0.030f + (i + 0.5f) * 0.152f) * wPx,
                        0.775f * hPx,
                        paint(cream, 0.046f * hPx)
                    )
                }
            } else {
                c.drawText("افتح ترتيلي مرة", 0.50f * wPx, 0.465f * hPx, paint(gold, 0.070f * hPx))
            }
            c.drawText(MoreStore.locationLabel(context), 0.40f * wPx, 0.885f * hPx, paint(gold, 0.046f * hPx))

            // الميدالية بتترسم بس لو في مساحة كافية ليها (من ٢٠٠dp عرض وطالع) — على الأصغر بتتشال
            if (wDp < 200) return bmp
            try {
                val med = android.graphics.BitmapFactory.decodeResource(
                    context.resources, R.drawable.salawat_calligraphy
                )
                if (med != null) {
                    // الشريط الفاضي بين آخر الكروت والإطار السفلي: بناخد أقصى مقاس يسمح بيه
                    val size = (0.085f * wPx).coerceAtMost(0.125f * hPx)
                    val cxM = 0.790f * wPx
                    val cyM = 0.885f * hPx
                    val dstM = android.graphics.RectF(cxM - size / 2f, cyM - size / 2f, cxM + size / 2f, cyM + size / 2f)
                    c.drawBitmap(med, null, dstM, android.graphics.Paint().apply { isFilterBitmap = true; isAntiAlias = true })
                }
            } catch (_: Throwable) {
            }
            return bmp
        }

        private fun updateOne(context: Context, mgr: AppWidgetManager, id: Int) {
            try {
                val v = RemoteViews(context.packageName, R.layout.widget_tarteeli_clock)
                val opts = try { mgr.getAppWidgetOptions(id) } catch (_: Throwable) { null }
                val density = context.resources.displayMetrics.density
                val wDp = (opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0).let { if (it in 100..800) it else 250 }
                val hDp = (opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 0).let { if (it in 60..600) it else 180 }
                val wPx = (wDp * density).toInt().coerceIn(120, 1600)
                val hPx = (hDp * density).toInt().coerceIn(90, 1200)
                render(context, wPx, hPx, wDp)?.let { v.setImageViewBitmap(R.id.tw_image, it) }

                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                if (launch != null) {
                    v.setOnClickPendingIntent(
                        R.id.tw_root,
                        PendingIntent.getActivity(context, 461, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    )
                }
                val salawat = Intent(context, com.example.MainActivity::class.java)
                    .putExtra("open_more", "SALAWAT")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                if (wDp >= 200) {
                    v.setOnClickPendingIntent(
                        R.id.tw_medallion,
                        PendingIntent.getActivity(context, 462, salawat, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    )
                }
                mgr.updateAppWidget(id, v)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/update", t)
            }
        }

        private fun fmt12(hour24: Int, minute: Int): String {
            val h = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val suffix = if (hour24 >= 12) "م" else "ص"
            return "$h:" + minute.toString().padStart(2, '0') + " " + suffix
        }
    }
}
