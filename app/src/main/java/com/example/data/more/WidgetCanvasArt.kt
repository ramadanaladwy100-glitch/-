package com.example.data.more

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * محرك رسم خلفيات وتصاميم وساعات العقارب لويدجت ترتيلي:
 * - يدعم مكتبة التصميمات الأصلية الـ 14 (خلفيات، زخارف هندسية، خطوط عربية متعددة، أنماط مينا مختلفة).
 * - يفصل بين رسم المينا ورسم العقارب (ساعات، دقائق، ثوانٍ) حتى يدفع اللانشر عقرب الثواني الحقيقي
 *   مباشرة كل ثانية عبر Android AnalogClock + RemoteViews.setIcon بدون استنزاف البطارية!
 */
object WidgetCanvasArt {

    private var logoCache: Bitmap? = null

    private val ARABIC_NUMERALS = arrayOf("١٢", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "١٠", "١١")
    private val ENGLISH_NUMERALS = arrayOf("12", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")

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

    /** يرسم خلفية مستديرة مخصّصة للويدجت حسب التصميم المختار من المكتبة الـ 14. */
    fun renderCardBackground(
        context: Context,
        w: Int,
        h: Int,
        cfg: WidgetConfig,
        cornerRadiusDp: Float = 24f
    ): Bitmap {
        val width = w.coerceIn(160, 1100)
        val height = h.coerceIn(100, 900)
        val design = WidgetDesigns.byId(cfg.designId)
        val pal = WidgetDesigns.toColorSpec(design)
        val bgSpec = WidgetConfigStore.resolveBg(cfg.backgroundId)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val radius = cornerRadiusDp * (context.resources.displayMetrics.density.coerceIn(1.5f, 3f)) * (width / 640f).coerceIn(0.6f, 1.3f)

        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        if (cfg.transparentBg) {
            val subtleRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(1.5f, width * 0.003f)
                color = Color.argb(105, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
            }
            val hStroke = subtleRim.strokeWidth / 2f
            c.drawRoundRect(RectF(hStroke, hStroke, width - hStroke, height - hStroke), radius, radius, subtleRim)
            return bmp
        }
        c.save()
        c.clipPath(clipPath)

        // Base bespoke gradient for selected design
        c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), pal.bgTop, pal.bgBottom, Shader.TileMode.CLAMP)
        })

        // Subtle photo texture only for designs with architectural hint or explicit user photo selection
        val photoRes = when {
            design.pattern == WidgetPattern.MARBLE_VEINS ||
                design.pattern == WidgetPattern.MANUSCRIPT_ILLUMINATED ||
                design.pattern == WidgetPattern.ZEN_MINIMAL ||
                design.pattern == WidgetPattern.FAJR_HORIZON ||
                design.pattern == WidgetPattern.GLASS_FROST ||
                design.pattern == WidgetPattern.MODERN_SPLIT ||
                design.pattern == WidgetPattern.STAR_CRESCENT ||
                design.pattern == WidgetPattern.GOLD_SUNBURST -> null
            cfg.backgroundId == WidgetConfigStore.BG_GRADIENT -> null
            design.photoHintRes != null -> design.photoHintRes
            else -> bgSpec.drawableRes
        }
        if (photoRes != null) {
            decodeCached(context, photoRes, width, height)?.let { src ->
                drawCenterCrop(c, src, rect)
                val scrimAlpha = if (pal.isLight) 215 else 188
                c.drawRect(rect, Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        Color.argb((scrimAlpha * 0.85f).toInt(), Color.red(pal.bgTop), Color.green(pal.bgTop), Color.blue(pal.bgTop)),
                        Color.argb(scrimAlpha.coerceAtMost(232), Color.red(pal.bgBottom), Color.green(pal.bgBottom), Color.blue(pal.bgBottom)),
                        Shader.TileMode.CLAMP
                    )
                })
                src.recycle()
            }
        }

        // Distinct procedural artwork for each of the 14 designs
        WidgetDesignRenderer.drawPattern(c, width.toFloat(), height.toFloat(), radius, design)
        c.restore()

        // Crisp outer border tuned per design
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.8f, width * if (design.pattern == WidgetPattern.ZEN_MINIMAL) 0.0022f else 0.0042f)
            color = pal.border
        }
        val half = rim.strokeWidth / 2f
        c.drawRoundRect(RectF(half, half, width - half, height - half), radius, radius, rim)
        return bmp
    }

    private data class DialColors(
        val top: Int,
        val bottom: Int,
        val ring: Int,
        val numeral: Int,
        val hourHand: Int,
        val minuteHand: Int,
        val secondHand: Int,
        val isLight: Boolean,
        val isTransparent: Boolean
    )

    private fun resolveDialColors(cfg: WidgetConfig): DialColors {
        val design = WidgetDesigns.byId(cfg.designId)
        val isTransparentDial = cfg.transparentBg || cfg.analogDialStyle == WidgetConfigStore.DIAL_TRANSPARENT
        val baseTop: Int
        val baseBottom: Int
        val defaultRing: Int
        val defaultNumeral: Int
        val defaultHour: Int
        val defaultMin: Int
        val isLight: Boolean
        when (cfg.analogDialStyle) {
            WidgetConfigStore.DIAL_IVORY -> {
                baseTop = Color.parseColor("#FCF8EE")
                baseBottom = Color.parseColor("#E5DAC2")
                defaultRing = Color.parseColor("#B88E34")
                defaultNumeral = Color.parseColor("#18302B")
                defaultHour = Color.parseColor("#122622")
                defaultMin = Color.parseColor("#0B5D4B")
                isLight = true
            }
            WidgetConfigStore.DIAL_SAPPHIRE -> {
                baseTop = Color.parseColor("#1B3B62")
                baseBottom = Color.parseColor("#081526")
                defaultRing = Color.parseColor("#E8C468")
                defaultNumeral = Color.parseColor("#F5F9FF")
                defaultHour = Color.parseColor("#FFFFFF")
                defaultMin = Color.parseColor("#E8C468")
                isLight = false
            }
            WidgetConfigStore.DIAL_GOLD_NOIR -> {
                baseTop = Color.parseColor("#242019")
                baseBottom = Color.parseColor("#0B0A08")
                defaultRing = Color.parseColor("#F2CD6E")
                defaultNumeral = Color.parseColor("#F7E9C4")
                defaultHour = Color.parseColor("#FFF8E8")
                defaultMin = Color.parseColor("#F2CD6E")
                isLight = false
            }
            WidgetConfigStore.DIAL_TRANSPARENT -> {
                baseTop = Color.TRANSPARENT
                baseBottom = Color.TRANSPARENT
                defaultRing = design.accent
                defaultNumeral = Color.WHITE
                defaultHour = Color.WHITE
                defaultMin = design.accent
                isLight = false
            }
            else -> {
                baseTop = if (design.isLight) design.bgTop else blendLight(design.bgTop, 0.08f)
                baseBottom = design.bgBottom
                defaultRing = design.accent
                defaultNumeral = design.textPrimary
                defaultHour = design.textPrimary
                defaultMin = design.accent
                isLight = design.isLight
            }
        }
        return DialColors(
            top = if (cfg.customBgColor != 0) blendLight(cfg.customBgColor, 0.20f) else baseTop,
            bottom = if (cfg.customBgColor != 0) blendDark(cfg.customBgColor, 0.30f) else baseBottom,
            ring = if (cfg.customNumeralColor != 0) cfg.customNumeralColor else defaultRing,
            numeral = if (cfg.customNumeralColor != 0) cfg.customNumeralColor else defaultNumeral,
            hourHand = if (cfg.customHandColor != 0) cfg.customHandColor else defaultHour,
            minuteHand = if (cfg.customHandColor != 0) cfg.customHandColor else defaultMin,
            secondHand = design.secondHandColor,
            isLight = isLight,
            isTransparent = isTransparentDial
        )
    }

    /** يرسم مينا الساعة فقط (بدون عقارب) لتعمل فوقه عقارب النظام الحيّة بدقة كل ثانية. */
    fun renderAnalogDialOnly(context: Context, sizePx: Int, cfg: WidgetConfig): Bitmap {
        val s = sizePx.coerceIn(96, 480)
        val design = WidgetDesigns.byId(cfg.designId)
        val cols = resolveDialColors(cfg)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = s / 2f
        val cy = s / 2f
        val r = s * 0.455f

        if (!cols.isTransparent) {
            c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx, cy * 0.78f, r * 1.1f, cols.top, cols.bottom, Shader.TileMode.CLAMP)
            })
            c.drawCircle(cx, cy, r * 0.65f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r * 0.65f,
                    Color.argb(if (cols.isLight) 38 else 28, Color.red(cols.ring), Color.green(cols.ring), Color.blue(cols.ring)),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
            })
        } else if (cfg.customBgColor != 0) {
            c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(72, Color.red(cfg.customBgColor), Color.green(cfg.customBgColor), Color.blue(cfg.customBgColor))
            })
        }

        // Design-specific ornament inside dial
        WidgetDesignRenderer.drawDialOrnament(c, cx, cy, r, design, cols.ring)

        // Outer ring
        val ringStroke = when (design.dialStyle) {
            WidgetDialStyle.ZEN_HAIRLINE, WidgetDialStyle.GLASS_RING -> maxOf(1.5f, s * 0.014f)
            WidgetDialStyle.BAUHAUS_MODERN -> maxOf(1.5f, s * 0.018f)
            else -> maxOf(2f, s * 0.030f)
        }
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringStroke
            color = if (cols.isTransparent) Color.argb(215, Color.red(cols.ring), Color.green(cols.ring), Color.blue(cols.ring)) else cols.ring
        })

        // Railroad inner track (classic / royal / ottoman)
        if (design.dialStyle != WidgetDialStyle.ZEN_HAIRLINE && design.dialStyle != WidgetDialStyle.BAUHAUS_MODERN) {
            c.drawCircle(cx, cy, r * 0.90f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = maxOf(1f, s * 0.006f)
                color = Color.argb(if (cols.isLight) 75 else 90, Color.red(cols.numeral), Color.green(cols.numeral), Color.blue(cols.numeral))
            })
        }

        // Ticks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        if (cfg.showMinuteTicks) {
            for (i in 0 until 60) {
                val angle = Math.toRadians((i * 6 - 90).toDouble())
                val isHour = i % 5 == 0
                val isQuarter = i % 15 == 0
                val rOuter = r * 0.90f
                val rInner = when {
                    isQuarter -> r * 0.795f
                    isHour -> r * 0.825f
                    else -> r * 0.858f
                }
                tickPaint.color = if (isHour) cols.ring
                else Color.argb(if (cols.isLight) 110 else 130, Color.red(cols.numeral), Color.green(cols.numeral), Color.blue(cols.numeral))
                tickPaint.strokeWidth = maxOf(1f, s * when {
                    isQuarter -> 0.019f
                    isHour -> 0.013f
                    else -> 0.006f
                })
                c.drawLine(
                    cx + (rInner * cos(angle)).toFloat(), cy + (rInner * sin(angle)).toFloat(),
                    cx + (rOuter * cos(angle)).toFloat(), cy + (rOuter * sin(angle)).toFloat(),
                    tickPaint
                )
            }
        } else {
            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30 - 90).toDouble())
                val major = i % 3 == 0
                val r1 = r * (if (major) 0.79f else 0.83f)
                val r2 = r * 0.90f
                tickPaint.color = cols.ring
                tickPaint.strokeWidth = maxOf(1.2f, s * (if (major) 0.020f else 0.012f))
                c.drawLine(
                    cx + (r1 * cos(angle)).toFloat(), cy + (r1 * sin(angle)).toFloat(),
                    cx + (r2 * cos(angle)).toFloat(), cy + (r2 * sin(angle)).toFloat(),
                    tickPaint
                )
            }
        }

        // Minimalist dials draw only cardinal numerals; full dials draw 1..12 in the design's bundled Arabic font!
        val minimalNums = design.dialStyle == WidgetDialStyle.ZEN_HAIRLINE || design.dialStyle == WidgetDialStyle.BATON_LUXURY
        val labels = if (cfg.arabicNumerals) ARABIC_NUMERALS else ENGLISH_NUMERALS
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetDesigns.typeface(context, design, bold = true)
            textAlign = Paint.Align.CENTER
            color = cols.numeral
            if (cols.isTransparent) {
                setShadowLayer(maxOf(2f, s * 0.02f), 0f, 1f, Color.argb(190, 0, 0, 0))
            }
        }
        val numRadius = r * 0.675f
        for (i in 0 until 12) {
            val isQuarter = i % 3 == 0
            if (minimalNums && !isQuarter) continue
            numPaint.textSize = s * (if (isQuarter) 0.122f else 0.098f)
            numPaint.color = if (isQuarter && cfg.customNumeralColor == 0) cols.ring else cols.numeral
            val angle = Math.toRadians((i * 30 - 90).toDouble())
            val nx = cx + (numRadius * cos(angle)).toFloat()
            val ny = cy + (numRadius * sin(angle)).toFloat()
            val fm = numPaint.fontMetrics
            c.drawText(labels[i], nx, ny - (fm.ascent + fm.descent) / 2f, numPaint)
        }
        return bmp
    }

    /** يرسم عقرب الساعات متجهًا لأعلى (الساعة 12) ليديره نظام أندرويد مباشرة حول المركز. */
    fun renderHourHandBitmap(sizePx: Int, color: Int, shadowColor: Int = Color.argb(110, 0, 0, 0), lengthFraction: Float = 0.44f): Bitmap {
        val s = sizePx.coerceIn(96, 480)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = s / 2f; val cy = s / 2f; val r = s * 0.455f
        drawTaperedHand(c, cx, cy, -Math.PI / 2.0, r * lengthFraction, r * 0.12f, s * 0.036f, s * 0.012f, color, shadowColor)
        return bmp
    }

    /** يرسم عقرب الدقائق متجهًا لأعلى (الساعة 12) ليديره نظام أندرويد مباشرة حول المركز. */
    fun renderMinuteHandBitmap(sizePx: Int, color: Int, shadowColor: Int = Color.argb(110, 0, 0, 0), lengthFraction: Float = 0.64f): Bitmap {
        val s = sizePx.coerceIn(96, 480)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = s / 2f; val cy = s / 2f; val r = s * 0.455f
        drawTaperedHand(c, cx, cy, -Math.PI / 2.0, r * lengthFraction, r * 0.14f, s * 0.025f, s * 0.008f, color, shadowColor)
        return bmp
    }

    /** يرسم عقرب الثواني متجهًا لأعلى (الساعة 12) + غطاء المركز ليديره نظام أندرويد كل ثانية بدقة. */
    fun renderSecondHandBitmap(
        sizePx: Int,
        showSecondHand: Boolean,
        secondColor: Int,
        hubColor: Int,
        hubInnerColor: Int,
        lengthFraction: Float = 0.78f
    ): Bitmap {
        val s = sizePx.coerceIn(96, 480)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = s / 2f; val cy = s / 2f; val r = s * 0.455f
        if (showSecondHand) {
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondColor
                strokeWidth = maxOf(1.6f, s * 0.012f)
                strokeCap = Paint.Cap.ROUND
            }
            c.drawLine(cx, cy + r * 0.18f, cx, cy - r * lengthFraction, secPaint)
            c.drawCircle(cx, cy + r * 0.14f, maxOf(2.2f, s * 0.018f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondColor })
        }
        c.drawCircle(cx, cy, maxOf(4f, s * 0.040f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hubColor })
        c.drawCircle(cx, cy, maxOf(2f, s * 0.019f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hubInnerColor })
        return bmp
    }

    /**
     * يربط ساعة العقارب الحيّة (<AnalogClock>) في RemoteViews بأيقونات مخصّصة للمينا والعقارب الثلاثة.
     * على أندرويد 12+ (API 31+) يقوم اللانشر بتحريك عقارب الساعات والدقائق والثواني كل ثانية فعليًا
     * حتى عند إغلاق التطبيق — بدون استيقاظ متكرر للمعالج أو استنزاف للبطارية!
     */
    fun applyLiveAnalogClock(context: Context, views: RemoteViews, viewId: Int, sizePx: Int, cfg: WidgetConfig) {
        if (Build.VERSION.SDK_INT < 31) return
        val cols = resolveDialColors(cfg)
        val shadow = Color.argb(if (cols.isLight) 60 else 125, 0, 0, 0)
        val hubInner = if (cols.isTransparent) Color.parseColor("#111816") else cols.bottom
        views.setIcon(viewId, "setDial", Icon.createWithBitmap(renderAnalogDialOnly(context, sizePx, cfg)))
        views.setIcon(viewId, "setHourHand", Icon.createWithBitmap(renderHourHandBitmap(sizePx, cols.hourHand, shadow)))
        views.setIcon(viewId, "setMinuteHand", Icon.createWithBitmap(renderMinuteHandBitmap(sizePx, cols.minuteHand, shadow)))
        views.setIcon(
            viewId,
            "setSecondHand",
            Icon.createWithBitmap(renderSecondHandBitmap(sizePx, cfg.showSecondHand, cols.secondHand, cols.ring, hubInner))
        )
    }

    /** يطبّق عقارب حيّة شفافة المينا فوق ساعة ترتيلي الكلاسيكية المرسومة في الخلفية. */
    fun applyLiveHandsOnly(
        views: RemoteViews,
        viewId: Int,
        sizePx: Int,
        showSecondHand: Boolean = true,
        hourColor: Int = Color.parseColor("#FAF4D6"),
        minuteColor: Int = Color.parseColor("#FAF4D6"),
        secondColor: Int = Color.parseColor("#DE5650"),
        hubColor: Int = Color.parseColor("#E2BE6E")
    ) {
        if (Build.VERSION.SDK_INT < 31) return
        val transparentDial = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        views.setIcon(viewId, "setDial", Icon.createWithBitmap(transparentDial))
        views.setIcon(viewId, "setHourHand", Icon.createWithBitmap(renderHourHandBitmap(sizePx, hourColor, Color.argb(145, 0, 0, 0), lengthFraction = 0.60f)))
        views.setIcon(viewId, "setMinuteHand", Icon.createWithBitmap(renderMinuteHandBitmap(sizePx, minuteColor, Color.argb(145, 0, 0, 0), lengthFraction = 0.85f)))
        views.setIcon(
            viewId,
            "setSecondHand",
            Icon.createWithBitmap(
                renderSecondHandBitmap(sizePx, showSecondHand, secondColor, hubColor, Color.parseColor("#18302A"), lengthFraction = 0.96f)
            )
        )
    }

    /**
     * يرسم ساعة عقارب كاملة (للمعاينة المباشرة داخل شاشات Jetpack Compose فقط).
     */
    fun renderAnalogClock(context: Context, sizePx: Int, cfg: WidgetConfig, now: Calendar = Calendar.getInstance()): Bitmap {
        val s = sizePx.coerceIn(96, 480)
        val bmp = renderAnalogDialOnly(context, s, cfg)
        val c = Canvas(bmp)
        val cx = s / 2f; val cy = s / 2f; val r = s * 0.455f
        val cols = resolveDialColors(cfg)
        val shadow = Color.argb(if (cols.isLight) 60 else 125, 0, 0, 0)

        val sec = now.get(Calendar.SECOND) + now.get(Calendar.MILLISECOND) / 1000.0
        val min = now.get(Calendar.MINUTE) + sec / 60.0
        val hr = (now.get(Calendar.HOUR) % 12) + min / 60.0
        drawTaperedHand(c, cx, cy, Math.toRadians(hr * 30.0 - 90.0), r * 0.44f, r * 0.12f, s * 0.036f, s * 0.012f, cols.hourHand, shadow)
        drawTaperedHand(c, cx, cy, Math.toRadians(min * 6.0 - 90.0), r * 0.64f, r * 0.14f, s * 0.025f, s * 0.008f, cols.minuteHand, shadow)

        if (cfg.showSecondHand) {
            val sAngle = Math.toRadians(sec * 6.0 - 90.0)
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cols.secondHand
                strokeWidth = maxOf(1.2f, s * 0.010f)
                strokeCap = Paint.Cap.ROUND
            }
            c.drawLine(
                cx - (r * 0.17f * cos(sAngle)).toFloat(), cy - (r * 0.17f * sin(sAngle)).toFloat(),
                cx + (r * 0.78f * cos(sAngle)).toFloat(), cy + (r * 0.78f * sin(sAngle)).toFloat(),
                secPaint
            )
            c.drawCircle(
                cx - (r * 0.14f * cos(sAngle)).toFloat(), cy - (r * 0.14f * sin(sAngle)).toFloat(),
                maxOf(2f, s * 0.016f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cols.secondHand }
            )
        }

        c.drawCircle(cx, cy, maxOf(4f, s * 0.040f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cols.ring })
        c.drawCircle(cx, cy, maxOf(2f, s * 0.019f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (cols.isTransparent) Color.parseColor("#111816") else cols.bottom
        })
        return bmp
    }

    private fun drawTaperedHand(
        c: Canvas, cx: Float, cy: Float, angleRad: Double,
        length: Float, tail: Float, baseWidth: Float, tipWidth: Float,
        color: Int, shadowColor: Int
    ) {
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()
        val px = -sinA
        val py = cosA
        val hb = baseWidth / 2f
        val ht = tipWidth / 2f
        val path = Path().apply {
            moveTo(cx - tail * cosA + px * hb * 0.7f, cy - tail * sinA + py * hb * 0.7f)
            lineTo(cx + length * cosA + px * ht, cy + length * sinA + py * ht)
            lineTo(cx + length * cosA - px * ht, cy + length * sinA - py * ht)
            lineTo(cx - tail * cosA - px * hb * 0.7f, cy - tail * sinA - py * hb * 0.7f)
            close()
        }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
            setShadowLayer(3f, 0f, 1.5f, shadowColor)
        })
    }

    private fun blendLight(color: Int, factor: Float): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun blendDark(color: Int, factor: Float): Int {
        val r = (Color.red(color) * (1f - factor)).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * (1f - factor)).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * (1f - factor)).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    /** يرسم التصميم الكامل الفاخر لـ «ويدجت ساعة الصلاة الكبيرة» وفق التصميم المختار من الـ 14. */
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
        val design = WidgetDesigns.byId(cfg.designId)
        val pal = WidgetDesigns.toColorSpec(design)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val radius = width * 0.045f

        val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(clip)

        c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), pal.bgTop, pal.bgBottom, Shader.TileMode.CLAMP)
        })

        // Architectural photo backdrop blended only where it complements the design
        val photoRes = when {
            design.pattern == WidgetPattern.MARBLE_VEINS ||
                design.pattern == WidgetPattern.MANUSCRIPT_ILLUMINATED ||
                design.pattern == WidgetPattern.ZEN_MINIMAL ||
                design.pattern == WidgetPattern.FAJR_HORIZON ||
                design.pattern == WidgetPattern.GLASS_FROST ||
                design.pattern == WidgetPattern.MODERN_SPLIT ||
                design.pattern == WidgetPattern.STAR_CRESCENT ||
                design.pattern == WidgetPattern.GOLD_SUNBURST -> null
            cfg.backgroundId == WidgetConfigStore.BG_GRADIENT -> null
            design.photoHintRes != null -> design.photoHintRes
            else -> WidgetConfigStore.resolveBg(cfg.backgroundId).drawableRes
        }
        if (photoRes != null) {
            decodeCached(context, photoRes, width, height)?.let { src ->
                drawCenterCrop(c, src, rect)
                val alpha = if (pal.isLight) 210 else 190
                c.drawRect(rect, Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        Color.argb((alpha * 0.80f).toInt(), Color.red(pal.bgTop), Color.green(pal.bgTop), Color.blue(pal.bgTop)),
                        Color.argb((alpha + 32).coerceAtMost(238), Color.red(pal.bgBottom), Color.green(pal.bgBottom), Color.blue(pal.bgBottom)),
                        Shader.TileMode.CLAMP
                    )
                })
                src.recycle()
            }
        }

        // Bespoke pattern & frame artwork
        WidgetDesignRenderer.drawPattern(c, width.toFloat(), height.toFloat(), radius, design)

        // Tarteely logo (top-right in RTL aesthetic)
        loadLogo(context)?.let { logo ->
            val lh = height * 0.11f
            val lw = lh * (logo.width.toFloat() / logo.height.coerceAtLeast(1))
            val margin = width * 0.042f
            val dst = RectF(width - margin - lw, height * 0.04f, width - margin, height * 0.04f + lh)
            c.drawBitmap(logo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        // 5 Prayer cards styled with the design's bundled Arabic typeface and card geometry
        if (times.isNotEmpty()) {
            val cardsTop = height * (if (cfg.showVerse) 0.56f else 0.62f)
            val cardsBottom = height * (if (cfg.showVerse) 0.84f else 0.90f)
            val sidePad = width * 0.045f
            val gap = width * 0.016f
            val totalW = width - sidePad * 2 - gap * (times.size - 1)
            val cardW = totalW / times.size.coerceAtLeast(1)

            val tf = WidgetDesigns.typeface(context, design, bold = true)
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf; textSize = width * 0.028f; textAlign = Paint.Align.CENTER
            }
            val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cairoFont(context, true); textSize = width * 0.028f; textAlign = Paint.Align.CENTER
            }
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf; textSize = width * 0.017f; textAlign = Paint.Align.CENTER
            }

            times.forEachIndexed { idx, p ->
                val isNext = idx == nextIdx
                val rtlIdx = (times.size - 1) - idx
                val left = sidePad + rtlIdx * (cardW + gap)
                val right = left + cardW
                val cardRect = RectF(left, cardsTop, right, cardsBottom)
                val cardR = when (design.pattern) {
                    WidgetPattern.GOLD_SUNBURST, WidgetPattern.MODERN_SPLIT -> width * 0.010f
                    WidgetPattern.MANUSCRIPT_ILLUMINATED -> width * 0.014f
                    else -> width * 0.024f
                }

                if (isNext) {
                    c.drawRoundRect(
                        RectF(left - 2f, cardsTop - 2f, right + 2f, cardsBottom + 2f), cardR, cardR,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = width * 0.012f
                            color = Color.argb(115, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
                        }
                    )
                }

                c.drawRoundRect(cardRect, cardR, cardR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isNext) pal.cardNextBg else pal.cardColor
                })
                c.drawRoundRect(cardRect, cardR, cardR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = if (isNext) maxOf(3f, width * 0.0052f) else maxOf(1.4f, width * 0.0022f)
                    color = if (isNext) pal.accent else pal.border
                })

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

        // City pill top-left
        if (city.isNotBlank()) {
            c.drawText(
                city, width * 0.048f, height * 0.095f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = WidgetDesigns.typeface(context, design, bold = true)
                    textSize = width * 0.025f
                    color = pal.accent
                    textAlign = Paint.Align.LEFT
                    if (!pal.isLight) setShadowLayer(4f, 0f, 1.5f, Color.argb(165, 0, 0, 0))
                }
            )
        }

        c.restore()

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2.4f, width * 0.0050f)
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
}
