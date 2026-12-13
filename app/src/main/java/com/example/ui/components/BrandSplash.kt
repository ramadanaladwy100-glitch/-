package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * مقدمة التطبيق: اللوجو بيتحرك ناعم (النجمة بتلف وبتلمع، الهلال بيظهر، والاسم بيدخل)
 * في حوالي ١.٨ ثانية، وأي لمسة بتخطيها. كله مرسوم بالكود — مفيش صور ولا فيديو،
 * والحركة بتقف بعد ثانيتين فمفيش أي سحب على البطارية.
 */
@Composable
fun BrandSplash(
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
    /** لدقّة اللقطات والاختبارات بس: لو اتحطت بتوقف الحركة وتثبّت الشكل عند اللحظة دي */
    progressOverride: Float? = null
) {
    val gold = Color(0xFFD4AF37)
    val deep = Color(0xFF07281C)
    val mid = Color(0xFF0E3B2A)

    val anim = remember { Animatable(0f) }
    if (progressOverride == null) {
        LaunchedEffect(Unit) {
            anim.animateTo(1f, tween(durationMillis = 1750, easing = LinearOutSlowInEasing))
            onDone()
        }
    }
    val t = progressOverride ?: anim.value

    fun ease(x: Float) = x.coerceIn(0f, 1f)

    val starIn = ease(t / 0.30f)
    val spin = ease((t - 0.05f) / 0.75f) * 90f
    val shimmer = ease((t - 0.35f) / 0.45f)
    val crescentIn = ease((t - 0.22f) / 0.40f)
    val titleIn = ease((t - 0.45f) / 0.35f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(deep, mid, Color(0xFF14503A))))
            .clickable { onDone() }
            .testTag("brand_splash"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outer = size.minDimension * 0.42f * (0.72f + 0.28f * starIn)
                    val inner = outer * 0.44f

                    // النجمة الثمانية
                    rotate(degrees = spin, pivot = Offset(cx, cy)) {
                        val star = Path()
                        val points = 8
                        for (i in 0 until points * 2) {
                            val r = if (i % 2 == 0) outer else inner
                            val a = (-PI / 2) + i * PI / points
                            val x = cx + (r * cos(a)).toFloat()
                            val y = cy + (r * sin(a)).toFloat()
                            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                        }
                        star.close()
                        drawPath(star, color = gold.copy(alpha = 0.25f + 0.75f * starIn))
                    }

                    // لمعة بتعدّي على النجمة
                    if (shimmer > 0f && shimmer < 1f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.55f * (1f - shimmer)), Color.Transparent),
                                center = Offset(cx - outer + 2f * outer * shimmer, cy),
                                radius = outer * 0.8f
                            ),
                            radius = outer * 0.8f,
                            center = Offset(cx - outer + 2f * outer * shimmer, cy)
                        )
                    }

                    // الهلال: قوسين بيتقاطعوا
                    if (crescentIn > 0f) {
                        val cr = outer * 0.42f * (0.6f + 0.4f * crescentIn)
                        val moonCenter = Offset(cx + outer * 0.10f, cy - outer * 0.02f)
                        val crescent = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addOval(
                                androidx.compose.ui.geometry.Rect(
                                    moonCenter.x - cr, moonCenter.y - cr,
                                    moonCenter.x + cr, moonCenter.y + cr
                                )
                            )
                            addOval(
                                androidx.compose.ui.geometry.Rect(
                                    moonCenter.x - cr * 0.25f, moonCenter.y - cr * 1.15f,
                                    moonCenter.x + cr * 1.75f, moonCenter.y + cr * 0.85f
                                )
                            )
                        }
                        drawPath(crescent, Color(0xFFFFF0B8).copy(alpha = crescentIn))
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "ترتيلي",
                color = Color(0xFFFFF3CC),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 40.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = titleIn
                    translationY = (1f - titleIn) * 26f
                }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "القرآن الكريم ومواقيت الصلاة",
                color = gold.copy(alpha = 0.85f),
                fontSize = 14.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = titleIn
                    translationY = (1f - titleIn) * 18f
                }
            )
        }
    }
}
