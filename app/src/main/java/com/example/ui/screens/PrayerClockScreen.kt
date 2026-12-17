package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerTimeItem
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private val EmeraldDeep = Color(0xFF06301F)
private val EmeraldCard = Color(0xFF0A4630)
private val GoldLight = Color(0xFFE9C86A)
private val GoldDeep = Color(0xFFB8912F)

/**
 * شاشة الساعة: ساعة عقارب حقيقية + الوقت الرقمي + التاريخ الهجري والميلادي
 * + الصلاة القادمة والعداد + مواقيت الصلوات الخمس في بطاقات ذهبية.
 * كل البيانات من نظام المواقيت الفعلي في التطبيق.
 */
@Composable
fun PrayerClockScreen(viewModel: TarteeliViewModel, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val prayerData by viewModel.prayerTimes.collectAsState()
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000)
        }
    }

    val five = remember(prayerData) {
        val wanted = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
        wanted.mapNotNull { name -> prayerData.allPrayers.firstOrNull { it.nameArabic == name } }
    }
    val next = remember(prayerData, now) { nextPrayer(five, now) }
    val remaining = remember(next, now) { remainingSeconds(next, now) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EmeraldDeep)
            .testTag("prayer_clock_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .border(2.dp, Brush.verticalGradient(listOf(GoldLight, GoldDeep)), RoundedCornerShape(20.dp))
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("clock_back")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = GoldLight)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(prayerData.gregorianDateFormatted, color = GoldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(prayerData.hijriDateFormatted, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(6.dp))
            AnalogClock(now = now, size = 190.dp)
            Spacer(Modifier.height(8.dp))

            val hh = now.get(Calendar.HOUR).let { if (it == 0) 12 else it }
            val mm = now.get(Calendar.MINUTE).toString().padStart(2, '0')
            val amPm = if (now.get(Calendar.AM_PM) == Calendar.PM) "م" else "ص"
            Text("$hh:$mm $amPm", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)

            Spacer(Modifier.height(10.dp))
            GoldPill {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الصلاة القادمة: ${next?.nameArabic ?: "—"}", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            GoldPill {
                Text(
                    "باقي ${formatRemaining(remaining)}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.testTag("clock_countdown")
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                five.forEach { item ->
                    PrayerCard(
                        item = item,
                        highlighted = item.nameArabic == next?.nameArabic,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Place, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                Text(
                    prayerData.locationName.ifBlank { "موقعك" },
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun GoldPill(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = EmeraldCard,
        modifier = Modifier.border(1.dp, GoldDeep.copy(alpha = 0.7f), RoundedCornerShape(50))
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { content() }
    }
}

@Composable
private fun PrayerCard(item: PrayerTimeItem, highlighted: Boolean, modifier: Modifier = Modifier) {
    val borderColor = if (highlighted) GoldLight else GoldDeep.copy(alpha = 0.55f)
    Column(
        modifier = modifier
            .border(if (highlighted) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .background(if (highlighted) EmeraldCard else EmeraldDeep, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("clock_prayer_${item.nameEnglish.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(item.nameArabic, color = if (highlighted) GoldLight else Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
        Text(
            item.timeFormatted,
            color = if (highlighted) GoldLight else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

/** ساعة عقارب حقيقية بتتحرك كل ثانية. */
@Composable
private fun AnalogClock(now: Calendar, size: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(size).testTag("clock_face")) {
        val r = size.toPx() / 2f
        val c = Offset(r, r)
        drawCircle(color = EmeraldCard, radius = r, center = c)
        drawCircle(color = GoldDeep, radius = r, center = c, style = Stroke(width = 6f))
        drawCircle(color = GoldLight.copy(alpha = 0.35f), radius = r * 0.92f, center = c, style = Stroke(width = 2f))

        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30 - 90).toDouble())
            val outer = Offset(c.x + (r * 0.86f * cos(angle)).toFloat(), c.y + (r * 0.86f * sin(angle)).toFloat())
            val inner = Offset(c.x + (r * 0.74f * cos(angle)).toFloat(), c.y + (r * 0.74f * sin(angle)).toFloat())
            drawLine(color = GoldLight, start = inner, end = outer, strokeWidth = 4f, cap = StrokeCap.Round)
        }

        val hour = now.get(Calendar.HOUR)
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)
        fun hand(angleDeg: Float, length: Float, width: Float, color: Color) {
            val a = Math.toRadians((angleDeg - 90).toDouble())
            drawLine(
                color = color,
                start = c,
                end = Offset(c.x + (length * cos(a)).toFloat(), c.y + (length * sin(a)).toFloat()),
                strokeWidth = width,
                cap = StrokeCap.Round
            )
        }
        hand((hour % 12) * 30f + minute * 0.5f, r * 0.5f, 9f, Color.White)
        hand(minute * 6f, r * 0.72f, 6f, Color.White)
        hand(second * 6f, r * 0.8f, 3f, Color(0xFFE05A4F))
        drawCircle(color = GoldLight, radius = 7f, center = c)
    }
}

private fun nextPrayer(prayers: List<PrayerTimeItem>, now: Calendar): PrayerTimeItem? {
    val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    return prayers.firstOrNull { it.hour24 * 60 + it.minute > minutesNow } ?: prayers.firstOrNull()
}

private fun remainingSeconds(item: PrayerTimeItem?, now: Calendar): Long {
    if (item == null) return 0
    val target = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, item.hour24)
        set(Calendar.MINUTE, item.minute)
        set(Calendar.SECOND, 0)
    }
    if (!target.after(now)) target.add(Calendar.DAY_OF_YEAR, 1)
    return (target.timeInMillis - now.timeInMillis) / 1000
}

private fun formatRemaining(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return "%d:%02d:%02d".format(h, m, s)
}
