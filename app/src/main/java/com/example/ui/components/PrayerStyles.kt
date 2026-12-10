package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerTimeItem
import com.example.data.model.PrayerTimesData

/** أشكال كارت مواقيت الصلاة اللي المستخدم يختار منها. */
object PrayerStyles {
    const val PREFS = "tarteeli_prayer_style"
    const val KEY = "style"
    const val CLASSIC = 0
    const val LANTERN = 1
    const val CRESCENT = 2

    data class StyleOption(val id: Int, val title: String)

    val options = listOf(
        StyleOption(CLASSIC, "الحالي"),
        StyleOption(LANTERN, "فوانيس"),
        StyleOption(CRESCENT, "هلال")
    )

    fun get(ctx: Context): Int =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, CLASSIC)

    fun set(ctx: Context, id: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, id).apply()
    }
}

/** هلال مرسوم بالكود (مفيش صور ولا كائنات حية). */
@Composable
fun CrescentShape(color: Color, modifier: Modifier = Modifier, sizeDp: Int = 26) {
    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val outer = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(Offset(0f, 0f), Size(this@Canvas.size.width, this@Canvas.size.height)))
        }
        val cut = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    Offset(this@Canvas.size.width * 0.26f, -this@Canvas.size.height * 0.10f),
                    Size(this@Canvas.size.width, this@Canvas.size.height)
                )
            )
        }
        val crescent = Path().apply { op(outer, cut, PathOperation.Difference) }
        drawPath(crescent, color)
    }
}

/** فانوس مرسوم بالكود: جسم + قبّة + خيط + نور. */
@Composable
fun LanternShape(color: Color, modifier: Modifier = Modifier, heightDp: Int = 46) {
    Canvas(modifier = modifier.size((heightDp * 0.55f).dp, heightDp.dp)) {
        val w = size.width
        val h = size.height
        // الخيط
        drawLine(color.copy(alpha = 0.55f), Offset(w / 2f, 0f), Offset(w / 2f, h * 0.12f), strokeWidth = 1.6f)
        // القبّة
        val dome = Path().apply {
            moveTo(w * 0.12f, h * 0.30f)
            quadraticBezierTo(w * 0.5f, h * 0.02f, w * 0.88f, h * 0.30f)
            close()
        }
        drawPath(dome, color)
        // الجسم
        drawRoundRect(
            color = color.copy(alpha = 0.9f),
            topLeft = Offset(w * 0.14f, h * 0.32f),
            size = Size(w * 0.72f, h * 0.46f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f)
        )
        // النور جوه الفانوس
        drawRoundRect(
            color = Color(0xFFFFF3C4).copy(alpha = 0.9f),
            topLeft = Offset(w * 0.26f, h * 0.40f),
            size = Size(w * 0.48f, h * 0.30f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f)
        )
        // القاعدة
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.22f, h * 0.80f),
            size = Size(w * 0.56f, h * 0.12f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f)
        )
    }
}

/** صف الزينة: هلال وفوانيس معلّقة. */
@Composable
fun RamadanDecorRow(color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            LanternShape(color.copy(alpha = 0.85f), heightDp = 34)
            LanternShape(color.copy(alpha = 0.60f), heightDp = 26)
        }
        CrescentShape(color, sizeDp = 24)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            LanternShape(color.copy(alpha = 0.60f), heightDp = 26)
            LanternShape(color.copy(alpha = 0.85f), heightDp = 34)
        }
    }
}

/** شكل «فوانيس»: أخضر غامق بزينة رمضان، كارت كبير للصلاة الجاية، وقائمة نضيفة للخمس. */
@Composable
fun PrayerTimesCardLantern(
    prayerData: PrayerTimesData,
    nextName: String,
    remaining: String,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val deep = Color(0xFF06251B)
    val mid = Color(0xFF0E3B2A)
    val gold = Color(0xFFD4AF37)
    Card(
        modifier = modifier.fillMaxWidth().testTag("prayer_times_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(deep, mid)))
                .border(1.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RamadanDecorRow(color = gold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            prayerData.locationName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(prayerData.hijriDateFormatted, color = gold, fontSize = 11.sp)
                    }
                    if (onOpenSettings != null) {
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { onOpenSettings() }.testTag("prayer_style_settings")
                        ) {
                            Text(
                                "الإعدادات",
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("الصلاة الجاية", color = gold.copy(alpha = 0.9f), fontSize = 11.sp)
                        Text(
                            nextName,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            remaining,
                            color = Color(0xFFB9F6CA),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("باقي على الأذان", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                    }
                }

                PrayerListClean(prayerData = prayerData, accent = gold, onDark = true)
            }
        }
    }
}

/** شكل «هلال»: كريمي هادي بأخضر، والزينة خفيفة، وقائمة الخمس تحته. */
@Composable
fun PrayerTimesCardCrescent(
    prayerData: PrayerTimesData,
    nextName: String,
    remaining: String,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cream = Color(0xFFFBF7EC)
    val green = Color(0xFF1F7A4D)
    val gold = Color(0xFFC9A227)
    Card(
        modifier = modifier.fillMaxWidth().testTag("prayer_times_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cream),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, gold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CrescentShape(gold, sizeDp = 22)
                        Column {
                            Text(prayerData.locationName, color = green, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(prayerData.hijriDateFormatted, color = green.copy(alpha = 0.7f), fontSize = 11.sp)
                        }
                    }
                    if (onOpenSettings != null) {
                        Surface(
                            color = green.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { onOpenSettings() }.testTag("prayer_style_settings")
                        ) {
                            Text(
                                "الإعدادات",
                                color = green,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = green,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("الصلاة الجاية", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                            Text(nextName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(remaining, color = gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("باقي على الأذان", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                        }
                    }
                }

                PrayerListClean(prayerData = prayerData, accent = green, onDark = false)
            }
        }
    }
}

/** قائمة الخمس صلوات بشكل نضيف، والصلاة الجاية متعلّمة. */
@Composable
private fun PrayerListClean(prayerData: PrayerTimesData, accent: Color, onDark: Boolean) {
    val textColor = if (onDark) Color.White else Color(0xFF1F1F1F)
    val adhan = listOf(prayerData.fajr, prayerData.dhuhr, prayerData.asr, prayerData.maghrib, prayerData.isha)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        adhan.forEach { item: PrayerTimeItem ->
            val isNext = item.isNext
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isNext) accent.copy(alpha = if (onDark) 0.22f else 0.14f)
                        else Color.Transparent,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.nameArabic,
                    color = if (isNext) accent else textColor.copy(alpha = if (item.isPassed) 0.55f else 0.9f),
                    fontSize = 14.sp,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    item.timeFormatted,
                    color = if (isNext) accent else textColor.copy(alpha = if (item.isPassed) 0.55f else 0.9f),
                    fontSize = 14.sp,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
