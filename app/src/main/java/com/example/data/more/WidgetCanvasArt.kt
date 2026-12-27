package com.example.data.more

import android.content.Context
import android.graphics.*
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * محرك رسم خلفيات وتصاميم ويدجت ترتيلي الفاخرة:
 * - يرسم صور المساجد الليلية / الحرم / المسجد النبوي / الفوانيس / التدرجات الزمردية والذهبية.
 * - يطبق حواف مستديرة نظيفة وإطارًا ذهبيًا رفيعًا وزخارف هندسية إسلامية خفيفة (بدون صور ذوات أرواح).
 * - يرسم الساعة التناظرية الفاخرة وبطاقات الصلوات الخمس مع إطار ذهبي مضيء للصلاة القادمة.
 */
object WidgetCanvasArt {

    private val rawBgCache = HashMap<Int, Bitmap>()
    private var logoCache: Bitmap? = null

    private fun decodeCached(context: Context, resId: Int, targetW: Int, targetH: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            var sample = 1
            while (opts.outWidth / (sample * 2) >= targetW && opts.outHeight / (sample * 2) >= targetH) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadLogo(context: Context): Bitmap? {
        logoCache?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 2
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.tarteeli_logo, opts)?.also { logoCache = it }
        } catch (_: Throwable) {
            null
        }
    }

    private fun cairoFont(context: Context, bold: Boolean): Typeface {
        return try {
            val base = ResourcesCompat.getFont(context, R.font.cairo)
            if (base != null) Typeface.create(base, if (bold) Typeface.BOLD else Typeface.NORMAL)
            else if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        } catch (_: Throwable) {
            if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    /** يرسم خلفية مستديرة مخصّصة للويدجت حسب اللون والخلفية والتصميم المختارين. */
    fun renderCardBackground(
        context: Context,
        w: Int,
        h: Int,
        cfg: WidgetConfig,
        cornerRadiusDp: Float = 24f
    ): Bitmap {
        val width = w.coerceIn(160, 1100)
        val height = h.coerceIn(100, 900)
        val pal = WidgetConfigStore.resolveColor(context, cfg.colorTheme)
        val bgSpec = WidgetConfigStore.resolveBg(cfg.backgroundId)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val radius = cornerRadiusDp * (context.resources.displayMetrics.density.coerceIn(1.5f, 3f)) * (width / 640f).coerceIn(0.6f, 1.3f)

        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(clipPath)

        // Base gradient
        val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                pal.bgTop, pal.bgBottom, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(rect, gradPaint)

        // Optional mosque / architectural photo background (center-cropped cleanly)
        val bgRes = bgSpec.drawableRes
        if (bgRes != null && cfg.backgroundId != WidgetConfigStore.BG_ARCH_EMERALD && cfg.backgroundId != WidgetConfigStore.BG_ARCH_CRIMSON) {
            decodeCached(context, bgRes, width, height)?.let { src ->
                drawCenterCrop(c, src, rect)
                val scrimAlpha = if (pal.isLight) 200 else bgSpec.scrimAlpha.coerceIn(100, 210)
                val scrim = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        Color.argb((scrimAlpha * 0.85f).toInt(), Color.red(pal.bgTop), Color.green(pal.bgTop), Color.blue(pal.bgTop)),
                        Color.argb(scrimAlpha, Color.red(pal.bgBottom), Color.green(pal.bgBottom), Color.blue(pal.bgBottom)),
                        Shader.TileMode.CLAMP
                    )
                }
                c.drawRect(rect, scrim)
                src.recycle()
            }
        } else if (bgRes != null && (cfg.backgroundId == WidgetConfigStore.BG_ARCH_EMERALD || cfg.backgroundId == WidgetConfigStore.BG_ARCH_CRIMSON)) {
            // Subtle architectural mosque glow for smaller cards using bg_lanterns/bg_madinah tinted
            val fallbackPhoto = if (cfg.backgroundId == WidgetConfigStore.BG_ARCH_CRIMSON) R.drawable.bg_kaaba else R.drawable.bg_lanterns
            decodeCached(context, fallbackPhoto, width, height)?.let { src ->
                drawCenterCrop(c, src, rect)
                val alpha = if (pal.isLight) 210 else 175
                val scrim = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        Color.argb((alpha * 0.88f).toInt(), Color.red(pal.bgTop), Color.green(pal.bgTop), Color.blue(pal.bgTop)),
                        Color.argb(alpha.coerceAtMost(230), Color.red(pal.bgBottom), Color.green(pal.bgBottom), Color.blue(pal.bgBottom)),
                        Shader.TileMode.CLAMP
                    )
                }
                c.drawRect(rect, scrim)
                src.recycle()
            }
        }

        // Subtle Islamic geometric corner arcs depending on design variant
        val ornPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.5f, width * 0.003f)
            color = pal.border
            alpha = if (cfg.designVariant == 1) 45 else 95
        }
        when (cfg.designVariant) {
            0 -> {
                // Royal gilded double border
                val inset = width * 0.018f
                c.drawRoundRect(RectF(inset, inset, width - inset, height - inset), radius * 0.8f, radius * 0.8f, ornPaint)
                drawCornerDiamond(c, inset * 2.2f, inset * 2.2f, width * 0.018f, pal.accent)
                drawCornerDiamond(c, width - inset * 2.2f, inset * 2.2f, width * 0.018f, pal.accent)
                drawCornerDiamond(c, inset * 2.2f, height - inset * 2.2f, width * 0.018f, pal.accent)
                drawCornerDiamond(c, width - inset * 2.2f, height - inset * 2.2f, width * 0.018f, pal.accent)
            }
            2 -> {
                // Architectural mihrab arch line at top
                val archPath = Path().apply {
                    moveTo(width * 0.08f, height * 0.94f)
                    lineTo(width * 0.08f, height * 0.30f)
                    quadTo(width * 0.08f, height * 0.08f, width * 0.50f, height * 0.04f)
                    quadTo(width * 0.92f, height * 0.08f, width * 0.92f, height * 0.30f)
                    lineTo(width * 0.92f, height * 0.94f)
                }
                c.drawPath(archPath, ornPaint)
            }
            else -> {
                // Modern soft glow orb at top corner
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.85f, height * 0.15f, width * 0.5f,
                        Color.argb(50, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent)),
                        Color.TRANSPARENT, Shader.TileMode.CLAMP
                    )
                }
                c.drawCircle(width * 0.85f, height * 0.15f, width * 0.5f, glow)
            }
        }

        c.restore()

        // Outer crisp golden/themed rim
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2f, width * 0.0045f)
            color = pal.border
        }
        val half = rim.strokeWidth / 2f
        c.drawRoundRect(RectF(half, half, width - half, height - half), radius, radius, rim)

        return bmp
    }

    /** يرسم ساعة عقارب فاخرة (للويدجت المتوسط والكبير والساعة الرقمية المزدوجة). */
    fun renderAnalogClock(context: Context, sizePx: Int, cfg: WidgetConfig, now: Calendar = Calendar.getInstance()): Bitmap {
        val s = sizePx.coerceIn(96, 360)
        val pal = WidgetConfigStore.resolveColor(context, cfg.colorTheme)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = s / 2f
        val cy = s / 2f
        val r = s * 0.45f

        // Dial fill
        val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy * 0.85f, r, pal.cardNextBg, pal.bgBottom, Shader.TileMode.CLAMP)
        }
        c.drawCircle(cx, cy, r, dialPaint)

        // Outer gold ring
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = s * 0.036f
            color = pal.accent
        }
        c.drawCircle(cx, cy, r, ringPaint)

        // Inner hairline ring
        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = s * 0.01f
            color = Color.argb(120, Color.red(pal.textPrimary), Color.green(pal.textPrimary), Color.blue(pal.textPrimary))
        }
        c.drawCircle(cx, cy, r * 0.86f, innerRing)

        // 12 Hour ticks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30 - 90).toDouble())
            val major = i % 3 == 0
            val r1 = r * (if (major) 0.72f else 0.78f)
            val r2 = r * 0.86f
            tickPaint.strokeWidth = s * (if (major) 0.030f else 0.016f)
            c.drawLine(
                cx + (r1 * cos(angle)).toFloat(),
                cy + (r1 * sin(angle)).toFloat(),
                cx + (r2 * cos(angle)).toFloat(),
                cy + (r2 * sin(angle)).toFloat(),
                tickPaint
            )
        }

        // Hour & minute hands
        val h = now.get(Calendar.HOUR)
        val m = now.get(Calendar.MINUTE)
        val hAngle = Math.toRadians(((h + m / 60.0) * 30.0 - 90.0))
        val mAngle = Math.toRadians((m * 6.0 - 90.0))

        val hourHand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.textPrimary
            strokeWidth = s * 0.044f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(cx, cy, cx + (r * 0.48f * cos(hAngle)).toFloat(), cy + (r * 0.48f * sin(hAngle)).toFloat(), hourHand)

        val minHand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent
            strokeWidth = s * 0.028f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(cx, cy, cx + (r * 0.68f * cos(mAngle)).toFloat(), cy + (r * 0.68f * sin(mAngle)).toFloat(), minHand)

        // Center pin
        val pin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accent }
        c.drawCircle(cx, cy, s * 0.045f, pin)
        val pinCore = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.bgBottom }
        c.drawCircle(cx, cy, s * 0.018f, pinCore)

        return bmp
    }

    /**
     * يرسم التصميم الكامل الفاخر لـ «ويدجت ساعة الصلاة الكبيرة» (مستوحى مباشرة من تصميم ترتيلي المرفق):
     * - شعار ترتيلي في الأعلى.
     * - خلفية المسجد الليلي بإضاءة دافئة + إطار ذهبي هندسي.
     * - ساعة عقارب (عند اختيار analog/both) + الساعة الرقمية (تُعرض حية عبر TextClock فوق المساحة المخصصة).
     * - التاريخ الهجري والميلادي + المدينة.
     * - مواقيت الصلوات الخمس مع إبراز الصلاة القادمة بإطار ذهبي مضيء!
     * - شريط الآية القرآنية مع اسم السورة ورقم الآية.
     */
    fun renderLargePrayerClockBackdrop(
        context: Context,
        w: Int,
        h: Int,
        cfg: WidgetConfig,
        times: List<Triple<String, Int, Int>>,
        nextIdx: Int,
        city: String,
        verse: VerifiedVerse
    ): Bitmap {
        val width = w.coerceIn(540, 1080)
        val height = h.coerceIn(360, 760)
        val pal = WidgetConfigStore.resolveColor(context, cfg.colorTheme)
        val bgSpec = WidgetConfigStore.resolveBg(cfg.backgroundId)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val radius = width * 0.045f

        val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(clip)

        // 1. Base rich gradient
        c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), pal.bgTop, pal.bgBottom, Shader.TileMode.CLAMP)
        })

        // 2. Mosque night background photo (default emerald night mosque / crimson / Madinah / Kaaba / lanterns / mihrab)
        val photoRes = when (cfg.backgroundId) {
            WidgetConfigStore.BG_GRADIENT -> null
            WidgetConfigStore.BG_ARCH_EMERALD -> R.drawable.tarteeli_clock_bg
            WidgetConfigStore.BG_ARCH_CRIMSON -> R.drawable.tarteeli_clock_bg_crimson
            else -> bgSpec.drawableRes
        }
        if (photoRes != null) {
            decodeCached(context, photoRes, width, height)?.let { src ->
                if (photoRes == R.drawable.tarteeli_clock_bg || photoRes == R.drawable.tarteeli_clock_bg_crimson) {
                    // Use the gorgeous mosque & lanterns side softly blended behind our crisp live layout
                    drawCenterCrop(c, src, rect)
                    val overlay = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, height.toFloat(),
                            Color.argb(185, Color.red(pal.bgTop), Color.green(pal.bgTop), Color.blue(pal.bgTop)),
                            Color.argb(215, Color.red(pal.bgBottom), Color.green(pal.bgBottom), Color.blue(pal.bgBottom)),
                            Shader.TileMode.CLAMP
                        )
                    }
                    c.drawRect(rect, overlay)
                } else {
                    drawCenterCrop(c, src, rect)
                    val alpha = if (pal.isLight) 195 else 150
                    c.drawRect(rect, Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, height.toFloat(),
                            Color.argb((alpha * 0.78f).toInt(), Color.red(pal.bgTop), Color.green(pal.bgTop), Color.blue(pal.bgTop)),
                            Color.argb((alpha + 40).coerceAtMost(235), Color.red(pal.bgBottom), Color.green(pal.bgBottom), Color.blue(pal.bgBottom)),
                            Shader.TileMode.CLAMP
                        )
                    })
                }
                src.recycle()
            }
        }

        // 3. Soft warm night mosque spotlight on the right (echoes the glowing dome aesthetic)
        val spot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.78f, height * 0.34f, width * 0.36f,
                Color.argb(58, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent)),
                Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(width * 0.78f, height * 0.34f, width * 0.36f, spot)

        // 4. Inner ornate geometric frame
        val framePad = width * 0.022f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.6f, width * 0.0028f)
            color = pal.accent
            alpha = 155
        }
        c.drawRoundRect(RectF(framePad, framePad, width - framePad, height - framePad), radius * 0.78f, radius * 0.78f, framePaint)
        drawCornerDiamond(c, framePad * 1.9f, framePad * 1.9f, width * 0.015f, pal.accent)
        drawCornerDiamond(c, width - framePad * 1.9f, framePad * 1.9f, width * 0.015f, pal.accent)
        drawCornerDiamond(c, framePad * 1.9f, height - framePad * 1.9f, width * 0.015f, pal.accent)
        drawCornerDiamond(c, width - framePad * 1.9f, height - framePad * 1.9f, width * 0.015f, pal.accent)

        // 5. Tarteely official logo (top-right in RTL aesthetic)
        loadLogo(context)?.let { logo ->
            val lh = height * 0.115f
            val lw = lh * (logo.width.toFloat() / logo.height.coerceAtLeast(1))
            val dst = RectF(width - framePad - width * 0.025f - lw, framePad + height * 0.02f, width - framePad - width * 0.025f, framePad + height * 0.02f + lh)
            c.drawBitmap(logo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        // 6. Five arched prayer cards at the lower middle (leaving room for live top clock + bottom verse bar)
        if (times.isNotEmpty()) {
            val cardsTop = height * (if (cfg.showVerse) 0.56f else 0.62f)
            val cardsBottom = height * (if (cfg.showVerse) 0.84f else 0.90f)
            val sidePad = width * 0.045f
            val gap = width * 0.016f
            val totalW = width - sidePad * 2 - gap * (times.size - 1)
            val cardW = totalW / times.size.coerceAtLeast(1)

            // RTL order: Fajr on the far RIGHT, Isha on the far LEFT
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cairoFont(context, true)
                textSize = width * 0.027f
                textAlign = Paint.Align.CENTER
            }
            val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cairoFont(context, true)
                textSize = width * 0.029f
                textAlign = Paint.Align.CENTER
            }
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cairoFont(context, true)
                textSize = width * 0.017f
                textAlign = Paint.Align.CENTER
            }

            times.forEachIndexed { idx, p ->
                val isNext = idx == nextIdx
                val rtlIdx = (times.size - 1) - idx
                val left = sidePad + rtlIdx * (cardW + gap)
                val right = left + cardW
                val cardRect = RectF(left, cardsTop, right, cardsBottom)
                val cardR = width * 0.022f

                // Glowing golden halo for the NEXT prayer!
                if (isNext) {
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = width * 0.012f
                        color = Color.argb(120, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
                    }
                    val gRect = RectF(left - 2f, cardsTop - 2f, right + 2f, cardsBottom + 2f)
                    c.drawRoundRect(gRect, cardR, cardR, glowPaint)
                }

                // Card body
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isNext) pal.cardNextBg else pal.cardColor
                }
                c.drawRoundRect(cardRect, cardR, cardR, fill)

                // Golden arch accent line along card top
                val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = if (isNext) maxOf(3f, width * 0.0055f) else maxOf(1.5f, width * 0.0024f)
                    color = if (isNext) pal.accent else pal.border
                }
                c.drawRoundRect(cardRect, cardR, cardR, borderP)

                val cx = cardRect.centerX()
                namePaint.color = if (isNext) pal.accent else pal.textSecondary
                timePaint.color = pal.textPrimary
                c.drawText(p.first, cx, cardsTop + cardRect.height() * 0.36f, namePaint)
                c.drawText(
                    WidgetConfigStore.formatPrayerTime(p.second, p.third, cfg.use24Hour),
                    cx, cardsTop + cardRect.height() * 0.72f, timePaint
                )
                if (isNext) {
                    badgePaint.color = pal.accent
                    c.drawText("القادمة", cx, cardsTop + cardRect.height() * 0.91f, badgePaint)
                }
            }
        }

        // 7. City pill at top-left
        if (city.isNotBlank()) {
            val cp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cairoFont(context, true)
                textSize = width * 0.023f
                color = pal.accent
                textAlign = Paint.Align.LEFT
                setShadowLayer(4f, 0f, 1.5f, Color.argb(170, 0, 0, 0))
            }
            c.drawText("📍 $city", framePad + width * 0.028f, framePad + height * 0.082f, cp)
        }

        c.restore()

        // Outer metallic gold rim
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2.5f, width * 0.0055f)
            color = pal.accent
        }
        val half = rim.strokeWidth / 2f
        c.drawRoundRect(RectF(half, half, width - half, height - half), radius, radius, rim)

        return bmp
    }

    private fun drawCenterCrop(c: Canvas, src: Bitmap, dst: RectF) {
        val sw = src.width.toFloat()
        val sh = src.height.toFloat()
        val dw = dst.width()
        val dh = dst.height()
        val scale = maxOf(dw / sw, dh / sh)
        val rw = dw / scale
        val rh = dh / scale
        val left = ((sw - rw) / 2f).toInt().coerceAtLeast(0)
        val top = ((sh - rh) / 2f).toInt().coerceAtLeast(0)
        val srcRect = Rect(left, top, (left + rw).toInt().coerceAtMost(src.width), (top + rh).toInt().coerceAtMost(src.height))
        c.drawBitmap(src, srcRect, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawCornerDiamond(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        c.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; alpha = 210 })
    }
}
