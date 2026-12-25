package com.example.ui.clock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * تصميم ساعة الصلاة اللي المستخدم بعته: نفس الصورة اللي بعتها بالظبط، بس القيم اللي فيها
 * (الوقت والتاريخ والمواقيت) بقت حية بدل الأرقام المطبوعة.
 *
 * الصورة الخلفية فيها الرسم كله (الإطار الذهبي والمسجد والفوانيس وبطاقات الصلوات وأسماء الصلوات
 * وأرقام الساعة)، والمكان اللي كان فيه الأرقام القديمة اتفضّى بلون اللوحة نفسه، وبيرسم عليه هنا:
 * التاريخ الميلادي والهجري، الوقت الرقمي، الصلاة القادمة والعداد، مواقيت الخمس صلوات، المدينة،
 * وعقارب الساعة.
 *
 * نفس الدالة بترسم الويدجت وترسم الشاشة جوه التطبيق، فالنتيجة متطابقة في الاتنين.
 */
object TarteeliClockDesign {

    const val W = 1536f
    const val H = 1024f

    /** موضع مركز الساعة في الصورة (بمقاس التصميم) */
    private const val CX = 345f
    private const val CY = 348f

    private const val GOLD = 0xFFF2DEA4.toInt()

    // ترتيب البطاقات في الصورة من الشمال لليمين: العشاء، المغرب، العصر، الظهر، الفجر.
    // فالفجر (أول عنصر في القائمة) بيروح على البطاقة اليمين — عشان كده الترتيب مقلوب هنا.
    private val CARD_CENTERS = floatArrayOf(1368f, 1078f, 785f, 495f, 203f)

    private var bgCache: Bitmap? = null
    private var bgWidth = 0

    /** بيانات الساعة اللي بتترسم */
    data class Model(
        val hour24: Int,
        val minute: Int,
        val second: Int,
        val gregorian: String,
        val hijri: String,
        val nextName: String,
        val countdown: String,
        /** (الوقت "5:06", ص/م) لكل صلاة بالترتيب فجر..عشاء */
        val times: List<Pair<String, String>>,
        val city: String
    )

    private var bgCacheCrimson: Bitmap? = null
    private var bgWidthCrimson = 0

    private fun background(context: Context, width: Int, crimson: Boolean = false): Bitmap? {
        if (crimson) {
            val c0 = bgCacheCrimson
            if (c0 != null && !c0.isRecycled && bgWidthCrimson == width) return c0
            return try {
                val src = BitmapFactory.decodeResource(context.resources, R.drawable.tarteeli_clock_bg_crimson)
                    ?: return null
                val hh = (width * H / W).toInt().coerceAtLeast(1)
                val sc = Bitmap.createScaledBitmap(src, width, hh, true)
                if (sc !== src) src.recycle()
                bgCacheCrimson = sc
                bgWidthCrimson = width
                sc
            } catch (_: Throwable) {
                null
            }
        }
        val cached = bgCache
        if (cached != null && !cached.isRecycled && bgWidth == width) return cached
        return try {
            val src = BitmapFactory.decodeResource(context.resources, R.drawable.tarteeli_clock_bg)
                ?: return null
            val h = (width * H / W).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(src, width, h, true)
            if (scaled !== src) src.recycle()
            bgCache = scaled
            bgWidth = width
            scaled
        } catch (_: Throwable) {
            null
        }
    }

    private fun paint(context: Context, size: Float, align: Paint.Align, bold: Boolean, ruqaa: Boolean = false): Paint {
        val base = try {
            ResourcesCompat.getFont(context, if (ruqaa) R.font.aref_ruqaa else R.font.cairo)
        } catch (_: Throwable) {
            null
        }
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            textSize = size
            textAlign = align
            typeface = when {
                base == null -> if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                bold -> Typeface.create(base, Typeface.BOLD)
                else -> base
            }
            setShadowLayer(5f, 0f, 2f, 0xAA000000.toInt())
        }
    }

    /** بيرسم الساعة كاملة ويرجّع صورة جاهزة للعرض. */
    fun render(
        context: Context,
        widthPx: Int,
        model: Model,
        live: Boolean = false,
        crimson: Boolean = false
    ): Bitmap? {
        val width = widthPx.coerceAtLeast(120)
        val height = (width * H / W).toInt().coerceAtLeast(1)
        val bg = background(context, width, crimson) ?: return null
        return try {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawBitmap(bg, 0f, 0f, null)
            val k = width / W
            canvas.save()
            canvas.scale(k, k)

            // التاريخ الميلادي والهجري
            canvas.drawText(arDigits(model.gregorian), 1022f, 158f, paint(context, 42f, Paint.Align.RIGHT, false))
            canvas.drawText(arDigits(model.hijri), 1032f, 246f, paint(context, 38f, Paint.Align.RIGHT, false))

            // الوقت الرقمي — في الويدجت بيترسم كعنصر حقيقي بيتحدّث لوحده (TextClock)
            // فبنشيله من الصورة عشان مايبقاش فيه رقمين فوق بعض
            if (!live) {
                val hh = when {
                    model.hour24 == 0 -> 12
                    model.hour24 > 12 -> model.hour24 - 12
                    else -> model.hour24
                }
                val timeText = arDigits("$hh:" + model.minute.toString().padStart(2, '0'))
                canvas.drawText(timeText, 985f, 392f, paint(context, 150f, Paint.Align.RIGHT, true))
                canvas.drawText(
                    if (model.hour24 >= 12) "م" else "ص",
                    998f, 392f, paint(context, 52f, Paint.Align.LEFT, true)
                )
            }

            // الصلاة القادمة والعداد — العدّاد كمان عنصر حقيقي (Chronometer) في الويدجت
            canvas.drawText(model.nextName, 888f, 505f, paint(context, 62f, Paint.Align.CENTER, false, ruqaa = true))
            if (!live) {
                canvas.drawText(arDigits(model.countdown), 800f, 588f, paint(context, 52f, Paint.Align.CENTER, true))
            }
            canvas.drawText("متبقي", 1012f, 586f, paint(context, 34f, Paint.Align.RIGHT, false, ruqaa = true))

            // مواقيت الصلوات الخمس (الأسماء مرسومة في الخلفية)
            val timePaint = paint(context, 62f, Paint.Align.CENTER, true)
            val amPmPaint = paint(context, 30f, Paint.Align.CENTER, false)
            for (i in 0 until 5) {
                // لو المواقيت لسه مش متسجلة على الجهاز، بنكتب شرطة واضحة بدل ما البطاقة تفضل فاضية
                val item = model.times.getOrNull(i)
                canvas.drawText(if (item == null) "--:--" else arDigits(item.first), CARD_CENTERS[i], 838f, timePaint)
                canvas.drawText(item?.second ?: "", CARD_CENTERS[i], 864f, amPmPaint)
            }

            // المدينة
            if (model.city.isNotBlank()) {
                canvas.drawText(model.city, 790f, 944f, paint(context, 40f, Paint.Align.RIGHT, false))
            }

            // عقارب الساعة والدقيقة بتترسم عادي في الويدجت كمان (رمضان طلبها) —
            // الويدجت بيعيد رسم نفسه على رأس كل دقيقة، فالوقت الرقمي والعقارب بيقروا نفس الساعة.
            // عقرب الثواني بيتـرسم في الويدجت كمان (قرار رمضان النهائي): الويدجت بيعيد رسم
            // نفسه كل ثانية والشاشة مفتوحة بس، وبيقف أول ما تقفل (شوف scheduleTick).
            drawHands(canvas, model, secondHand = true)

            canvas.restore()
            out
        } catch (_: Throwable) {
            null
        }
    }

    private fun drawHands(canvas: Canvas, model: Model, secondHand: Boolean = true) {
        val hourAngle = (model.hour24 % 12) * 30f + model.minute * 0.5f
        val minuteAngle = model.minute * 6f
        val secondAngle = model.second * 6f

        val cream = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFAF4D6.toInt()
            strokeCap = Paint.Cap.ROUND
            setShadowLayer(6f, 0f, 2f, 0x99000000.toInt())
        }
        cream.strokeWidth = 12f
        hand(canvas, hourAngle, 108f, 16f, cream)
        cream.strokeWidth = 8f
        hand(canvas, minuteAngle, 152f, 18f, cream)

        if (secondHand) {
            val red = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFDE5650.toInt()
                strokeWidth = 3f
                strokeCap = Paint.Cap.ROUND
            }
            hand(canvas, secondAngle, 176f, 22f, red)
        }

        val hub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE2BE6E.toInt() }
        canvas.drawCircle(CX, CY, 9f, hub)
    }

    private fun hand(canvas: Canvas, angleDeg: Float, length: Float, tail: Float, p: Paint) {
        val a = Math.toRadians((angleDeg - 90f).toDouble())
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        canvas.drawLine(CX - dx * tail, CY - dy * tail, CX + dx * length, CY + dy * length, p)
    }

    // ---------------- تجهيز البيانات ----------------

    /** أرقام عربي-هندي زي ما بيقراها: ٠١٢٣٤٥٦٧٨٩ */
    fun arDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) sb.append(if (ch in '0'..'9') ('\u0660' + (ch - '0')) else ch)
        return sb.toString()
    }

    fun formatTime(hour24: Int, minute: Int): String {
        val h = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return "$h:" + minute.toString().padStart(2, '0')
    }

    fun amPm(hour24: Int): String = if (hour24 >= 12) "م" else "ص"

    /** الصلاة القادمة من قائمة (اسم، ساعة، دقيقة) */
    fun nextPrayer(times: List<Triple<String, Int, Int>>, now: Calendar): Triple<String, Int, Int>? {
        if (times.isEmpty()) return null
        val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return times.firstOrNull { it.second * 60 + it.third > minutesNow } ?: times.first()
    }

    /** باقي كام ساعة:دقيقة:ثانية على الصلاة القادمة */
    fun countdownText(next: Triple<String, Int, Int>?, now: Calendar): String {
        if (next == null) return "--:--:--"
        val target = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            set(Calendar.HOUR_OF_DAY, next.second)
            set(Calendar.MINUTE, next.third)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!target.after(now)) target.add(Calendar.DAY_OF_YEAR, 1)
        val left = ((target.timeInMillis - now.timeInMillis) / 1000).coerceAtLeast(0)
        return "%d:%02d:%02d".format(left / 3600, (left % 3600) / 60, left % 60)
    }

    fun gregorian(now: Calendar): String = try {
        java.text.SimpleDateFormat("EEEE d MMMM yyyy", java.util.Locale("ar")).format(now.time) + " م"
    } catch (_: Throwable) {
        ""
    }
}
