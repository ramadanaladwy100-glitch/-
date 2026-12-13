package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import com.example.data.model.PrayerTimeItem
import com.example.data.model.PrayerTimesData
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * سماء حقيقية ورا كارت المواقيت: لون السما بيتغيّر تدريجي مع الساعة الحقيقية،
 * والشمس والقمر بيتحركوا في مسارهم، والنجوم بتظهر بالليل وتختفي بالنهار.
 * الرسم كله تدرجات لونية ودواير صغيرة — مفيش صور ولا فيديو ولا حركة تقيلة،
 * وبيتعاد رسمه مرة كل ٣٠ ثانية بس.
 */

private class SkyStop(val minute: Float, val zenith: Color, val horizon: Color, val stars: Float)

private data class SkyNow(val zenith: Color, val mid: Color, val horizon: Color, val stars: Float, val sun: Offset?, val moon: Offset?)

private fun minuteOf(t: PrayerTimeItem) = t.hour24 * 60f + t.minute

/** دقيقة اليوم الحالية، بتتحدّث كل ٣٠ ثانية. */
@Composable
fun rememberSkyMinute(): Float {
    fun nowMinute(): Float {
        val c = java.util.Calendar.getInstance()
        return c.get(java.util.Calendar.HOUR_OF_DAY) * 60f +
            c.get(java.util.Calendar.MINUTE) + c.get(java.util.Calendar.SECOND) / 60f
    }
    var minute by remember { mutableFloatStateOf(nowMinute()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            minute = nowMinute()
        }
    }
    return minute
}

private fun stopsFor(d: PrayerTimesData): List<SkyStop> {
    val fajr = minuteOf(d.fajr)
    val sunrise = minuteOf(d.sunrise)
    val dhuhr = minuteOf(d.dhuhr)
    val asr = minuteOf(d.asr)
    val maghrib = minuteOf(d.maghrib)
    val isha = minuteOf(d.isha)
    val raw = listOf(
        SkyStop(0f, Color(0xFF05081C), Color(0xFF0B1533), 1f),
        SkyStop(fajr - 70f, Color(0xFF070C24), Color(0xFF16224A), 1f),
        SkyStop(fajr - 25f, Color(0xFF111B40), Color(0xFF5C3B6B), 0.55f),
        SkyStop(sunrise - 15f, Color(0xFF233C6B), Color(0xFFC9764A), 0.12f),
        SkyStop(sunrise, Color(0xFF3A6CA6), Color(0xFFF0AE6A), 0f),
        SkyStop(sunrise + 40f, Color(0xFF4A86C0), Color(0xFFA9D3EC), 0f),
        SkyStop(dhuhr, Color(0xFF3B84C9), Color(0xFFD3EAF8), 0f),
        SkyStop(asr, Color(0xFF4C7CB0), Color(0xFFF3D79B), 0f),
        SkyStop(maghrib - 25f, Color(0xFF3D4A7A), Color(0xFFE0753B), 0f),
        SkyStop(maghrib, Color(0xFF26305C), Color(0xFFC34E2A), 0f),
        SkyStop(maghrib + 30f, Color(0xFF141C3F), Color(0xFF4A2E52), 0.4f),
        SkyStop(isha, Color(0xFF080D24), Color(0xFF101C3A), 0.9f),
        SkyStop(1440f, Color(0xFF05081C), Color(0xFF0B1533), 1f)
    )
    // لازم الترتيب يطلع صاعد؛ لو وقت صلاة جه غريب بنشيل النقطة الشاذة بدل ما الحساب يبوظ
    val out = ArrayList<SkyStop>(raw.size)
    for (s in raw.sortedBy { it.minute }) {
        val minute = s.minute.coerceIn(0f, 1440f)
        if (out.isEmpty() || minute - out.last().minute > 0.5f) out.add(SkyStop(minute, s.zenith, s.horizon, s.stars))
    }
    if (out.isEmpty()) out.add(SkyStop(0f, Color(0xFF05081C), Color(0xFF0B1533), 1f))
    return out
}

private fun lerp(a: Color, b: Color, f: Float): Color = Color(
    red = a.red + (b.red - a.red) * f,
    green = a.green + (b.green - a.green) * f,
    blue = a.blue + (b.blue - a.blue) * f,
    alpha = 1f
)

private fun skyAt(d: PrayerTimesData, minute: Float): SkyNow {
    val stops = stopsFor(d)
    var i = 0
    while (i < stops.size - 1 && minute > stops[i + 1].minute) i++
    val a = stops[i]
    val b = stops[(i + 1).coerceAtMost(stops.size - 1)]
    val span = (b.minute - a.minute).takeIf { it > 0.5f } ?: 1f
    val f = ((minute - a.minute) / span).coerceIn(0f, 1f)
    val zenith = lerp(a.zenith, b.zenith, f)
    val horizon = lerp(a.horizon, b.horizon, f)

    // مسار الشمس من الشروق للمغرب، ومسار القمر بالليل
    val sunrise = minuteOf(d.sunrise)
    val maghrib = minuteOf(d.maghrib)
    val fajr = minuteOf(d.fajr)
    var sun: Offset? = null
    var moon: Offset? = null
    if (minute in sunrise..maghrib) {
        val t = ((minute - sunrise) / (maghrib - sunrise).coerceAtLeast(1f)).coerceIn(0f, 1f)
        // مسار الشمس والقمر في النص العلوي من الكارت عشان ما يغطّوش الكلام
        sun = Offset(0.12f + 0.76f * t, 0.048f - 0.022f * sin(PI * t).toFloat())
    } else {
        val nightLen = (1440f - maghrib) + fajr
        val since = if (minute >= maghrib) minute - maghrib else (1440f - maghrib) + minute
        val t = (since / nightLen.coerceAtLeast(1f)).coerceIn(0f, 1f)
        moon = Offset(0.14f + 0.72f * t, 0.048f - 0.020f * sin(PI * t).toFloat())
    }
    return SkyNow(zenith, lerp(zenith, horizon, 0.55f), horizon,
        a.stars + (b.stars - a.stars) * f, sun, moon)
}

private class Star(val x: Float, val y: Float, val r: Float, val alpha: Float)

private fun buildStars(): List<Star> {
    val rnd = Random(7)
    return List(46) {
        Star(
            x = rnd.nextFloat(),
            y = rnd.nextFloat() * 0.72f,
            r = 0.7f + rnd.nextFloat() * 1.5f,
            alpha = 0.35f + rnd.nextFloat() * 0.65f
        )
    }
}

@Composable
fun SkyBackdrop(
    prayerData: PrayerTimesData,
    modifier: Modifier = Modifier,
    /** تعتيم خفيف فوق السما عشان الكلام الأبيض يفضل مقروء في كل الأوقات */
    scrim: Float = 0.34f,
    /** لدقّة الساعة في اللقطات والاختبارات بس؛ في التطبيق بيسيبها فاضية ويقرا الساعة الحقيقية */
    minuteOverride: Float? = null
) {
    val liveMinute = rememberSkyMinute()
    val minute = minuteOverride ?: liveMinute
    val sky = remember(minute, prayerData) { skyAt(prayerData, minute) }
    val stars = remember { buildStars() }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(sky.zenith, sky.mid, sky.horizon)))
            if (sky.stars > 0.03f) {
                for (s in stars) {
                    drawCircle(
                        color = Color.White.copy(alpha = (sky.stars * s.alpha).coerceIn(0f, 1f)),
                        radius = s.r * density,
                        center = Offset(s.x * size.width, s.y * size.height)
                    )
                }
            }
            sky.sun?.let { p ->
                val center = Offset(p.x * size.width, p.y * size.height)
                val r = size.minDimension * 0.022f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x66FFF0B8), Color(0x00FFF0B8)),
                        center = center,
                        radius = r * 2.6f
                    ),
                    radius = r * 2.6f,
                    center = center
                )
                drawCircle(color = Color(0xFFFFF4CC).copy(alpha = 0.9f), radius = r, center = center)
            }
            sky.moon?.let { p ->
                val center = Offset(p.x * size.width, p.y * size.height)
                val r = size.minDimension * 0.020f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x44E8F0FF), Color(0x00E8F0FF)),
                        center = center,
                        radius = r * 2.8f
                    ),
                    radius = r * 2.8f,
                    center = center
                )
                // الهلال: قوسين بيتقاطعوا (EvenOdd) من غير ما نرسم دايرة بلون الخلفية
                val crescent = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
                    addOval(Rect(center.x - r * 0.25f, center.y - r * 1.15f, center.x + r * 1.75f, center.y + r * 0.85f))
                }
                drawPath(crescent, Color(0xFFF3F7FF))
            }
            if (scrim > 0f) drawRect(Color.Black.copy(alpha = scrim))
        }
    }
}
