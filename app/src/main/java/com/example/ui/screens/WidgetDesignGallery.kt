package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * معرض التصميمات الموحد لويدجت ترتيلي (14 تصميمًا أصليًا):
 * - سحب أفقي يمين/يسار (HorizontalPager) للتنقل السلس بين التصميمات.
 * - أزرار «السابق» و«التالي» و«تطبيق التصميم» في موضع ثابت تمامًا عبر كل التصميمات.
 * - يعرض اسم التصميم وترتيبه (X / 14) وشارة «محدد» للتصميم المطبّق حاليًا.
 * - شريط مصغّرات تفاعلي لكل الـ 14 تصميمًا للانتقال المباشر بنقرة واحدة.
 * - يطبّق التصميم فورًا مع الحفاظ على جميع إعدادات المستخدم الأخرى دون إعادة ضبط.
 */
@Composable
fun WidgetDesignGallery(
    typeKey: String,
    currentCfg: WidgetConfig,
    appliedDesignId: String,
    onApplyDesign: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val designs = WidgetDesigns.ALL
    val initialPage = remember(appliedDesignId) { WidgetDesigns.indexOf(appliedDesignId) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { designs.size })
    val scope = rememberCoroutineScope()
    val thumbListState = rememberLazyListState()

    // Keep thumbnail strip scrolled to active preview page
    LaunchedEffect(pagerState.currentPage) {
        thumbListState.animateScrollToItem(pagerState.currentPage.coerceIn(0, designs.lastIndex))
    }

    // Keep pager synced if external appliedDesignId changes (e.g. widget tab switch)
    LaunchedEffect(appliedDesignId) {
        val idx = WidgetDesigns.indexOf(appliedDesignId)
        if (idx != pagerState.currentPage) {
            pagerState.scrollToPage(idx)
        }
    }

    val activeDesign = designs[pagerState.currentPage]
    val isApplied = activeDesign.id == appliedDesignId
    val previewCfg = remember(currentCfg, activeDesign.id) {
        WidgetConfigStore.applyDesignPreservingSettings(currentCfg, activeDesign.id)
    }

    // Real ticking second hand inside the gallery preview
    var tickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(currentCfg.showSecondHand) {
        while (true) {
            tickMs = System.currentTimeMillis()
            delay(if (currentCfg.showSecondHand) 1000L else 15_000L)
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fixed header: section title + numeric index badge X / 14 + applied badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("معرض التصميمات", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isApplied) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(13.dp))
                                Text("محدد", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${designs.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("widget_design_index")
                        )
                    }
                }
            }

            // Swipeable HorizontalPager showing real WYSIWYG card for each design
            HorizontalPager(
                state = pagerState,
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth().testTag("widget_design_pager")
            ) { page ->
                val design = designs[page]
                val cfgForPage = remember(currentCfg, design.id) {
                    WidgetConfigStore.applyDesignPreservingSettings(currentCfg, design.id)
                }
                WidgetDesignPreviewCard(
                    design = design,
                    typeKey = typeKey,
                    cfg = cfgForPage,
                    tickMs = tickMs,
                    isApplied = design.id == appliedDesignId
                )
            }

            // Current design name & description (fixed height so buttons NEVER jump!)
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = activeDesign.title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = remember(activeDesign.fontRes) { FontFamily(Font(activeDesign.fontRes)) },
                    modifier = Modifier.testTag("widget_design_title")
                )
                Text(
                    text = activeDesign.subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Fixed unchanging navigation & apply controls row: [السابق] [تطبيق التصميم] [التالي]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val prev = if (pagerState.currentPage > 0) pagerState.currentPage - 1 else designs.lastIndex
                        scope.launch { pagerState.animateScrollToPage(prev) }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("widget_design_prev")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("السابق", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onApplyDesign(previewCfg.designId) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("widget_design_apply")
                ) {
                    Icon(
                        if (isApplied) Icons.Filled.Check else Icons.Filled.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isApplied) "التصميم مطبّق" else "تطبيق التصميم",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = {
                        val next = if (pagerState.currentPage < designs.lastIndex) pagerState.currentPage + 1 else 0
                        scope.launch { pagerState.animateScrollToPage(next) }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("widget_design_next")
                ) {
                    Text("التالي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            // Thumbnail gallery strip for direct 1-tap switching across all 14 designs
            LazyRow(
                state = thumbListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth().testTag("widget_design_thumbnails")
            ) {
                itemsIndexed(designs, key = { _, d -> d.id }) { idx, design ->
                    val isViewing = idx == pagerState.currentPage
                    val isSaved = design.id == appliedDesignId
                    DesignThumbnailCard(
                        design = design,
                        isViewing = isViewing,
                        isSaved = isSaved,
                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun DesignThumbnailCard(
    design: WidgetDesignSpec,
    isViewing: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit
) {
    val ctx = LocalContext.current
    val thumbBmp = remember(design.id) {
        WidgetCanvasArt.renderCardBackground(
            context = ctx,
            w = 192,
            h = 112,
            cfg = WidgetConfig(designId = design.id, backgroundId = WidgetConfigStore.BG_GRADIENT),
            cornerRadiusDp = 16f
        )
    }
    val accent = Color(design.accent)
    val borderColor = when {
        isViewing -> MaterialTheme.colorScheme.primary
        isSaved -> accent
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isViewing) 2.5.dp else if (isSaved) 1.8.dp else 1.dp, borderColor),
        modifier = Modifier
            .width(96.dp)
            .height(66.dp)
            .testTag("widget_thumb_${design.id}")
    ) {
        Box(Modifier.fillMaxSize()) {
            Image(
                bitmap = thumbBmp.asImageBitmap(),
                contentDescription = design.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = design.title,
                color = Color(design.textPrimary),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontFamily = remember(design.fontRes) { FontFamily(Font(design.fontRes)) },
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = if (design.isLight) 0.08f else 0.35f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
            if (isSaved) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "محدد",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

/**
 * بطاقة معاينة WYSIWYG حقيقية لكل تصميم من الـ 14:
 * تستخدم نفس خلفية WidgetCanvasArt الفعلية + الخط العربي الخاص بالتصميم + ساعة عقارب بعقرب ثوانٍ حيّ +
 * تنويع حقيقي في توزيع العناصر حسب design.layoutMode.
 */
@Composable
fun WidgetDesignPreviewCard(
    design: WidgetDesignSpec,
    typeKey: String,
    cfg: WidgetConfig,
    tickMs: Long,
    isApplied: Boolean
) {
    val ctx = LocalContext.current
    val fontFamily = remember(design.fontRes) { FontFamily(Font(design.fontRes)) }
    val bgBmp = remember(design.id, cfg.backgroundId, cfg.transparentBg) {
        WidgetCanvasArt.renderCardBackground(ctx, 720, 420, cfg, 24f)
    }
    val clockBmp = remember(
        design.id, cfg.analogDialStyle, cfg.arabicNumerals, cfg.showMinuteTicks,
        cfg.showSecondHand, cfg.customNumeralColor, cfg.customHandColor, cfg.customBgColor,
        cfg.transparentBg, tickMs
    ) {
        val cal = Calendar.getInstance().apply { timeInMillis = tickMs }
        WidgetCanvasArt.renderAnalogClock(ctx, 240, cfg, cal)
    }

    val textP = Color(design.textPrimary)
    val textS = Color(design.textSecondary)
    val accent = Color(design.accent)
    val cal = remember(tickMs) { Calendar.getInstance().apply { timeInMillis = tickMs } }
    val digitalStr = remember(tickMs, cfg.use24Hour) {
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val s = cal.get(Calendar.SECOND)
        if (cfg.use24Hour) String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", h24, m, s)
        else {
            val h12 = ((h24 + 11) % 12) + 1
            String.format(java.util.Locale.ROOT, "%d:%02d:%02d %s", h12, m, s, if (h24 < 12) "ص" else "م")
        }
    }
    val times = remember { WidgetConfigStore.fivePrayers(ctx) }
    val fallback = remember {
        listOf(
            Triple("الفجر", 4, 45), Triple("الظهر", 12, 5), Triple("العصر", 15, 22),
            Triple("المغرب", 18, 4), Triple("العشاء", 19, 28)
        )
    }
    val showTimes = if (times.size >= 5) times else fallback
    val nextIdx = remember(showTimes) { WidgetConfigStore.nextPrayerDetails(showTimes)?.first ?: 2 }
    val nextPrayer = showTimes[nextIdx]
    val hijri = remember { WidgetConfigStore.hijriString(ctx, short = false) }
    val showAnalog = cfg.clockStyle == WidgetConfigStore.CLOCK_ANALOG || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH
    val showDigital = cfg.clockStyle == WidgetConfigStore.CLOCK_DIGITAL || cfg.clockStyle == WidgetConfigStore.CLOCK_BOTH

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(194.dp)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Image(
            bitmap = bgBmp.asImageBitmap(),
            contentDescription = design.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar varies by layoutMode
            when (design.layoutMode) {
                WidgetLayoutMode.SPLIT_SIDE -> {
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        if (showAnalog) {
                            Image(
                                bitmap = clockBmp.asImageBitmap(),
                                contentDescription = "ساعة عقارب حية",
                                modifier = Modifier.size(84.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            if (showDigital) {
                                Text(digitalStr, color = textP, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily, maxLines = 1)
                            }
                            if (cfg.showDate) {
                                Text(hijri.ifBlank { "14 محرم 1448 هـ" }, color = accent, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1)
                            }
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(design.cardNextBg),
                                border = BorderStroke(1.dp, accent)
                            ) {
                                Text(
                                    "القادمة: ${nextPrayer.first} • ${WidgetConfigStore.formatPrayerTime(nextPrayer.second, nextPrayer.third, cfg.use24Hour)}",
                                    color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1
                                )
                            }
                        }
                    }
                }

                WidgetLayoutMode.MIHRAB_ARCH, WidgetLayoutMode.EDITORIAL -> {
                    Column(
                        Modifier.fillMaxWidth().weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (showAnalog) {
                                Image(bitmap = clockBmp.asImageBitmap(), contentDescription = "ساعة عقارب حية", modifier = Modifier.size(72.dp))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (showDigital) {
                                    Text(digitalStr, color = textP, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily, maxLines = 1)
                                }
                                if (cfg.showDate) {
                                    Text(hijri.ifBlank { "14 محرم 1448 هـ" }, color = accent, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1)
                                }
                                Text(
                                    "الصلاة القادمة: ${nextPrayer.first}",
                                    color = textS, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily
                                )
                            }
                        }
                    }
                }

                WidgetLayoutMode.MINIMAL_BAR -> {
                    Row(
                        Modifier.fillMaxWidth().weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            if (showDigital) {
                                Text(digitalStr, color = textP, fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily, maxLines = 1)
                            }
                            if (cfg.showDate) {
                                Text(hijri.ifBlank { "14 محرم 1448 هـ" }, color = accent, fontSize = 11.sp, fontFamily = fontFamily)
                            }
                            Text(
                                "القادمة: ${nextPrayer.first}  ${WidgetConfigStore.formatPrayerTime(nextPrayer.second, nextPrayer.third, cfg.use24Hour)}",
                                color = textS, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily
                            )
                        }
                        if (showAnalog) {
                            Image(bitmap = clockBmp.asImageBitmap(), contentDescription = "ساعة عقارب حية", modifier = Modifier.size(76.dp))
                        }
                    }
                }

                else -> { // CENTERED
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (showDigital) {
                                Text(digitalStr, color = textP, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily, maxLines = 1)
                            }
                            if (cfg.showDate) {
                                Text(hijri.ifBlank { "14 محرم 1448 هـ" }, color = accent, fontSize = 11.sp, fontFamily = fontFamily, maxLines = 1)
                            }
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(design.cardNextBg),
                                border = BorderStroke(1.dp, accent)
                            ) {
                                Text(
                                    "${nextPrayer.first} • ${WidgetConfigStore.formatPrayerTime(nextPrayer.second, nextPrayer.third, cfg.use24Hour)}",
                                    color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp), maxLines = 1
                                )
                            }
                        }
                        if (showAnalog) {
                            Image(bitmap = clockBmp.asImageBitmap(), contentDescription = "ساعة عقارب حية", modifier = Modifier.size(80.dp))
                        }
                    }
                }
            }

            // Bottom prayer pills styled according to design
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                showTimes.take(5).forEachIndexed { idx, p ->
                    val isNext = idx == nextIdx
                    val corner = if (design.pattern == WidgetPattern.GOLD_SUNBURST || design.pattern == WidgetPattern.MODERN_SPLIT) 6.dp else 10.dp
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(corner))
                            .background(Color(if (isNext) design.cardNextBg else design.cardColor))
                            .border(if (isNext) 1.4.dp else 0.7.dp, Color(if (isNext) design.accent else design.border), RoundedCornerShape(corner))
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(p.first, color = if (isNext) accent else textS, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily, maxLines = 1)
                        Text(
                            WidgetConfigStore.formatPrayerTime(p.second, p.third, cfg.use24Hour),
                            color = textP, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, maxLines = 1
                        )
                    }
                }
            }
        }

        if (isApplied) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            ) {
                Text(
                    "محدد ✓",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
