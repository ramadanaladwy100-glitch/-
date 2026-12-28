package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.more.*
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * معاينة حية تطابق تمامًا التصميم الذي سيظهر على الشاشة الرئيسية قبل الإضافة.
 */
@Composable
fun WidgetLivePreviewCard(
    typeKey: String,
    cfg: WidgetConfig,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val pal = remember(cfg.colorTheme) { WidgetConfigStore.resolveColor(ctx, cfg.colorTheme) }
    val bgSpec = remember(cfg.backgroundId) { WidgetConfigStore.resolveBg(cfg.backgroundId) }
    val times = remember { WidgetConfigStore.fivePrayers(ctx) }
    val next = remember(times) { WidgetConfigStore.nextPrayerDetails(times) }
    val nextIdx = next?.first ?: 2
    val city = remember { MoreStore.locationLabel(ctx) }
    val hijri = remember { WidgetConfigStore.hijriString(ctx, short = typeKey == WidgetConfigStore.TYPE_PRAYER_SMALL) }
    val greg = remember { WidgetConfigStore.gregorianArabic(withWeekday = typeKey == WidgetConfigStore.TYPE_PRAYER_LARGE) }
    val verse = remember {
        val d = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        WidgetConfigStore.VERIFIED_VERSES[d.mod(WidgetConfigStore.VERIFIED_VERSES.size)]
    }
    val khatma = remember { WidgetConfigStore.loadKhatmaDetails(ctx) }
    val lastSurah = remember { WidgetConfigStore.lastReadSurah(ctx) }
    val lastPage = remember { WidgetConfigStore.lastReadPage(ctx) }
    val zikr = remember { WidgetConfigStore.currentAzkarPool().first() }

    val bgTop = Color(pal.bgTop)
    val bgBottom = Color(pal.bgBottom)
    val accent = Color(pal.accent)
    val textP = Color(pal.textPrimary)
    val textS = Color(pal.textSecondary)
    val borderColor = Color(pal.border)

    val heightDp = when (typeKey) {
        WidgetConfigStore.TYPE_PRAYER_LARGE -> 208.dp
        WidgetConfigStore.TYPE_PRAYER_SMALL -> 150.dp
        WidgetConfigStore.TYPE_KHATMA, WidgetConfigStore.TYPE_AZKAR -> 136.dp
        else -> 148.dp
    }
    val sampleClock = if (cfg.use24Hour) "15:12" else "3:12 م"
    val showAnalog = cfg.clockStyle == WidgetConfigStore.CLOCK_ANALOG || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
    val showDigital = cfg.clockStyle == WidgetConfigStore.CLOCK_DIGITAL || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH

    val cardBgModifier = if (cfg.transparentBg) {
        Modifier.background(
            Brush.linearGradient(
                listOf(Color(0xFF1D2C28).copy(alpha = 0.25f), Color(0xFF0E1A18).copy(alpha = 0.12f))
            )
        )
    } else {
        Modifier.background(Brush.linearGradient(listOf(bgTop, bgBottom)))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
            .clip(RoundedCornerShape(22.dp))
            .then(cardBgModifier)
            .border(
                if (cfg.transparentBg) 1.dp else if (cfg.designVariant == 0) 2.dp else 1.dp,
                if (cfg.transparentBg) accent.copy(alpha = 0.45f)
                else if (cfg.designVariant == 0) accent.copy(alpha = 0.78f)
                else borderColor,
                RoundedCornerShape(22.dp)
            )
    ) {
        if (!cfg.transparentBg) {
            // Optional mosque / architectural photo backdrop
            val resId = when (cfg.backgroundId) {
                WidgetConfigStore.BG_GRADIENT -> null
                WidgetConfigStore.BG_ARCH_EMERALD -> if (typeKey == WidgetConfigStore.TYPE_PRAYER_LARGE) R.drawable.tarteeli_clock_bg else R.drawable.bg_lanterns
                WidgetConfigStore.BG_ARCH_CRIMSON -> if (typeKey == WidgetConfigStore.TYPE_PRAYER_LARGE) R.drawable.tarteeli_clock_bg_crimson else R.drawable.bg_kaaba
                else -> bgSpec.drawableRes
            }
            if (resId != null) {
                Image(
                    painter = painterResource(resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = if (pal.isLight) 0.16f else 0.42f
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(bgTop.copy(alpha = 0.45f), bgBottom.copy(alpha = 0.78f))))
                )
            }

            // Inner royal border for variant 0
            if (cfg.designVariant == 0) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(17.dp))
                )
            }
        }

        when (typeKey) {
            WidgetConfigStore.TYPE_PRAYER_SMALL -> {
                Column(
                    Modifier.fillMaxSize().padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (showAnalog) PreviewAnalogBadge(cfg, 62.dp)
                    if (showDigital) Text(if (cfg.use24Hour) "15:12" else "3:12", color = textP, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    if (cfg.showDate) Text(hijri.ifBlank { "14 محرم" }, color = textS, fontSize = 10.sp)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(pal.cardNextBg),
                        border = BorderStroke(1.2.dp, accent)
                    ) {
                        val pName = times.getOrNull(nextIdx)?.first ?: "العصر"
                        Text(
                            "$pName  •  01:24:18",
                            color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            WidgetConfigStore.TYPE_PRAYER_MEDIUM -> {
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (showDigital) Text(sampleClock, color = textP, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                if (city.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    Text("📍 $city", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            if (cfg.showDate) Text("$hijri • $greg", color = textS, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val pName = times.getOrNull(nextIdx)?.first ?: "العصر"
                            Text("القادمة: $pName • 01:24:18", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        if (showAnalog) PreviewAnalogBadge(cfg, 68.dp)
                    }
                    PreviewFivePrayerRow(times, nextIdx, cfg.use24Hour, pal)
                }
            }

            WidgetConfigStore.TYPE_PRAYER_LARGE -> {
                Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Image(painterResource(R.drawable.tarteeli_logo), contentDescription = null, modifier = Modifier.height(22.dp))
                        if (city.isNotBlank()) Text("📍 $city", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (showDigital) Text(sampleClock, color = textP, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            if (cfg.showDate) {
                                Text(hijri.ifBlank { "14 محرم 1448 هـ" }, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(greg, color = textS, fontSize = 9.sp, maxLines = 1)
                            }
                            val pName = times.getOrNull(nextIdx)?.first ?: "العصر"
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(pal.cardNextBg),
                                border = BorderStroke(1.dp, accent),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    "$pName • متبقي 01:24:18",
                                    color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (showAnalog) PreviewAnalogBadge(cfg, 78.dp)
                    }
                    PreviewFivePrayerRow(times, nextIdx, cfg.use24Hour, pal)
                    if (cfg.showVerse) {
                        Text(
                            "﴿ ${verse.text} ﴾ • ${verse.ref}",
                            color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            WidgetConfigStore.TYPE_AYAH -> {
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("آية اليوم", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Surface(shape = RoundedCornerShape(50), color = Color(pal.cardColor), border = BorderStroke(0.8.dp, borderColor)) {
                            Text("آية أخرى ↻", color = textP, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Text(
                        "﴿ ${verse.text} ﴾",
                        color = textP, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${verse.ref} • ص ${verse.pageNumber}",
                        color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            WidgetConfigStore.TYPE_AZKAR -> {
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(zikr.group, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Surface(shape = RoundedCornerShape(50), color = Color(pal.cardColor), border = BorderStroke(0.8.dp, borderColor)) {
                            Text("التالي ◀", color = textP, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Text(zikr.text, color = textP, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(zikr.source, color = textS, fontSize = 9.sp)
                        Surface(shape = RoundedCornerShape(50), color = Color(pal.cardNextBg), border = BorderStroke(1.dp, accent)) {
                            Text("سبّح • 0 / ${zikr.targetCount}", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                        }
                    }
                }
            }

            WidgetConfigStore.TYPE_KHATMA -> {
                val pct = khatma.percent.coerceIn(0, 100)
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ورد القرآن والختمة", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(if (khatma.daysLeft > 0) "متبقي ${khatma.daysLeft} يوم" else "خطة يومية", color = textS, fontSize = 10.sp)
                    }
                    Text(
                        MoreStore.khatmaSummary(ctx).ifBlank { "ورد اليوم: ٤ صفحات" },
                        color = textP, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1
                    )
                    LinearProgressIndicator(
                        progress = { (pct / 100f).coerceIn(0.05f, 1f) },
                        color = accent, trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("$pct٪ من الختمة", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("آخر قراءة: $lastSurah • ص $lastPage", color = textS, fontSize = 9.sp)
                        }
                        Surface(shape = RoundedCornerShape(50), color = Color(pal.cardNextBg), border = BorderStroke(1.dp, accent)) {
                            Text("أكمل القراءة", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            else -> { // Digital Clock & Dates
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.Center) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (showDigital) Text(sampleClock, color = textP, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            if (cfg.showDate) {
                                Text(hijri.ifBlank { "14 محرم 1448 هـ" }, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(greg, color = textS, fontSize = 9.sp, maxLines = 1)
                            }
                        }
                        if (showAnalog) PreviewAnalogBadge(cfg, 72.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(50), color = Color(pal.cardNextBg), border = BorderStroke(1.dp, accent)) {
                        val p = times.getOrNull(nextIdx)
                        val txt = if (p != null) "القادمة: ${p.first} • ${WidgetConfigStore.formatPrayerTime(p.second, p.third, cfg.use24Hour)}" else "المواقيت جاهزة"
                        Text(txt, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                    }
                    if (cfg.showVerse) {
                        Spacer(Modifier.height(4.dp))
                        Text("﴿ ${verse.text} ﴾ • ${verse.ref}", color = textS, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewAnalogBadge(cfg: WidgetConfig, size: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(cfg.showSecondHand) {
        while (true) {
            tick = System.currentTimeMillis()
            delay(if (cfg.showSecondHand) 1000L else 15_000L)
        }
    }
    val bmp = remember(
        cfg.colorTheme,
        cfg.analogDialStyle,
        cfg.arabicNumerals,
        cfg.showMinuteTicks,
        cfg.showSecondHand,
        cfg.customNumeralColor,
        cfg.customHandColor,
        cfg.customBgColor,
        cfg.transparentBg,
        tick
    ) {
        val cal = Calendar.getInstance().apply { timeInMillis = tick }
        WidgetCanvasArt.renderAnalogClock(ctx, 260, cfg, cal)
    }
    Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = "معاينة ساعة العقارب",
        modifier = Modifier.size(size)
    )
}

@Composable
private fun PreviewFivePrayerRow(
    times: List<Triple<String, Int, Int>>,
    nextIdx: Int,
    use24Hour: Boolean,
    pal: WidgetColorSpec
) {
    val fallback = listOf(
        Triple("الفجر", 4, 42), Triple("الظهر", 12, 1), Triple("العصر", 15, 29), Triple("المغرب", 18, 12), Triple("العشاء", 19, 36)
    )
    val items = if (times.size >= 5) times else fallback
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        items.take(5).forEachIndexed { i, p ->
            val isNext = i == nextIdx
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(if (isNext) pal.cardNextBg else pal.cardColor))
                    .border(if (isNext) 1.5.dp else 0.7.dp, Color(if (isNext) pal.accent else pal.border), RoundedCornerShape(10.dp))
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(p.first, color = Color(if (isNext) pal.accent else pal.textSecondary), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    WidgetConfigStore.formatPrayerTime(p.second, p.third, use24Hour),
                    color = Color(pal.textPrimary), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1
                )
            }
        }
    }
}

/**
 * لوحة التخصيص الكاملة المشتركة بين شاشة إعداد الويدجت واستوديو الويدجت داخل التطبيق.
 */
@Composable
fun WidgetCustomizationPanel(
    typeKey: String,
    cfg: WidgetConfig,
    onChange: (WidgetConfig) -> Unit
) {
    val hasClock = typeKey in listOf(
        WidgetConfigStore.TYPE_PRAYER_SMALL,
        WidgetConfigStore.TYPE_PRAYER_MEDIUM,
        WidgetConfigStore.TYPE_PRAYER_LARGE,
        WidgetConfigStore.TYPE_DIGITAL_CLOCK
    )
    val hasVerseToggle = typeKey in listOf(WidgetConfigStore.TYPE_PRAYER_LARGE, WidgetConfigStore.TYPE_DIGITAL_CLOCK)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Color themes
        Text("الألوان والسمة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetConfigStore.COLOR_SPECS.forEach { spec ->
                val sel = cfg.colorTheme == spec.id
                Surface(
                    onClick = { onChange(cfg.copy(colorTheme = spec.id)) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(spec.bgTop),
                    border = BorderStroke(if (sel) 2.5.dp else 1.dp, if (sel) Color(spec.accent) else Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(spec.title, color = Color(spec.textPrimary), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Backgrounds
        Text("الخلفية الإسلامية (بدون صور ذوات أرواح)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetConfigStore.BACKGROUNDS.forEach { bg ->
                val sel = cfg.backgroundId == bg.id
                FilterChip(
                    selected = sel,
                    onClick = { onChange(cfg.copy(backgroundId = bg.id)) },
                    label = { Text(bg.title, fontSize = 11.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        // Design variants
        Text("طراز الزخرفة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WidgetConfigStore.DESIGN_TITLES.forEachIndexed { idx, title ->
                val sel = cfg.designVariant == idx
                FilterChip(
                    selected = sel,
                    onClick = { onChange(cfg.copy(designVariant = idx)) },
                    label = { Text(title, fontSize = 11.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }
        }

        if (hasClock) {
            Text("شكل الساعة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    WidgetConfigStore.CLOCK_DIGITAL to "رقمية",
                    WidgetConfigStore.CLOCK_ANALOG to "عقارب",
                    WidgetConfigStore.CLOCK_BOTH to "رقمية + عقارب"
                ).forEach { (id, lbl) ->
                    FilterChip(
                        selected = cfg.clockStyle == id,
                        onClick = { onChange(cfg.copy(clockStyle = id)) },
                        label = { Text(lbl, fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("تنسيق 24 ساعة", fontSize = 13.sp)
                Switch(checked = cfg.use24Hour, onCheckedChange = { onChange(cfg.copy(use24Hour = it)) })
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("إظهار التاريخ الهجري والميلادي", fontSize = 13.sp)
                Switch(checked = cfg.showDate, onCheckedChange = { onChange(cfg.copy(showDate = it)) })
            }

            if (cfg.clockStyle != WidgetConfigStore.CLOCK_DIGITAL) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("تخصيص ساعة العقارب", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)

                Text("نوع الأرقام (١–١٢ أو 1–12)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = cfg.arabicNumerals,
                        onClick = { onChange(cfg.copy(arabicNumerals = true)) },
                        label = { Text("عربية هندية (١٢، ٣، ٦، ٩)", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = !cfg.arabicNumerals,
                        onClick = { onChange(cfg.copy(arabicNumerals = false)) },
                        label = { Text("إنجليزية (12, 3, 6, 9)", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }

                Text("تصميم مينا الساعة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetConfigStore.ANALOG_DIAL_STYLES.forEach { (id, title) ->
                        FilterChip(
                            selected = cfg.analogDialStyle == id,
                            onClick = {
                                onChange(
                                    cfg.copy(
                                        analogDialStyle = id,
                                        transparentBg = if (id == WidgetConfigStore.DIAL_TRANSPARENT) true else cfg.transparentBg
                                    )
                                )
                            },
                            label = { Text(title, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                AnalogColorSwatchRow("لون الأرقام والإطار", WidgetConfigStore.CUSTOM_NUMERAL_COLORS, cfg.customNumeralColor) {
                    onChange(cfg.copy(customNumeralColor = it))
                }
                AnalogColorSwatchRow("لون العقارب", WidgetConfigStore.CUSTOM_HAND_COLORS, cfg.customHandColor) {
                    onChange(cfg.copy(customHandColor = it))
                }
                AnalogColorSwatchRow("لون خلفية المينا", WidgetConfigStore.CUSTOM_BG_COLORS, cfg.customBgColor) {
                    onChange(cfg.copy(customBgColor = it))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("علامات الدقائق بين الأرقام (٦٠ علامة)", fontSize = 13.sp)
                    Switch(checked = cfg.showMinuteTicks, onCheckedChange = { onChange(cfg.copy(showMinuteTicks = it)) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("إظهار عقرب الثواني", fontSize = 13.sp)
                    Switch(checked = cfg.showSecondHand, onCheckedChange = { onChange(cfg.copy(showSecondHand = it)) })
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("تصميم شفاف لخلفية الشاشة", fontSize = 13.sp)
                    Text("يندمج مع خلفية الهاتف الرئيسية", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = cfg.transparentBg, onCheckedChange = { onChange(cfg.copy(transparentBg = it)) })
            }
        }

        if (hasVerseToggle) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("إظهار الآية القرآنية", fontSize = 13.sp)
                Switch(checked = cfg.showVerse, onCheckedChange = { onChange(cfg.copy(showVerse = it)) })
            }
        }
    }
}

@Composable
private fun AnalogColorSwatchRow(
    title: String,
    options: List<Pair<Int, String>>,
    selectedColor: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (col, label) ->
                val sel = selectedColor == col
                Surface(
                    onClick = { onSelect(col) },
                    shape = RoundedCornerShape(50),
                    color = if (col == 0) MaterialTheme.colorScheme.surfaceVariant else Color(col),
                    border = BorderStroke(
                        if (sel) 2.5.dp else 1.dp,
                        if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        val isLightBg = col == 0 || Color(col).red + Color(col).green + Color(col).blue > 1.8f
                        Text(
                            label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (col == 0) MaterialTheme.colorScheme.onSurfaceVariant
                            else if (isLightBg) Color(0xFF1A2624)
                            else Color.White
                        )
                    }
                }
            }
        }
    }
}

private data class StudioWidgetItem(
    val typeKey: String,
    val title: String,
    val sizeBadge: String,
    val desc: String,
    val provider: Class<*>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetStudioScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val items = remember {
        listOf(
            StudioWidgetItem(
                WidgetConfigStore.TYPE_PRAYER_LARGE,
                "ساعة الصلاة الفاخرة",
                "كبير 4×3",
                "شعار ترتيلي + المسجد الليلي + ساعة رقمية وتناظرية + التاريخ الهجري والميلادي + المواقيت الخمسة بإطار ذهبي مضيء للصلاة القادمة + آية قرآنية تفاعلية.",
                PrayerClockLargeWidgetProvider::class.java
            ),
            StudioWidgetItem(
                WidgetConfigStore.TYPE_PRAYER_MEDIUM,
                "ساعة الصلاة والمواقيت",
                "متوسط 4×2",
                "الساعة الحالية + المدينة والتاريخ + مواقيت الصلوات الخمس مع تمييز الصلاة القادمة وعدّاد تنازلي مباشر.",
                PrayerClockMediumWidgetProvider::class.java
            ),
            StudioWidgetItem(
                WidgetConfigStore.TYPE_PRAYER_SMALL,
                "ساعة الصلاة المصغرة",
                "صغير 2×2",
                "ساعة كبيرة + التاريخ الهجري المختصر + الصلاة القادمة وعدّاد تنازلي مباشر بأقل استهلاك بطارية.",
                PrayerClockSmallWidgetProvider::class.java
            ),
            StudioWidgetItem(
                WidgetConfigStore.TYPE_AYAH,
                "آية اليوم",
                "4×2 قابل للتغيير",
                "آيات قرآنية موثقة بنصها واسم السورة ورقم الآية مع زر «آية أخرى» وفتح صفحة المصحف المطابقة.",
                AyahWidgetProvider::class.java
            ),
            StudioWidgetItem(
                WidgetConfigStore.TYPE_AZKAR,
                "الأذكار اليومية التفاعلي",
                "4×2 تفاعلي",
                "أذكار الصباح والمساء بمصادرها مع عدّاد تسبيح مباشر «سبّح» وانتقال تلقائي للذكر التالي عند إتمام العدد.",
                AzkarWidgetProvider::class.java
            ),
            StudioWidgetItem(
                WidgetConfigStore.TYPE_KHATMA,
                "ورد القرآن والختمة",
                "4×2 تفاعلي",
                "الورد اليومي، الصفحات المقروءة من ٦٠٤، نسبة الإنجاز، الأيام المتبقية، وزر «أكمل القراءة» لآخر موضع.",
                KhatmaWidgetProvider::class.java
            ),
            StudioWidgetItem(
                WidgetConfigStore.TYPE_DIGITAL_CLOCK,
                "الساعة والتاريخ الإسلامي",
                "4×2",
                "ساعة رقمية/عقارب مدمجة مع اليوم والهجري والميلادي والصلاة القادمة وآية اليوم اختياريًا.",
                DigitalClockWidgetProvider::class.java
            )
        )
    }

    var selectedKey by remember { mutableStateOf(WidgetConfigStore.TYPE_PRAYER_LARGE) }
    val selectedItem = items.first { it.typeKey == selectedKey }
    var draftCfg by remember(selectedKey) { mutableStateOf(WidgetConfigStore.load(ctx, 0, selectedKey)) }
    val activeWidgets = remember(selectedKey) { WidgetConfigStore.activeWidgets(ctx) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("استوديو ويدجت ترتيلي", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("widget_studio_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selector chips for all 7 configurable widgets
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { item ->
                    val sel = item.typeKey == selectedKey
                    FilterChip(
                        selected = sel,
                        onClick = { selectedKey = item.typeKey },
                        leadingIcon = { Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("${item.title} (${item.sizeBadge})", fontSize = 11.sp, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("widget_tab_${item.typeKey}")
                    )
                }
            }

            // Live Preview Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("معاينة مباشرة قبل الإضافة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        AssistChip(onClick = {}, label = { Text(selectedItem.sizeBadge, fontSize = 10.sp) })
                    }
                    WidgetLivePreviewCard(typeKey = selectedItem.typeKey, cfg = draftCfg)
                    Text(selectedItem.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(selectedItem.desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                WidgetConfigStore.saveTemplate(ctx, selectedItem.typeKey, draftCfg)
                                WidgetConfigStore.refreshType(ctx, selectedItem.typeKey)
                                requestPin(ctx, selectedItem.provider)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("widget_pin_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("أضف للشاشة الرئيسية", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                WidgetConfigStore.saveTemplate(ctx, selectedItem.typeKey, draftCfg)
                                WidgetConfigStore.refreshType(ctx, selectedItem.typeKey)
                                Toast.makeText(ctx, "تم حفظ القالب وتحديث الويدجت ✓", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("widget_save_tpl_btn")
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تطبيق", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Full customization panel
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تخصيص التصميم والمظهر", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    WidgetCustomizationPanel(selectedItem.typeKey, draftCfg) { draftCfg = it }
                }
            }

            // Active launcher widgets list (independent per-widget config!)
            if (activeWidgets.isNotEmpty()) {
                Text("الويدجت المضافة حاليًا (تخصيص مستقل لكل واحدة)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                activeWidgets.forEach { (id, typeKey, label) ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("معرّف مستقل #$id", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(
                                onClick = {
                                    ctx.startActivity(
                                        Intent(ctx, WidgetConfigActivity::class.java)
                                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                            .putExtra("type_key", typeKey)
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تخصيص")
                            }
                        }
                    }
                }
            }

            // Classic preserved widgets section
            HorizontalDivider()
            Text("الويدجت الكلاسيكية المحفوظة", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("تم الحفاظ على جميع تصميمات ترتيلي السابقة بالكامل دون أي حذف:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(
                Triple("ساعة ترتيلي الكلاسيكية (المرجعية)", "التصميم الكلاسيكي المزخرف بالمسجد وعقارب الثواني.", TarteeliClockWidgetProvider::class.java),
                Triple("مواقيت الصلاة الخمس", "قائمة الصلوات الخمس مع اختصارات سريعة.", PrayerWidgetProvider::class.java),
                Triple("الصلاة القادمة والعدّاد", "بطاقة مختصرة للعد التنازلي للصلاة القادمة.", NextPrayerWidgetProvider::class.java),
                Triple("الساعة الإسلامية", "ساعة عقارب دائرية والتاريخ الهجري.", ClockWidgetProvider::class.java),
                Triple("ساعة الصلاة (صغيرة كلاسيكية)", "مربع مدمج للصلاة الحالية.", ClockSmallWidgetProvider::class.java),
                Triple("ميدالية الصلاة على النبي ﷺ", "عدّاد تفاعلي مباشر من الشاشة الرئيسية.", SalawatWidgetProvider::class.java)
            ).forEach { (title, desc, cls) ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(
                            onClick = { requestPin(ctx, cls) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("إضافة", fontSize = 12.sp) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun requestPin(context: Context, provider: Class<*>) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val mgr = AppWidgetManager.getInstance(context)
        if (mgr.isRequestPinAppWidgetSupported) {
            val ok = mgr.requestPinAppWidget(ComponentName(context, provider), null, null)
            if (ok) return
        }
    }
    Toast.makeText(
        context,
        "لإضافة الويدجت: اضغط مطولًا على الشاشة الرئيسية ← الويدجت ← ترتيلي",
        Toast.LENGTH_LONG
    ).show()
}
