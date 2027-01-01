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
open class TarteeliClockWidgetProvider : AppWidgetProvider() {

    /** الويدجت بياخد شكل الثيمة المختارة في التطبيق (قرمزي دلوقتي، وغيره لاحقًا) */
    val crimson: Boolean get() = true

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateOne(context, appWidgetManager, id, themeIsCrimson(context), javaClass)
        scheduleRefresh(context, javaClass)
        scheduleTick(context, cls = javaClass)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle?
    ) {
        updateOne(context, appWidgetManager, appWidgetId, themeIsCrimson(context), javaClass)
        scheduleRefresh(context, javaClass)
    }

    override fun onEnabled(context: Context) {
        scheduleRefresh(context, javaClass)
        scheduleTick(context, cls = javaClass)
    }

    override fun onDisabled(context: Context) {
        cancelRefresh(context, javaClass)
        stopTicking(context, javaClass)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // أي تغيير في ساعة النظام أو منطقتها أو التاريخ أو اللغة لازم يعيد الرسم فورًا،
        // مش يستنى منبّه التحديث الجاي — ده اللي كان بيخلي الويدجت واقف على وقت قديم.
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_LOCALE_CHANGED -> refreshAll(context, javaClass)
            // عقرب الثواني: إعادة رسم كل ثانية والشاشة مفتوحة، وتوقف أول ما تقفل
            ACTION_TICK -> {
                if (screenOn(context)) {
                    updateAll(context, javaClass)
                    scheduleTick(context, TICK_MS, javaClass)
                } else {
                    stopTicking(context, javaClass)
                }
            }
            Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                updateAll(context, javaClass)
                scheduleTick(context, TICK_MS, javaClass)
            }
            Intent.ACTION_SCREEN_OFF -> {
                stopTicking(context, javaClass)
                updateAll(context, javaClass)
                scheduleRefresh(context, javaClass)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.example.action.TARTEELI_CLOCK_REFRESH"
        const val ACTION_TICK = "com.example.action.TARTEELI_CLOCK_TICK"
        private const val REQ_TICK = 7602

        /** دقة عقرب الثواني */
        private const val TICK_MS = 1000L

        /** الثيمة المختارة في التطبيق: قرمزي؟ (نفس المفتاح اللي التطبيق بيحفظ فيه) */
        fun themeIsCrimson(context: Context): Boolean = try {
            context.getSharedPreferences("tarteeli_app", Context.MODE_PRIVATE)
                .getString("app_theme", "emerald") == "crimson"
        } catch (_: Throwable) {
            false
        }

        private fun screenOn(context: Context): Boolean = try {
            context.getSystemService(android.os.PowerManager::class.java)?.isInteractive ?: true
        } catch (_: Throwable) {
            true
        }

        private fun tickPi(context: Context, cls: Class<*> = TarteeliClockWidgetProvider::class.java): PendingIntent {
            val i = Intent(context, cls).setAction(ACTION_TICK)
            return PendingIntent.getBroadcast(
                context, REQ_TICK, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /** يعيد رسم الويدجت بس، من غير ما يلمس منبّه الدقيقة */
        private fun updateAll(context: Context, cls: Class<*>) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
                for (id in ids) updateOne(context, mgr, id, themeIsCrimson(context), cls)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/tick", t)
            }
        }

        /** التكة الجاية — للأجهزة الأقدم من أندرويد 12 فقط؛ على أندرويد 12+ يحرّك اللانشر عقرب الثواني أصليًا بدون إيقاظ المعالج */
        fun scheduleTick(context: Context, delayMs: Long = TICK_MS, cls: Class<*> = TarteeliClockWidgetProvider::class.java) {
            if (Build.VERSION.SDK_INT >= 31) {
                stopTicking(context, cls)
                return
            }
            if (!screenOn(context)) return
            try {
                val am = context.getSystemService(AlarmManager::class.java) ?: return
                val at = System.currentTimeMillis() + delayMs
                if (SystemAlarm.exactAllowed(context)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, tickPi(context, cls))
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, at, tickPi(context, cls))
                }
            } catch (_: Throwable) {
            }
        }

        fun stopTicking(context: Context, cls: Class<*> = TarteeliClockWidgetProvider::class.java) {
            try {
                context.getSystemService(AlarmManager::class.java)?.cancel(tickPi(context, cls))
            } catch (_: Throwable) {
            }
        }
        private const val REQ_REFRESH = 7601
        /** على الأجهزة اللي فيها الوقت والعدّاد عناصر حيّة، الصورة محتاجة تتحدّث بس لما
         *  تتغيّر الصلاة الجاية أو التاريخ — فمش لازم نصحّي المعالج كل ربع دقيقة. */
        /** الويدجت الحيّ بيرسم نفسه على رأس كل دقيقة (عقارب الساعة والدقيقة محتاجة دقيقة بالظبط)،
         *  والنسخة القديمة اللي فيها عقرب ثواني محتاجة ربع دقيقة. */
        private val REFRESH_EVERY_MS: Long
            get() = if (Build.VERSION.SDK_INT >= 31) 60 * 1000L else 15 * 1000L

        /** تحديث كل النسخ الموجودة على الشاشة الرئيسية */
        fun refreshAll(context: Context, cls: Class<*> = TarteeliClockWidgetProvider::class.java) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
                for (id in ids) updateOne(context, mgr, id, themeIsCrimson(context), cls)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/refresh", t)
            }
            scheduleRefresh(context, cls)
        }

        private fun refreshPi(context: Context, cls: Class<*> = TarteeliClockWidgetProvider::class.java): PendingIntent {
            val i = Intent(context, cls).setAction(ACTION_REFRESH)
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
        fun scheduleRefresh(context: Context, cls: Class<*> = TarteeliClockWidgetProvider::class.java) {
            try {
                val am = context.getSystemService(AlarmManager::class.java) ?: return
                val now = System.currentTimeMillis()
                val nextPrayer = nextPrayerAt(context)
                // الشاشة مقفولة: لا نصحّي المعالج كل دقيقة بأمر setExactAndAllowWhileIdle لأن أجهزة
                // itel/Transsion بتحجب منبهات التطبيقات كثيرة الاستيقاظ! نصحّيه مرة واحدة فقط عند الصلاة القادمة.
                if (!screenOn(context)) {
                    if (nextPrayer != null && nextPrayer + 1000L > now + 5000L) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextPrayer + 1000L, refreshPi(context, cls))
                    } else {
                        cancelRefresh(context, cls)
                    }
                    return
                }
                // على رأس الدقيقة بالظبط والشاشة مفتوحة
                var at = if (Build.VERSION.SDK_INT >= 31) {
                    (now / 60_000L + 1) * 60_000L
                } else {
                    now + REFRESH_EVERY_MS
                }
                nextPrayer?.let { prayerAt ->
                    if (prayerAt + 1000L in (now + 5000L)..at) at = prayerAt + 1000L
                }
                if (SystemAlarm.exactAllowed(context)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, refreshPi(context, cls))
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, refreshPi(context, cls))
                }
            } catch (_: Throwable) {
            }
        }

        private fun cancelRefresh(context: Context, cls: Class<*> = TarteeliClockWidgetProvider::class.java) {
            try {
                context.getSystemService(AlarmManager::class.java)?.cancel(refreshPi(context, cls))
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

        /** خلفية المقاس الصغير: نفس الرسم والإطار، من غير مينا الساعة ولا بطاقات التصميم */
        private var bgCompact: android.graphics.Bitmap? = null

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

        private fun backgroundCompact(context: Context): android.graphics.Bitmap? {
            bgCompact?.let { return it }
            return try {
                val opts = android.graphics.BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
                val b = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.tarteeli_clock_bg_compact, opts)
                bgCompact = b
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

                // سطر «صلّ على النبي ﷺ» — بخط عربي مضمون إنه بيرسم رمز ﷺ (U+FDFA)
                val salPaint = paint(gold, 0.052f * hPx, false).apply {
                    androidx.core.content.res.ResourcesCompat.getFont(context, R.font.amiri)?.let { typeface = it }
                }
                c.drawText("صلّ على النبي ﷺ", 0.527f * wPx, 0.668f * hPx, salPaint)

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
         * التصميم المختصر للمقاسات الصغيرة (3×2 وأصغر): نفس الإطار الذهبي ونفس رسم الجامع، لكن من غير
         * مينا الساعة ولا بطاقات التصميم الداخلية (اتشالوا من نسخة الخلفية tarteeli_clock_bg_compact)،
         * وعليها تعتيم ناعم تحت النصوص بس. الوقت والعدّاد مع اسم الصلاة الجاية والخمس شرائح — بنفس
         * تخطيط المقاس الصغير المعتمد. مفيش بطاقة «الصلاة القادمة» ولا مينا ولا عقارب.
         */
        private fun renderCompact(context: Context, wPx: Int, hPx: Int): android.graphics.Bitmap {
            val bmp = android.graphics.Bitmap.createBitmap(wPx, hPx, android.graphics.Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(bmp)
            val gold = android.graphics.Color.parseColor("#E8B93C")
            val cream = android.graphics.Color.parseColor("#F6EBC8")
            val white = android.graphics.Color.WHITE

            val base = backgroundCompact(context)
            if (base != null) {
                c.drawBitmap(
                    base, null, android.graphics.Rect(0, 0, wPx, hPx),
                    android.graphics.Paint().apply { isFilterBitmap = true; isAntiAlias = true }
                )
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

        /**
         * الرسمة الكبيرة بقت من نفس كود كارت التطبيق (TarteeliClockDesign) — مش نسخة تانية،
         * فالشكل والألوان والخط واحد في الاتنين. بنكبّرها لتملا مقاس الويدجت (قص من الزيادة).
         */
        /** نسبة عرض صورة خط «صلى الله عليه» لارتفاعها (434×540) — بنحافظ عليها فمفيش تمطيط */
        private const val SALAWAT_ASPECT = 434f / 540f

        /** إطار التصميم جوه مستطيل الويدجت + مكان الميدالية، عشان الدوس يقع على الرسمة بالظبط */
        internal data class DesignFrame(
            val bitmap: android.graphics.Bitmap,
            val design: android.graphics.RectF,
            val medallion: android.graphics.RectF
        )

        /**
         * التصميم كله (بالإطار والزخرفة) بيترسم متناسب مع مستطيل الويدجت اللي اللانشر بيديه فعلاً:
         * بنحسب النسبة ونكبّر/نصغّر بالحفاظ عليها، والفراغ اللي حواليه بيتملا بلون الخلفية نفسه،
         * فمافيش قص ولا حواف مقطوعة على أي مقاس. الميدالية بتترسم جوه التصميم نفسه.
         */
        internal fun renderDesignFrame(
            context: Context,
            wPx: Int,
            hPx: Int,
            live: Boolean = false,
            crimson: Boolean = false
        ): DesignFrame? {
            return try {
                val now = Calendar.getInstance()
                val times = MoreStore.loadPrayerTimes(context).filter { it.first != "الشروق" }.take(5)
                val next = com.example.ui.clock.TarteeliClockDesign.nextPrayer(times, now)
                val hijri = try {
                    val h = HijriUtils.of(now)
                    "${h.day} ${HijriUtils.MONTHS_AR[h.month]} ${h.year}هـ"
                } catch (_: Throwable) { "" }
                val model = com.example.ui.clock.TarteeliClockDesign.Model(
                    hour24 = now.get(Calendar.HOUR_OF_DAY),
                    minute = now.get(Calendar.MINUTE),
                    second = now.get(Calendar.SECOND),
                    gregorian = com.example.ui.clock.TarteeliClockDesign.gregorian(now),
                    hijri = hijri,
                    nextName = next?.first ?: "",
                    countdown = com.example.ui.clock.TarteeliClockDesign.countdownText(next, now),
                    times = times.map {
                        com.example.ui.clock.TarteeliClockDesign.formatTime(it.second, it.third) to
                            com.example.ui.clock.TarteeliClockDesign.amPm(it.second)
                    },
                    city = MoreStore.locationLabel(context)
                )
                // تشخيص مؤقت: بنسجّل مدخلات الرسم (الوقت، المواقيت، الصلاة الجاية والعداد)
                try {
                    android.util.Log.i(
                        "WidgetProbe",
                        "RENDER now=" + now.timeInMillis + " " + wPx + "x" + hPx +
                            " next=" + model.nextName + " cd=" + model.countdown +
                            " times=" + times.joinToString(" | ") { it.first + " " + it.second + ":" + it.third }
                    )
                } catch (_: Throwable) {
                }
                val design = com.example.ui.clock.TarteeliClockDesign.render(context, wPx, model, live, crimson) ?: return null
                val out = android.graphics.Bitmap.createBitmap(wPx, hPx, android.graphics.Bitmap.Config.ARGB_8888)
                val c = android.graphics.Canvas(out)
                // خلفية المستطيل كله بلون التصميم الداخلي (مش قص للتصميم)
                c.drawRect(
                    0f, 0f, wPx.toFloat(), hPx.toFloat(),
                    android.graphics.Paint().apply {
                        shader = android.graphics.LinearGradient(
                            0f, 0f, 0f, hPx.toFloat(),
                            android.graphics.Color.parseColor("#123028"),
                            android.graphics.Color.parseColor("#07160F"),
                            android.graphics.Shader.TileMode.CLAMP
                        )
                    }
                )
                val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                // نسبة التصميم محفوظة، والهامش الآمن بقى ١٪ بدل ٦٪ فالكارت بيملا الخانة
                val safe = 0.99f
                val scale = minOf(wPx.toFloat() / design.width, hPx.toFloat() / design.height) * safe
                val dw = design.width * scale
                val dh = design.height * scale
                val dx = (wPx - dw) / 2f
                val dy = (hPx - dh) / 2f
                // الفراغ اللي حوالين التصميم (لما نسبة خانة اللانشر مش نسبة الرسمة) كان بيبان
                // فراغ سادة. بقى بيتملا بنفس التصميم مكبّر ومموّه + تعتيم، فالشكل كامل من الحرف للحرف.
                if (dw < wPx - 2f || dh < hPx - 2f) {
                    try {
                        val coverScale = maxOf(wPx.toFloat() / design.width, hPx.toFloat() / design.height)
                        val sw = (design.width * coverScale / 14f).toInt().coerceIn(16, 512)
                        val sh = (design.height * coverScale / 14f).toInt().coerceIn(16, 512)
                        val small = android.graphics.Bitmap.createScaledBitmap(design, sw, sh, true)
                        c.drawBitmap(small, null, android.graphics.RectF(0f, 0f, wPx.toFloat(), hPx.toFloat()), paint)
                        if (small !== design) small.recycle()
                        c.drawRect(
                            0f, 0f, wPx.toFloat(), hPx.toFloat(),
                            android.graphics.Paint().apply { color = 0xB4000000.toInt() }
                        )
                    } catch (_: Throwable) {
                    }
                }
                c.drawBitmap(design, null, android.graphics.RectF(dx, dy, dx + dw, dy + dh), paint)
                // الصلاة على النبي في ركن التصميم نفسه: فوق يمين، جوه الإطار.
                // دي صورة الخط اللي رمضان بعتها (خط «صلى الله عليه» أبيض على شفاف)،
                // وبتترسم بنسبتها من غير تمطيط، بارتفاع مناسب ومش لازقة في الحواف.
                val salH = 0.26f * dh
                val salW = salH * SALAWAT_ASPECT
                val mx = dx + dw - salW - 0.06f * dw
                val my = dy + 0.06f * dh
                val medRect = android.graphics.RectF(mx, my, mx + salW, my + salH)
                try {
                    val sal = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.salawat_widget_line)
                    if (sal != null) {
                        c.drawBitmap(sal, null, medRect, paint)
                        sal.recycle()
                    }
                } catch (_: Throwable) {
                }
                design.recycle()
                DesignFrame(out, android.graphics.RectF(dx, dy, dx + dw, dy + dh), medRect)
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/design", t)
                null
            }
        }

        internal fun renderDesign(context: Context, wPx: Int, hPx: Int): android.graphics.Bitmap? =
            renderDesignFrame(context, wPx, hPx)?.bitmap

        private fun updateOne(
            context: Context,
            mgr: AppWidgetManager,
            id: Int,
            crimson: Boolean = false,
            cls: Class<*> = TarteeliClockWidgetProvider::class.java
        ) {
            try {
                val opts = try { mgr.getAppWidgetOptions(id) } catch (_: Throwable) { null }
                val density = context.resources.displayMetrics.density
                // بناخد أقصى مقاس اللانشر بيديه (أقرب للخلية الحقيقية) بدل الأدنى،
                // وإلا الصورة بتتمطّط على الخلية الحقيقية والعناصر تلمس الكادر
                val maxW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH) ?: 0
                val maxH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
                val minW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
                val minH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 0
                val wDp = (if (maxW in 120..900) maxW else minW).let { if (it in 100..900) it else 250 }
                val hDp = (if (maxH in 80..900) maxH else minH).let { if (it in 60..900) it else 180 }
                var wPx = (wDp * density).toInt().coerceIn(120, 1600)
                var hPx = (hDp * density).toInt().coerceIn(90, 1200)
                // اللانشر بيرفض أي RemoteViews أكبر من ميزانية الذاكرة بتاعته
                // (IllegalArgumentException: exceeds maximum bitmap memory usage)،
                // فبنصغّر الصورة شوية بنفس النسبة وأي حاجة تفضل تتمدّد في العرض من غير تشويه
                val budgetPx = 240_000f
                val px = wPx.toFloat() * hPx
                if (px > budgetPx) {
                    val k = kotlin.math.sqrt(budgetPx / px)
                    wPx = (wPx * k).toInt().coerceAtLeast(120)
                    hPx = (hPx * k).toInt().coerceAtLeast(90)
                }
                mgr.updateAppWidget(id, buildViews(context, wDp, hDp, wPx, hPx, crimson))
            } catch (t: Throwable) {
                CrashLog.record(context, "widget/update", t)
            }
        }

        /**
         * يبني محتوى الويدجت لمقاس معيّن. منفصلة عن AppWidgetManager عشان تتختبر
         * وتترسم في تست من غير لانشر.
         */
        internal fun buildViews(
            context: Context,
            wDp: Int,
            hDp: Int,
            wPx: Int,
            hPx: Int,
            crimson: Boolean = false
        ): RemoteViews {
            val density = context.resources.displayMetrics.density
            // من أندرويد ١٢ بنستخدم التخطيط الحيّ: الوقت والعدّاد عناصر حقيقية بتتحدّث لوحدها.
            // على ما قبل كده مفيش setViewPadding/setViewLayoutWidth بالبكسل، فبنسيب الصورة الكاملة.
            val live = Build.VERSION.SDK_INT >= 31
            val v = RemoteViews(
                context.packageName,
                if (live) R.layout.widget_tarteeli_clock_live else R.layout.widget_tarteeli_clock
            )
            val big = hDp >= 110 && wDp >= 180
            val frame = if (big) renderDesignFrame(context, wPx, hPx, live, crimson) else null
            val bmp = frame?.bitmap ?: render(context, wPx, hPx, wDp, hDp)
            bmp?.let { v.setImageViewBitmap(R.id.tw_image, WidgetRound.corners(it, 22f * density)) }
            if (frame != null && live) placeLive(context, v, frame, wPx)

            // الميدالية (الصلاة على النبي) في الجنب الفاضي، والدوس عليها بيفتح قسم الصلاة على النبي
            val salawat = Intent(context, com.example.MainActivity::class.java).apply {
                putExtra("open_more", "SALAWAT")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            v.setOnClickPendingIntent(
                R.id.tw_medallion,
                PendingIntent.getActivity(context, 462, salawat, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            // مكان الصلاة على النبي المرسوم نفسه: بنحط فوقه مستطيل شفاف بيستقبل الدوس.
            // setViewLayoutWidth/setViewPadding بالبكسل موجودين من أندرويد ١٢ بس — قبل كده
            // الكود كان بيرمي استثناء بيتلقط، وده كان بيمنع تحديث الويدجت خالص.
            if (Build.VERSION.SDK_INT >= 31) frame?.let { f ->
                val boxW = f.medallion.width().toInt().coerceAtLeast(1)
                val boxH = f.medallion.height().toInt().coerceAtLeast(1)
                v.setViewLayoutWidth(R.id.tw_medallion, boxW.toFloat(), android.util.TypedValue.COMPLEX_UNIT_PX)
                v.setViewLayoutHeight(R.id.tw_medallion, boxH.toFloat(), android.util.TypedValue.COMPLEX_UNIT_PX)
                // نزحزح الصندوق لمكان الرسمة بالظبط، فالدوس يقع عليها على أي مقاس
                v.setImageViewResource(R.id.tw_medallion, android.R.color.transparent)
                val padEnd = (wPx - f.medallion.right).toInt()
                val padTop = f.medallion.top.toInt()
                v.setViewPadding(
                    R.id.tw_medallion_box,
                    0,
                    padTop.coerceAtLeast(0),
                    padEnd.coerceAtLeast(0),
                    0
                )
            }

            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(
                R.id.tw_root,
                PendingIntent.getActivity(context, 461, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            return v
        }

        /**
         * توزيع عناصر الوقت الحيّة على أماكنها في التصميم.
         * كل الإحداثيات هي إحداثيات الرسمة الأصلية (1536×1024) محوّلة لبكسل الويدجت الحقيقي
         * بنفس النسبة اللي اترسمت بيها الصورة، فمهما كان مقاس الويدجت العناصر تفضل في مكانها.
         */
        private fun placeLive(context: Context, v: RemoteViews, f: DesignFrame, wPx: Int) {
            val k = f.design.width() / com.example.ui.clock.TarteeliClockDesign.W
            fun dx(d: Float) = f.design.left + d * k
            fun dy(d: Float) = f.design.top + d * k

            val cairo = try {
                androidx.core.content.res.ResourcesCompat.getFont(context, R.font.cairo)
            } catch (_: Throwable) {
                null
            }
            // خط الأساس: أعلى النص = خط الأساس + ارتفاع الحرف فوقه، بنفس الخط والمقاس
            fun topFor(sizeDesign: Float, baselineDesign: Float): Int {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                p.typeface = if (cairo != null) {
                    android.graphics.Typeface.create(cairo, android.graphics.Typeface.BOLD)
                } else {
                    android.graphics.Typeface.DEFAULT_BOLD
                }
                p.textSize = sizeDesign * k
                return (dy(baselineDesign) + p.fontMetrics.ascent).toInt().coerceAtLeast(0)
            }

            // الوقت الرقمي: آخره عند 985 وخط أساسه 392 في الرسمة
            // الوقت بقى بالثواني (h:mm:ss) فمحتاج حجم أصغر شوية عشان يملا الخانة من غير ما يخرج منها
            v.setTextViewTextSize(R.id.tw_time, TypedValue.COMPLEX_UNIT_PX, 118f * k)
            v.setViewPadding(
                R.id.tw_time,
                0,
                topFor(118f, 392f),
                (wPx - dx(985f)).toInt().coerceAtLeast(0),
                0
            )

            // ص/م: بتبدأ عند 998 على نفس خط الأساس
            v.setTextViewTextSize(R.id.tw_ampm, TypedValue.COMPLEX_UNIT_PX, 52f * k)
            v.setViewPadding(
                R.id.tw_ampm,
                dx(998f).toInt().coerceAtLeast(0),
                topFor(52f, 392f),
                0,
                0
            )

            // العدّاد: متوسّط عند 800 وخط أساسه 588
            val target = nextPrayerAt(context)
            val base = if (target != null) {
                SystemClock.elapsedRealtime() + (target - System.currentTimeMillis())
            } else {
                SystemClock.elapsedRealtime()
            }
            v.setChronometerCountDown(R.id.tw_count, true)
            v.setChronometer(R.id.tw_count, base, "%s", true)
            v.setTextViewTextSize(R.id.tw_count, TypedValue.COMPLEX_UNIT_PX, 52f * k)
            val centreOffset = (2f * dx(800f) - wPx).toInt()
            v.setViewPadding(
                R.id.tw_count,
                centreOffset.coerceAtLeast(0),
                topFor(52f, 588f),
                (-centreOffset).coerceAtLeast(0),
                0
            )

            // ساعة العقارب الحيّة: موضوعة بالضبط فوق مركز المينا (345, 348) داخل تصميم 1536×1024
            // نصف قطر 196 يطابق أطوال العقارب الأصلية، ويديرها اللانشر مباشرة كل ثانية بدون استنزاف بطارية
            if (Build.VERSION.SDK_INT >= 31) {
                val halfR = 196f
                val boxSizePx = (halfR * 2f * k).coerceAtLeast(24f)
                val padLeft = dx(345f - halfR).toInt().coerceAtLeast(0)
                val padTop = dy(348f - halfR).toInt().coerceAtLeast(0)
                v.setViewLayoutWidth(R.id.tw_analog, boxSizePx, TypedValue.COMPLEX_UNIT_PX)
                v.setViewLayoutHeight(R.id.tw_analog, boxSizePx, TypedValue.COMPLEX_UNIT_PX)
                v.setViewPadding(R.id.tw_analog_box, padLeft, padTop, 0, 0)
                WidgetCanvasArt.applyLiveHandsOnly(
                    views = v,
                    viewId = R.id.tw_analog,
                    sizePx = 220,
                    showSecondHand = true
                )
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