package com.example.data.more

import android.graphics.*
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * محرك رسم الزخارف الهندسية والمعمارية والأنسجة الأصلية لكل تصميم من التصميمات الـ 14.
 * جميع الرسومات إجرائية عالية الدقة بدون أي صور ذوات أرواح وبدون زيادة حجم التطبيق.
 */
object WidgetDesignRenderer {

    private fun alphaColor(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun drawPattern(c: Canvas, w: Float, h: Float, radius: Float, design: WidgetDesignSpec) {
        val acc = design.accent
        val acc2 = design.accentSecondary
        when (design.pattern) {
            WidgetPattern.ROYAL_FILIGREE -> {
                val inset = min(w, h) * 0.045f
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1.4f, w * 0.0028f)
                    color = alphaColor(acc, 155)
                }
                c.drawRoundRect(RectF(inset, inset, w - inset, h - inset), radius * 0.78f, radius * 0.78f, p)
                val inset2 = inset * 1.45f
                p.alpha = 85
                p.strokeWidth = maxOf(0.9f, w * 0.0018f)
                c.drawRoundRect(RectF(inset2, inset2, w - inset2, h - inset2), radius * 0.70f, radius * 0.70f, p)
                val dR = min(w, h) * 0.032f
                drawDiamond(c, inset * 1.4f, inset * 1.4f, dR, alphaColor(acc, 210))
                drawDiamond(c, w - inset * 1.4f, inset * 1.4f, dR, alphaColor(acc, 210))
                drawDiamond(c, inset * 1.4f, h - inset * 1.4f, dR, alphaColor(acc, 210))
                drawDiamond(c, w - inset * 1.4f, h - inset * 1.4f, dR, alphaColor(acc, 210))
            }

            WidgetPattern.ANDALUSIAN_ZELLIJ -> {
                // Soft tiled Zellij diamonds along left & right edges
                val step = min(w, h) * 0.14f
                val tileP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1f, w * 0.002f)
                    color = alphaColor(acc2, 70)
                }
                var y = step * 0.5f
                while (y < h) {
                    drawEightPointStar(c, step * 0.5f, y, step * 0.36f, tileP)
                    drawEightPointStar(c, w - step * 0.5f, y, step * 0.36f, tileP)
                    y += step
                }
                // Moorish horseshoe arch crest across the center-top
                val archP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(2f, w * 0.0042f)
                    color = alphaColor(acc, 165)
                }
                val arch = Path().apply {
                    moveTo(w * 0.14f, h * 0.94f)
                    lineTo(w * 0.14f, h * 0.38f)
                    cubicTo(w * 0.06f, h * 0.14f, w * 0.32f, h * 0.03f, w * 0.50f, h * 0.03f)
                    cubicTo(w * 0.68f, h * 0.03f, w * 0.94f, h * 0.14f, w * 0.86f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.94f)
                }
                c.drawPath(arch, archP)
            }

            WidgetPattern.OTTOMAN_CREST -> {
                // Imperial scalloped medallion bands on top and bottom
                val bandH = h * 0.08f
                val fillBand = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaColor(acc, 38) }
                c.drawRect(0f, 0f, w, bandH, fillBand)
                c.drawRect(0f, h - bandH * 0.7f, w, h, fillBand)
                val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1.6f, w * 0.003f)
                    color = alphaColor(acc, 180)
                }
                c.drawLine(w * 0.06f, bandH, w * 0.94f, bandH, lineP)
                c.drawLine(w * 0.06f, h - bandH * 0.7f, w * 0.94f, h - bandH * 0.7f, lineP)
                // Center Ottoman dome crest
                val cx = w * 0.5f
                val r = min(w, h) * 0.14f
                val crestP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1.6f, w * 0.003f)
                    color = alphaColor(acc, 120)
                }
                c.drawCircle(cx, h * 0.03f, r, crestP)
                drawCrescent(c, cx, h * 0.11f, r * 0.32f, alphaColor(acc, 200))
                // Iznik side curves
                drawTulipFlourish(c, w * 0.055f, h * 0.5f, min(w, h) * 0.12f, alphaColor(acc2, 110))
                drawTulipFlourish(c, w * 0.945f, h * 0.5f, min(w, h) * 0.12f, alphaColor(acc2, 110))
            }

            WidgetPattern.MIHRAB_NICHE -> {
                // Soft inner glow inside pointed Mihrab arch
                val mihrab = Path().apply {
                    moveTo(w * 0.10f, h * 0.96f)
                    lineTo(w * 0.10f, h * 0.42f)
                    cubicTo(w * 0.10f, h * 0.18f, w * 0.34f, h * 0.08f, w * 0.50f, h * 0.03f)
                    cubicTo(w * 0.66f, h * 0.08f, w * 0.90f, h * 0.18f, w * 0.90f, h * 0.42f)
                    lineTo(w * 0.90f, h * 0.96f)
                    close()
                }
                c.drawPath(mihrab, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = alphaColor(acc2, 34)
                    style = Paint.Style.FILL
                })
                c.drawPath(mihrab, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = alphaColor(acc, 175)
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(2f, w * 0.004f)
                })
                // Hanging lantern silhouettes on sides
                drawLantern(c, w * 0.18f, 0f, h * 0.24f, min(w, h) * 0.04f, alphaColor(acc, 175))
                drawLantern(c, w * 0.82f, 0f, h * 0.24f, min(w, h) * 0.04f, alphaColor(acc, 175))
            }

            WidgetPattern.FAJR_HORIZON -> {
                // Radiant dawn sun halo behind horizon
                val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.5f, h * 0.92f, w * 0.58f,
                        alphaColor(acc, 125),
                        Color.TRANSPARENT, Shader.TileMode.CLAMP
                    )
                }
                c.drawCircle(w * 0.5f, h * 0.92f, w * 0.58f, sun)
                // Gentle horizon wave layers
                val wave1 = Path().apply {
                    moveTo(0f, h * 0.84f)
                    quadTo(w * 0.5f, h * 0.72f, w, h * 0.84f)
                    lineTo(w, h); lineTo(0f, h); close()
                }
                c.drawPath(wave1, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaColor(acc2, 48) })
                // Subtle delicate morning stars at top
                drawTinyStars(c, w, h * 0.42f, alphaColor(Color.WHITE, 130), 14, seed = 7)
            }

            WidgetPattern.GLASS_FROST -> {
                // Diagonal specular sheen stripe
                val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w * 0.65f, h * 0.85f,
                        intArrayOf(
                            alphaColor(Color.WHITE, 62),
                            alphaColor(Color.WHITE, 16),
                            alphaColor(acc, 18),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.35f, 0.65f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                c.drawRect(0f, 0f, w, h, sheen)
                // Soft ambient glowing orbs behind glass
                c.drawCircle(w * 0.16f, h * 0.20f, min(w, h) * 0.36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(w * 0.16f, h * 0.20f, min(w, h) * 0.36f, alphaColor(acc, 65), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                })
                c.drawCircle(w * 0.86f, h * 0.84f, min(w, h) * 0.38f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(w * 0.86f, h * 0.84f, min(w, h) * 0.38f, alphaColor(Color.WHITE, 42), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                })
                // Inner crisp frost rim
                val inset = maxOf(3f, min(w, h) * 0.015f)
                c.drawRoundRect(
                    RectF(inset, inset, w - inset, h - inset), radius * 0.9f, radius * 0.9f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = maxOf(1.2f, w * 0.002f)
                        color = alphaColor(Color.WHITE, 95)
                    }
                )
            }

            WidgetPattern.MARBLE_VEINS -> {
                // Organic subtle Carrara marble veins in soft grey + gold leaf
                val greyVein = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = maxOf(1.2f, min(w, h) * 0.007f)
                    color = Color.argb(36, 95, 102, 100)
                }
                val goldVein = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = maxOf(0.8f, min(w, h) * 0.0038f)
                    color = alphaColor(acc, 78)
                }
                val v1 = Path().apply {
                    moveTo(0f, h * 0.22f)
                    cubicTo(w * 0.28f, h * 0.36f, w * 0.45f, h * 0.08f, w * 0.78f, h * 0.30f)
                    cubicTo(w * 0.88f, h * 0.37f, w * 0.94f, h * 0.28f, w, h * 0.34f)
                }
                val v2 = Path().apply {
                    moveTo(w * 0.08f, h)
                    cubicTo(w * 0.32f, h * 0.70f, w * 0.58f, h * 0.86f, w * 0.96f, h * 0.48f)
                }
                val v3 = Path().apply {
                    moveTo(w * 0.16f, 0f)
                    cubicTo(w * 0.36f, h * 0.24f, w * 0.62f, h * 0.18f, w * 0.88f, 0f)
                }
                c.drawPath(v1, greyVein)
                c.drawPath(v2, greyVein)
                c.drawPath(v3, goldVein)
                c.drawPath(v2, goldVein)
                val inset = min(w, h) * 0.04f
                c.drawRoundRect(
                    RectF(inset, inset, w - inset, h - inset), radius * 0.8f, radius * 0.8f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = maxOf(1.2f, w * 0.0022f)
                        color = alphaColor(acc, 115)
                    }
                )
            }

            WidgetPattern.GOLD_SUNBURST -> {
                // Art-Deco geometric sunburst rays radiating subtly from top-right
                val cx = w * 0.84f
                val cy = h * 0.20f
                val rayP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = alphaColor(acc, 24)
                    strokeWidth = maxOf(1.4f, w * 0.003f)
                }
                val maxR = maxOf(w, h) * 1.15f
                for (i in 0 until 24) {
                    val a = Math.toRadians(i * 15.0)
                    c.drawLine(cx, cy, cx + (maxR * cos(a)).toFloat(), cy + (maxR * sin(a)).toFloat(), rayP)
                }
                // Chamfered octagon gold inner border
                val m = min(w, h) * 0.045f
                val ch = m * 1.4f
                val oct = Path().apply {
                    moveTo(m + ch, m); lineTo(w - m - ch, m); lineTo(w - m, m + ch)
                    lineTo(w - m, h - m - ch); lineTo(w - m - ch, h - m); lineTo(m + ch, h - m)
                    lineTo(m, h - m - ch); lineTo(m, m + ch); close()
                }
                c.drawPath(oct, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1.8f, w * 0.0036f)
                    color = alphaColor(acc, 195)
                })
            }

            WidgetPattern.MANUSCRIPT_ILLUMINATED -> {
                // Subtle aged parchment grain flecks
                val speck = Paint(Paint.ANTI_ALIAS_FLAG)
                for (i in 0 until 32) {
                    val sx = ((i * 73 + 19) % 100) / 100f * w
                    val sy = ((i * 41 + 37) % 100) / 100f * h
                    speck.color = Color.argb(18 + (i % 15), 112, 74, 34)
                    c.drawCircle(sx, sy, maxOf(1f, min(w, h) * 0.004f), speck)
                }
                // Illuminated double cartouche margin + teal accents
                val m = min(w, h) * 0.042f
                val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(2f, w * 0.0036f)
                    color = alphaColor(acc, 185)
                }
                val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1f, w * 0.0018f)
                    color = alphaColor(acc2, 130)
                }
                c.drawRoundRect(RectF(m, m, w - m, h - m), radius * 0.65f, radius * 0.65f, p1)
                val m2 = m * 1.55f
                c.drawRoundRect(RectF(m2, m2, w - m2, h - m2), radius * 0.55f, radius * 0.55f, p2)
                // Four corner Shamsa rosettes
                val sr = min(w, h) * 0.052f
                drawEightPointStar(c, m * 1.7f, m * 1.7f, sr, p1)
                drawEightPointStar(c, w - m * 1.7f, m * 1.7f, sr, p1)
                drawEightPointStar(c, m * 1.7f, h - m * 1.7f, sr, p1)
                drawEightPointStar(c, w - m * 1.7f, h - m * 1.7f, sr, p1)
            }

            WidgetPattern.STAR_CRESCENT -> {
                // Deep cosmos glow + crescent moon emblem + geometric stars
                c.drawCircle(w * 0.14f, h * 0.24f, min(w, h) * 0.34f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(w * 0.14f, h * 0.24f, min(w, h) * 0.34f, alphaColor(acc, 55), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                })
                drawCrescent(c, w * 0.12f, h * 0.22f, min(w, h) * 0.11f, alphaColor(acc, 210))
                drawTinyStars(c, w, h, alphaColor(acc, 185), 24, seed = 23)
                val starP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1f, w * 0.002f)
                    color = alphaColor(acc2, 110)
                }
                drawEightPointStar(c, w * 0.90f, h * 0.22f, min(w, h) * 0.07f, starP)
                drawEightPointStar(c, w * 0.84f, h * 0.38f, min(w, h) * 0.036f, starP)
            }

            WidgetPattern.CLASSIC_LEDGER -> {
                val m = min(w, h) * 0.05f
                val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1.2f, w * 0.0024f)
                    color = alphaColor(acc, 120)
                }
                c.drawRoundRect(RectF(m, m, w - m, h - m), radius * 0.72f, radius * 0.72f, lineP)
                c.drawLine(m * 1.6f, h * 0.56f, w - m * 1.6f, h * 0.56f, Paint(lineP).apply { alpha = 75 })
            }

            WidgetPattern.MODERN_SPLIT -> {
                // Bold teal side accent bar + sleek diagonal geometric triangle
                val barW = maxOf(6f, w * 0.016f)
                c.drawRect(w - barW, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, 0f, h, acc, acc2, Shader.TileMode.CLAMP)
                })
                val tri = Path().apply {
                    moveTo(0f, 0f); lineTo(w * 0.34f, 0f); lineTo(0f, h * 0.65f); close()
                }
                c.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaColor(acc, 22) })
            }

            WidgetPattern.NABAWI_DOME -> {
                // Iconic green dome silhouette + colonnade arches along lower edge
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(w * 0.5f, h * 0.16f, min(w, h) * 0.56f, alphaColor(acc, 62), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                }
                c.drawCircle(w * 0.5f, h * 0.16f, min(w, h) * 0.56f, glow)
                val domeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1.6f, w * 0.003f)
                    color = alphaColor(acc, 145)
                }
                val dome = Path().apply {
                    moveTo(w * 0.30f, h * 0.94f)
                    lineTo(w * 0.30f, h * 0.42f)
                    cubicTo(w * 0.30f, h * 0.18f, w * 0.44f, h * 0.08f, w * 0.50f, h * 0.04f)
                    cubicTo(w * 0.56f, h * 0.08f, w * 0.70f, h * 0.18f, w * 0.70f, h * 0.42f)
                    lineTo(w * 0.70f, h * 0.94f)
                }
                c.drawPath(dome, domeP)
                // Colonnade row across bottom
                val colCount = 5
                val colW = w * 0.16f
                val startX = (w - colCount * colW) / 2f
                val archLine = Paint(domeP).apply { alpha = 75 }
                for (i in 0 until colCount) {
                    val x0 = startX + i * colW + colW * 0.1f
                    val x1 = startX + (i + 1) * colW - colW * 0.1f
                    val mid = (x0 + x1) / 2f
                    val a = Path().apply {
                        moveTo(x0, h * 0.95f)
                        lineTo(x0, h * 0.78f)
                        quadTo(mid, h * 0.66f, x1, h * 0.78f)
                        lineTo(x1, h * 0.95f)
                    }
                    c.drawPath(a, archLine)
                }
            }

            WidgetPattern.ZEN_MINIMAL -> {
                // Ultra-minimal OLED hairline horizon arc
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1f, w * 0.0018f)
                    color = alphaColor(acc, 95)
                }
                c.drawLine(w * 0.12f, h * 0.90f, w * 0.88f, h * 0.90f, p)
                c.drawCircle(w * 0.5f, h * 0.90f, maxOf(2.5f, min(w, h) * 0.012f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaColor(acc, 180) })
            }
        }
    }

    /** يرسم زخرفة المينا الفريدة حسب `design.dialStyle` داخل ساعة العقارب. */
    fun drawDialOrnament(c: Canvas, cx: Float, cy: Float, r: Float, design: WidgetDesignSpec, ringColor: Int) {
        when (design.dialStyle) {
            WidgetDialStyle.SCALLOPED_STAR -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1f, r * 0.016f)
                    color = alphaColor(ringColor, 78)
                }
                drawEightPointStar(c, cx, cy, r * 0.48f, p)
            }
            WidgetDialStyle.SUNBURST, WidgetDialStyle.CHRONO_BOLD -> {
                val rayP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = alphaColor(ringColor, if (design.dialStyle == WidgetDialStyle.CHRONO_BOLD) 36 else 22)
                    strokeWidth = maxOf(1f, r * 0.014f)
                }
                for (i in 0 until 12) {
                    val a = Math.toRadians(i * 30.0)
                    c.drawLine(cx + (r * 0.18f * cos(a)).toFloat(), cy + (r * 0.18f * sin(a)).toFloat(),
                        cx + (r * 0.78f * cos(a)).toFloat(), cy + (r * 0.78f * sin(a)).toFloat(), rayP)
                }
            }
            WidgetDialStyle.ASTROLABE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1f, r * 0.015f)
                    color = alphaColor(ringColor, 95)
                }
                c.drawCircle(cx, cy, r * 0.42f, p)
                c.drawCircle(cx, cy - r * 0.14f, r * 0.28f, Paint(p).apply { alpha = 55 })
                c.drawLine(cx - r * 0.42f, cy, cx + r * 0.42f, cy, Paint(p).apply { alpha = 55 })
            }
            WidgetDialStyle.CELESTIAL -> {
                drawCrescent(c, cx, cy - r * 0.28f, r * 0.12f, alphaColor(ringColor, 120))
                drawTinyStars(c, r * 2f, r * 2f, alphaColor(ringColor, 120), 6, seed = 11, ox = cx - r, oy = cy - r)
            }
            WidgetDialStyle.GREEN_DOME, WidgetDialStyle.ARCH_HALO -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1f, r * 0.018f)
                    color = alphaColor(ringColor, 85)
                }
                c.drawArc(RectF(cx - r * 0.52f, cy - r * 0.52f, cx + r * 0.52f, cy + r * 0.52f), 200f, 140f, false, p)
            }
            WidgetDialStyle.OPEN_HORIZON -> {
                c.drawArc(RectF(cx - r * 0.75f, cy + r * 0.08f, cx + r * 0.75f, cy + r * 0.90f), 190f, 160f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = maxOf(1.4f, r * 0.022f)
                    color = alphaColor(ringColor, 95)
                })
            }
            else -> Unit
        }
    }

    private fun drawDiamond(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Path().apply {
            moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
        }
        c.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawEightPointStar(c: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val r2 = r * 0.707f
        val p = Path()
        for (i in 0 until 2) {
            val offset = i * Math.PI / 4.0
            for (k in 0 until 4) {
                val a = offset + k * Math.PI / 2.0
                val x = cx + (r * if (i == 0) 1f else 0.96f) * cos(a).toFloat()
                val y = cy + (r * if (i == 0) 1f else 0.96f) * sin(a).toFloat()
                if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
        }
        c.drawPath(p, paint)
        if (r2 > 0f) c.drawCircle(cx, cy, r2 * 0.2f, paint)
    }

    private fun drawCrescent(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val outer = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val inner = Path().apply { addCircle(cx + r * 0.36f, cy - r * 0.14f, r * 0.82f, Path.Direction.CW) }
        outer.op(inner, Path.Op.DIFFERENCE)
        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawTulipFlourish(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.2f, r * 0.08f)
            this.color = color
        }
        val path = Path().apply {
            moveTo(cx, cy + r * 0.7f)
            quadTo(cx - r * 0.45f, cy, cx, cy - r * 0.7f)
            quadTo(cx + r * 0.45f, cy, cx, cy + r * 0.7f)
        }
        c.drawPath(path, p)
    }

    private fun drawLantern(c: Canvas, cx: Float, topY: Float, cordLen: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = maxOf(1.2f, r * 0.14f)
            style = Paint.Style.STROKE
        }
        c.drawLine(cx, topY, cx, topY + cordLen, p)
        val body = Path().apply {
            moveTo(cx, topY + cordLen)
            lineTo(cx - r * 0.65f, topY + cordLen + r * 0.55f)
            lineTo(cx - r * 0.50f, topY + cordLen + r * 1.45f)
            lineTo(cx, topY + cordLen + r * 1.85f)
            lineTo(cx + r * 0.50f, topY + cordLen + r * 1.45f)
            lineTo(cx + r * 0.65f, topY + cordLen + r * 0.55f)
            close()
        }
        c.drawPath(body, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = alphaColor(color, 65)
            style = Paint.Style.FILL
        })
        c.drawPath(body, p)
    }

    private fun drawTinyStars(
        c: Canvas, w: Float, h: Float, color: Int, count: Int, seed: Int, ox: Float = 0f, oy: Float = 0f
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until count) {
            val fx = ((i * 37 + seed * 13 + 7) % 97) / 97f
            val fy = ((i * 53 + seed * 29 + 11) % 91) / 91f
            val r = maxOf(1.2f, min(w, h) * (0.005f + (i % 3) * 0.003f))
            p.color = alphaColor(color, 95 + (i % 4) * 35)
            c.drawCircle(ox + fx * w, oy + fy * h, r, p)
        }
    }
}
