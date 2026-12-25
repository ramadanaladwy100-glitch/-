package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerTimesData
import com.example.data.notifications.AlarmClock
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import java.util.Calendar

/** كارت المواقيت: بيوزّع على الشكل اللي المستخدم اختاره (الحالي / فوانيس / هلال). */
@Composable
fun PrayerTimesCard(
    prayerData: PrayerTimesData,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    val now = rememberNowTicker()
    val adhanOrder = listOf(prayerData.fajr, prayerData.dhuhr, prayerData.asr, prayerData.maghrib, prayerData.isha)
    var nextIdx = -1
    var nextAt = 0L
    for (i in adhanOrder.indices) {
        val t = todayAt(adhanOrder[i].hour24, adhanOrder[i].minute, now, false)
        if (t > now) { nextIdx = i; nextAt = t; break }
    }
    if (nextIdx < 0) {
        nextIdx = 0
        nextAt = todayAt(adhanOrder[0].hour24, adhanOrder[0].minute, now, true)
    }
    // التصميم الفاتح الجديد: كارت أبيض بحواف كبيرة وأخضر مزرق هادي
    if (com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM) {
        val storedCream = AlarmClock.get(ctx, AlarmClock.adhanKey(nextIdx))
        val creamScheduled = storedCream != null && kotlin.math.abs(storedCream - nextAt) <= 120_000L
        PrayerTimesCardCream(
            prayerData = prayerData,
            nextName = "صلاة ${adhanOrder[nextIdx].nameArabic}",
            remaining = formatRemaining(nextAt - now),
            alarmScheduled = creamScheduled,
            onOpenSettings = onOpenSettings,
            modifier = modifier
        )
        return
    }
    when (PrayerStyles.get(ctx)) {
        PrayerStyles.LANTERN -> PrayerTimesCardLantern(
            prayerData = prayerData,
            nextName = "صلاة ${adhanOrder[nextIdx].nameArabic}",
            remaining = formatRemaining(nextAt - now),
            onOpenSettings = onOpenSettings,
            modifier = modifier
        )
        PrayerStyles.CRESCENT -> PrayerTimesCardCrescent(
            prayerData = prayerData,
            nextName = "صلاة ${adhanOrder[nextIdx].nameArabic}",
            remaining = formatRemaining(nextAt - now),
            onOpenSettings = onOpenSettings,
            modifier = modifier
        )
        else -> PrayerTimesCardClassic(
            prayerData = prayerData,
            modifier = modifier,
            onOpenSettings = onOpenSettings
        )
    }
}

/** الشكل العادي (الأخضر). الفوانيس والهلال بيستخدموه هو نفسه عشان التوزيع وأحجام الخط تبقى واحدة. */
@Composable
fun PrayerTimesCardClassic(
    prayerData: PrayerTimesData,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
    /** ديكور إضافي فوق الكارت (زي الفوانيس) — نفس التوزيع وأحجام الخط زي الكارت العادي */
    decoration: (@Composable () -> Unit)? = null
) {
    val ctx = LocalContext.current
    val now = rememberNowTicker()
    // الصلاة القادمة والعد التنازلي بيتحسبوا من المواقيت نفسها كل ثانية،
    // مش من نص جاهز اتحسب وقت ما الشاشة اتفتحت.
    val adhanOrder = listOf(prayerData.fajr, prayerData.dhuhr, prayerData.asr, prayerData.maghrib, prayerData.isha)
    var nextIdx = -1
    var nextAt = 0L
    for (i in adhanOrder.indices) {
        val t = todayAt(adhanOrder[i].hour24, adhanOrder[i].minute, now, false)
        if (t > now) { nextIdx = i; nextAt = t; break }
    }
    if (nextIdx < 0) {
        nextIdx = 0
        nextAt = todayAt(adhanOrder[0].hour24, adhanOrder[0].minute, now, true)
    }
    val storedAdhan = AlarmClock.get(ctx, AlarmClock.adhanKey(nextIdx))
    val adhanScheduled = storedAdhan != null && kotlin.math.abs(storedAdhan - nextAt) <= 120_000L

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prayer_times_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        val skyOn by com.example.data.more.CardBackgroundPrefs.sky.collectAsState()
        val cardBrush = if (skyOn) Brush.verticalGradient(listOf(EmeraldDark, EmeraldDark))
        else Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary, EmeraldLight))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .border(1.dp, GoldAccent.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
        ) {
            // السماء بتظهر بس لو المستخدم اختارها من إعدادات المواقيت
            if (skyOn) SkyBackdrop(prayerData, Modifier.matchParentSize())
            if (decoration != null) {
                Box(Modifier.fillMaxWidth().padding(top = 6.dp)) { decoration() }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp).padding(top = if (decoration != null) 34.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Keep the date on its own line so even a long GPS label cannot squeeze it.
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f).then(
                                if (onOpenSettings != null) {
                                    Modifier.clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenSettings() }.padding(vertical = 2.dp)
                                } else Modifier
                            )
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = "الموقع", tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = prayerData.locationName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (onOpenSettings != null) {
                                Icon(Icons.Default.EditLocationAlt, contentDescription = "تعديل الموقع", tint = GoldAccent.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                            }
                        }
                        if (onOpenSettings != null) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.size(40.dp).testTag("prayer_settings_icon_button")
                            ) {
                                Surface(color = Color.White.copy(alpha = 0.15f), shape = CircleShape, modifier = Modifier.size(32.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Tune, contentDescription = "إعدادات المواقيت", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (prayerData.hijriDateFormatted.isNotBlank()) {
                        Surface(color = GoldAccent.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp)) {
                            Text(
                                text = prayerData.hijriDateFormatted,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, color = GoldAccent),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).testTag("classic_prayer_hijri_date")
                            )
                        }
                    }
                }

                // Next Prayer Countdown Banner
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "الصلاة القادمة",
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "الصلاة القادمة: صلاة ${adhanOrder[nextIdx].nameArabic}",
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }

                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = "الوقت المتبقي",
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = formatRemaining(nextAt - now),
                                    // سطر واحد دايمًا: الوحدات بتصغر مع بعض بدل ما الرقم يتفصل عن وحدته
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                )
                            }
                            Text(
                                text = if (adhanScheduled) "🔔 المنبه مجدول" else "🔕 مفيش منبه متسجل",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    color = if (adhanScheduled) Color(0xFFB9F6CA) else Color(0xFFFFE082)
                                )
                            )
                        }
                    }
                }

                // 6 Prayer Times Horizontal Grid (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    prayerData.allPrayers.forEach { item ->
                        val isNext = item.isNext
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isNext) GoldAccent.copy(alpha = 0.28f)
                                    else if (item.isPassed) Color.Black.copy(alpha = 0.15f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = if (isNext) 1.5.dp else 0.dp,
                                    color = if (isNext) GoldAccent else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 8.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = item.nameArabic,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 11.sp,
                                    color = if (isNext) GoldAccent else Color.White.copy(alpha = 0.85f)
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            // الوقت و«ص/م» في سطر واحد: بنقيس عرض النص الفعلي ونصغّر الخط لحد ما يدخل
                            // جوه الشريحة، فمفيش لف ومفيش قص
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val room = constraints.maxWidth
                                val base = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                                )
                                val measurer = rememberTextMeasurer()
                                val probe = androidx.compose.ui.text.AnnotatedString(item.timeFormatted)
                                var fitSize = 11f
                                while (fitSize > 6.5f) {
                                    val w = measurer.measure(
                                        text = probe,
                                        style = base.copy(fontSize = fitSize.sp),
                                        maxLines = 1,
                                        softWrap = false,
                                        constraints = androidx.compose.ui.unit.Constraints()
                                    ).size.width
                                    if (w <= room) break
                                    fitSize -= 0.5f
                                }
                                Text(
                                    text = item.timeFormatted,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = base.copy(
                                        fontSize = fitSize.sp,
                                        color = if (isNext) Color.White else Color.White.copy(alpha = 0.95f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** وقت الصلاة النهارده أو بكرة بنفس اللحظة الحالية (لحساب العد التنازلي). */
private fun todayAt(hour24: Int, minute: Int, now: Long, tomorrow: Boolean): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        set(Calendar.HOUR_OF_DAY, hour24)
        set(Calendar.MINUTE, minute)
        if (tomorrow) add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
}

/**
 * كارت مواقيت الصلاة بالتصميم الفاتح الجديد: كارت أبيض بحواف كبيرة، الصلاة القادمة
 * بخط كبير بلون التركواز، وست خانات (بالشروق) بدوائر خطية، وسطر حالة المنبه.
 * نفس بيانات الكارت القديم بالظبط — وبيتصغّر تلقائيًا على الشاشات القصيرة (اللاندسكيب).
 */
@Composable
fun PrayerTimesCardCream(
    prayerData: PrayerTimesData,
    nextName: String,
    remaining: String,
    alarmScheduled: Boolean,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
    val teal = com.example.ui.theme.CreamTeal
    val softTeal = Color(0xFFE8F2F0)
    val prayers = listOf(
        prayerData.fajr,
        prayerData.sunrise,
        prayerData.dhuhr,
        prayerData.asr,
        prayerData.maghrib,
        prayerData.isha
    )
    val nextShort = nextName.removePrefix("صلاة ").trim()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prayer_times_card"),
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        shadowElevation = 3.dp
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // على الشاشات القصيرة (لاندسكيب) بنصغّر كل حاجة بدل ما الكارت يتقطع.
            // جوه LazyColumn ارتفاع الكارت المتاح = ما لا نهاية، فشرط maxHeight لوحده
            // ما بيتفعّلش على الموبايل أبدًا. فبناخد اللاندسكيب من إعدادات الشاشة كمان:
            // موبايل 720×1600 بـ280dpi = 411dp في اللاندسكيب.
            val cfg = LocalConfiguration.current
            val landscapeShort = cfg.screenWidthDp > cfg.screenHeightDp && cfg.screenHeightDp < 480
            val compact = maxHeight < 360.dp || landscapeShort
            // على العرض الضيق (موبايل صغير) بنصغّر خط الوقت عشان «ص/م» ما ينزلوش سطر
            val narrow = maxWidth < 400.dp
            val circle = if (compact) 32.dp else 44.dp
            val iconSize = if (compact) 15.dp else 20.dp
            val nameSize = if (compact) 9.sp else 10.sp
            val timeSize = when {
                compact -> 9.sp
                narrow -> 10.sp
                else -> 11.sp
            }
            val nextSize = if (compact) 18.sp else 24.sp
            val gap = if (compact) 6.dp else 14.dp

            Column(
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = if (compact) 12.dp else 18.dp,
                    vertical = if (compact) 4.dp else 18.dp
                ),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = "الموقع",
                        tint = teal,
                        modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = prayerData.locationName,
                        fontSize = if (compact) 13.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF17201F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (onOpenSettings != null) {
                        Surface(shape = CircleShape, color = softTeal, modifier = Modifier.size(if (compact) 28.dp else 34.dp)) {
                            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("prayer_settings_icon_button")) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "إعدادات المواقيت",
                                    tint = teal,
                                    modifier = Modifier.size(if (compact) 14.dp else 17.dp)
                                )
                            }
                        }
                    }
                }

                val dates = listOfNotNull(
                    prayerData.hijriDateFormatted.takeIf { it.isNotBlank() },
                    prayerData.gregorianDateFormatted.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (dates.isNotBlank()) {
                    Text(
                        text = dates,
                        fontSize = if (compact) 10.sp else 11.sp,
                        color = Color(0xFF6C7A78),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("cream_prayer_dates")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        if (!compact) {
                            Text("الصلاة القادمة", fontSize = 11.sp, color = Color(0xFF6C7A78))
                        }
                        Text(
                            text = nextShort,
                            fontSize = nextSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = teal,
                            modifier = Modifier.testTag("cream_next_prayer")
                        )
                        Text(
                            text = "بعد $remaining",
                            fontSize = if (compact) 9.sp else 12.sp,
                            color = Color(0xFF6C7A78),
                            maxLines = 1,
                            softWrap = false
                        )
                        // طمأنة المستخدم إن المنبه متسجل (زي الكارت القديم)
                        Text(
                            text = if (alarmScheduled) "🔔 المنبه مجدول" else "🔕 مفيش منبه متسجل",
                            fontSize = if (compact) 9.sp else 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (alarmScheduled) teal else Color(0xFFC0703A),
                            modifier = Modifier.testTag("cream_alarm_state")
                        )
                    }
                    if (!compact) {
                        Surface(shape = CircleShape, color = softTeal, modifier = Modifier.size(56.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = teal,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    prayers.forEach { p ->
                        val isNext = p.nameArabic == nextShort
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 5.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isNext) teal else softTeal,
                                modifier = Modifier.size(circle)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = creamPrayerIcon(p.nameArabic),
                                        contentDescription = p.nameArabic,
                                        tint = if (isNext) Color.White else teal,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                            }
                            if (compact) {
                                // سطر واحد لكل خانة في الوضع الأفقي القصير
                                Text(
                                    text = "${p.nameArabic} • ${noBreakTime(p.timeFormatted)}",
                                    fontSize = nameSize,
                                    color = if (isNext) teal else Color(0xFF17201F),
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else {
                                Text(
                                    text = p.nameArabic,
                                    fontSize = nameSize,
                                    color = if (isNext) teal else Color(0xFF6C7A78),
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = noBreakTime(p.timeFormatted),
                                    fontSize = timeSize,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNext) teal else Color(0xFF17201F),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                // «صلّ على النبي ﷺ» — في ثيمة «قرمزي» بس (طلب رمضان)، بنفس أسلوب سطر
                // ويدجت الساعة: خط عربي (أميري) + ذهبي فاتح + رمز ﷺ
                if (com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CRIMSON) {
                    Box(Modifier.fillMaxWidth()) {
                        Text(
                            text = "صلّ على النبي ﷺ",
                            color = GoldLight,
                            fontFamily = androidx.compose.ui.text.font.FontFamily(
                                androidx.compose.ui.text.font.Font(com.example.R.font.amiri)
                            ),
                            fontSize = 16.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            modifier = Modifier.align(Alignment.CenterEnd).testTag("prayer_card_salawat")
                        )
                    }
                }
            }
        }
    }
}

/** بيمنع فصل الرقم عن «ص/م»: مسافة غير قابلة للكسر بينهم */
internal fun noBreakTime(text: String): String = text.replace(" ", "\u00A0")

/** أيقونة خطية لكل صلاة */
private fun creamPrayerIcon(name: String): androidx.compose.ui.graphics.vector.ImageVector = when {
    name.contains("فجر") -> Icons.Outlined.NightsStay
    name.contains("شروق") -> Icons.Outlined.WbTwilight
    name.contains("ظهر") -> Icons.Outlined.LightMode
    name.contains("عصر") -> Icons.Outlined.Brightness5
    name.contains("مغرب") -> Icons.Outlined.Brightness4
    else -> Icons.Outlined.Bedtime
}
