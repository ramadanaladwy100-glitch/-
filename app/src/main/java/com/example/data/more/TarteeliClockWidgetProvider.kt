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
         * كل الإحداثيات مقيسة من صورة الخلفية نفسها (1100×733) بعد ما اتظبطت هوامش الشرائح.
         */
        private fun render(context: Context, wPx: Int, hPx: Int, wDp: Int, hDp: Int): android.graphics.Bitmap? {
            // المقاسات الصغيرة (3×2 وأصغر) ليها تصميم مختصر لوحده — التصميم الكبير بيتزنق فيها
            if (hDp < 135 || wDp < 185) return renderCompact(context, wPx, hPx)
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
            // عقارب الساعة: مركزها ونصف قطرها من صورة الخلفية
            val cx = 0.2227f * wPx
            val cy = 0.338f * hPx
            val r = 0.1265f * wPx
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

            c.drawText(hijri, 0.549f * wPx, 0.145f * hPx, paint(gold, 0.055f * hPx, false))

            val clockText = String.format(
                Locale.US, "%d:%02d:%02d",
                if (now.get(Calendar.HOUR) == 0) 12 else now.get(Calendar.HOUR),
                now.get(Calendar.MINUTE), now.get(Calendar.SECOND)
            )
            c.drawText(clockText, 0.549f * wPx, 0.335f * hPx, paint(white, 0.098f * hPx))

            if (times.isNotEmpty()) {
                val next = times[idx]
                // اسم الصلاة جوه البطاقة اللي جنب أيقونة الجامع، والعدّاد جوه البطاقة اللي تحتها
                c.drawText(next.first, 0.574f * wPx, 0.497f * hPx, paint(gold, 0.075f * hPx))
                val remain = (nextPrayerAt(context) ?: System.currentTimeMillis()) - System.currentTimeMillis()
                val secs = (remain / 1000).coerceAtLeast(0)
                val count = String.format(Locale.US, "%d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60)
                c.drawText(count, 0.527f * wPx, 0.565f * hPx, paint(white, 0.062f * hPx))

                // الخمس شرائح: كل وقت في نص شريحته بالظبط (المراكز مقيسة من الخلفية).
                // الصف في التصميم متقري من اليمين: الفجر في أقصى اليمين، فالترتيب معكوس.
                val chipCentres = floatArrayOf(0.8582f, 0.6777f, 0.4977f, 0.3155f, 0.1327f)
                for (i in 0 until 5) {
                    val t = times.getOrNull(i) ?: continue
                    c.drawText(
                        fmt12(t.second, t.third),
                        chipCentres[i] * wPx,
                        0.805f * hPx,
                        paint(cream, 0.046f * hPx)
                    )
                }
            } else {
                c.drawText("افتح ترتيلي مرة", 0.527f * wPx, 0.465f * hPx, paint(gold, 0.070f * hPx))
            }
            c.drawText(MoreStore.locationLabel(context), 0.461f * wPx, 0.946f * hPx, paint(gold, 0.046f * hPx))
            return bmp
        }

        /**
         * التصميم المختصر للمقاسات الصغيرة (3×2 وأصغر): نفس خلفية التصميم الكبير بنفس الإطار والجامع،
         * وعليها طبقة تعتيم خفيفة عشان النصوص تبان، ونفس العقارب على المينا، والوقت والعدّاد مع اسم
         * الصلاة الجاية، والخمس شرائح. مفيش بطاقة «الصلاة القادمة» ولا شريط مدينة لأنهم بيتزنقوا.
         */
        private fun renderCompact(context: Context, wPx: Int, hPx: Int): android.graphics.Bitmap {
            val bmp = android.graphics.Bitmap.createBitmap(wPx, hPx, android.graphics.Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(bmp)
            val gold = android.graphics.Color.parseColor("#E8B93C")
            val cream = android.graphics.Color.parseColor("#F6EBC8")
            val white = android.graphics.Color.WHITE

            val base = background(context)
            if (base != null) {
                c.drawBitmap(
                    base, null, android.graphics.Rect(0, 0, wPx, hPx),
                    android.graphics.Paint().apply { isFilterBitmap = true; isAntiAlias = true }
                )
                // تعتيم خفيف: الرسم والإطار باينين، والنص يبان فوقهم
                c.drawRect(
                    0f, 0f, wPx.toFloat(), hPx.toFloat(),
                    android.graphics.Paint().apply { color = 0x5E06110D }
                )
                // عقارب الساعة فوق المينا اللي في الخلفية — عشان ما تبقاش مينا فاضية
                val nowH = Calendar.getInstance()
                val hcx = 0.2227f * wPx
                val hcy = 0.338f * hPx
                val hr = 0.1265f * wPx
                val hp = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = gold
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }
                fun handAt(angleDeg: Float, len: Float, width: Float) {
                    hp.strokeWidth = width
                    val a = Math.toRadians(angleDeg - 90.0)
                    c.drawLine(hcx, hcy, hcx + (len * Math.cos(a)).toFloat(), hcy + (len * Math.sin(a)).toFloat(), hp)
                }
                val hMin = nowH.get(Calendar.MINUTE)
                handAt(((nowH.get(Calendar.HOUR) % 12) + hMin / 60f) * 30f, hr * 0.62f, (0.022f * wPx).coerceAtLeast(2f))
                handAt(hMin * 6f, hr * 0.88f, (0.016f * wPx).coerceAtLeast(1.5f))
                handAt(nowH.get(Calendar.SECOND) * 6f, hr * 0.92f, (0.008f * wPx).coerceAtLeast(1f))
            } else {
                val rx = 0.104f * wPx
                val ry = 0.104f * hPx
                c.drawRoundRect(
                    android.graphics.RectF(0f, 0f, wPx.toFloat(), hPx.toFloat()), rx, ry,
                    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        shader = android.graphics.LinearGradient(
                            0f, 0f, 0f, hPx.toFloat(),
                            android.graphics.Color.parseColor("#17503F"),
                            android.graphics.Color.parseColor("#05100C"),
                            android.graphics.Shader.TileMode.CLAMP
                        )
                    }
                )
            }

            fun paint(color: Int, sizePx: Float, align: android.graphics.Paint.Align = android.graphics.Paint.Align.CENTER) =
                android.graphics.Paint().apply {
                    isAntiAlias = true
                    this.color = color
                    textSize = sizePx
                    textAlign = align
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    setShadowLayer((0.010f * hPx).coerceAtLeast(2f), 0f, (0.006f * hPx).coerceAtLeast(1f), 0xC4000000.toInt())
                }

            val now = Calendar.getInstance()
            val clockText = String.format(
                Locale.US, "%d:%02d:%02d",
                if (now.get(Calendar.HOUR) == 0) 12 else now.get(Calendar.HOUR),
                now.get(Calendar.MINUTE), now.get(Calendar.SECOND)
            )
            val pClock = paint(white, 0.235f * hPx)
            fitToWidth(pClock, clockText, 0.90f * wPx)
            c.drawText(clockText, wPx / 2f, 0.31f * hPx, pClock)

            val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }
            val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val idx = times.indexOfFirst { it.second * 60 + it.third > minutesNow }.let { if (it < 0) 0 else it }

            if (times.isNotEmpty()) {
                val next = times[idx]
                val remain = (nextPrayerAt(context) ?: System.currentTimeMillis()) - System.currentTimeMillis()
                val secs = (remain / 1000).coerceAtLeast(0)
                val count = String.format(Locale.US, "%d:%02d:%02d", secs / 3600, (secs % 3600) / 60, secs % 60)
                val pName = paint(gold, 0.150f * hPx, android.graphics.Paint.Align.RIGHT)
                val pCount = paint(white, 0.150f * hPx, android.graphics.Paint.Align.LEFT)
                val nameW = pName.measureText(next.first)
                val countW = pCount.measureText(count)
                val gap = 0.030f * wPx
                val shrink = ((0.92f * wPx) / (nameW + gap + countW)).coerceAtMost(1f)
                if (shrink < 1f) {
                    pName.textSize *= shrink
                    pCount.textSize *= shrink
                }
                val nameW2 = pName.measureText(next.first)
                val countW2 = pCount.measureText(count)
                val gap2 = gap * shrink
                val total2 = nameW2 + gap2 + countW2
                val x0 = (wPx - total2) / 2f
                val baseline = 0.545f * hPx
                // بالعربي: اسم الصلاة على اليمين والعدّاد على الشمال
                c.drawText(count, x0, baseline, pCount)
                c.drawText(next.first, x0 + countW2 + gap2 + nameW2, baseline, pName)
            }

            // الخمس شرائح فوق مكان كروت التصميم بالظبط، من اليمين للشمال: الفجر يمين والعشاء شمال
            val cardLefts = floatArrayOf(0.049f, 0.231f, 0.414f, 0.595f, 0.775f)
            val cardRights = floatArrayOf(0.216f, 0.400f, 0.581f, 0.762f, 0.942f)
            val top = 0.578f * hPx
            val bottom = 0.876f * hPx
            val cardH = bottom - top
            val cardPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = android.graphics.Color.parseColor("#0B2A20")
            }
            val cardStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = gold
                strokeWidth = (0.006f * hPx).coerceAtLeast(1f)
            }
            val cardR = 0.030f * wPx
            for (i in 0 until 5) {
                val slot = 4 - i
                val left = cardLefts[slot] * wPx
                val right = cardRights[slot] * wPx
                val cardW = right - left
                val rect = android.graphics.RectF(left, top, right, bottom)
                c.drawRoundRect(rect, cardR, cardR, cardPaint)
                c.drawRoundRect(rect, cardR, cardR, cardStroke)
                val t = times.getOrNull(i) ?: continue
                val pN = paint(cream, 0.066f * hPx)
                val pT = paint(cream, 0.072f * hPx)
                fitToWidth(pN, t.first, 0.86f * cardW)
                val label = fmt12(t.second, t.third)
                fitToWidth(pT, label, 0.86f * cardW)
                c.drawText(t.first, left + cardW / 2f, top + 0.40f * cardH, pN)
                c.drawText(label, left + cardW / 2f, top + 0.84f * cardH, pT)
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
                render(context, wPx, hPx, wDp, hDp)?.let { v.setImageViewBitmap(R.id.tw_image, it) }

                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                if (launch != null) {
                    v.setOnClickPendingIntent(
                        R.id.tw_root,
                        PendingIntent.getActivity(context, 461, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    )
                }
                mgr.updateAppWidget(id, v)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/update", t)
            }
        }

        /** يصغّر النص لو أعرض من المساحة المتاحة (عشان ما يتعداش حدود الكارت في أي مقاس) */
        private fun fitToWidth(p: android.graphics.Paint, text: String, maxWidth: Float) {
            val w = p.measureText(text)
            if (w > maxWidth && w > 0f) p.textSize = p.textSize * (maxWidth / w)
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
