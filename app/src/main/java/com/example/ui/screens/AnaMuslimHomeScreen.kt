package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PlayerState
import com.example.data.model.PrayerTimeItem
import com.example.data.model.PrayerTimesData
import com.example.data.more.DashboardPrefs
import com.example.data.more.MoreStore
import com.example.ui.components.AlarmAccessCard
import com.example.ui.components.formatRemaining
import com.example.ui.components.rememberNowTicker
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import java.util.Calendar

private val MUSLIM_DAILY_AYAHS = listOf(
    "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا" to "سورة النساء • آية 103",
    "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ" to "سورة الرعد • آية 28",
    "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ" to "سورة البقرة • آية 152",
    "إِنَّ مَعَ الْعُسْرِ يُسْرًا" to "سورة الشرح • آية 6",
    "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ" to "سورة الطلاق • آية 3",
    "وَاصْبِرْ فَإِنَّ اللَّهَ لَا يُضِيعُ أَجْرَ الْمُحْسِنِينَ" to "سورة هود • آية 115",
    "وَقُل رَّبِّ زِدْنِي عِلْمًا" to "سورة طه • آية 114",
    "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِينَا عَذَابَ النَّارِ" to "سورة البقرة • آية 201",
    "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ" to "سورة الحديد • آية 4",
    "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ" to "سورة إبراهيم • آية 7"
)

private fun greetingByHour(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h in 4..11 -> "صباح الخير والبركة"
        h in 12..16 -> "طاب يومك بذكر الله"
        else -> "مساء الطمأنينة والسكينة"
    }
}

private fun prayerIcon(name: String): ImageVector = when {
    name.contains("فجر") -> Icons.Default.WbTwilight
    name.contains("ظهر") -> Icons.Default.WbSunny
    name.contains("عصر") -> Icons.Default.LightMode
    name.contains("مغرب") -> Icons.Default.NightsStay
    else -> Icons.Default.Bedtime
}

private fun computeNextPrayerProgress(prayers: List<PrayerTimeItem>): Pair<String, Float> {
    if (prayers.isEmpty()) return "--:--" to 0.5f
    val now = Calendar.getInstance()
    val nowSec = now.get(Calendar.HOUR_OF_DAY) * 3600 + now.get(Calendar.MINUTE) * 60 + now.get(Calendar.SECOND)
    val mins = prayers.map { it.hour24 * 3600 + it.minute * 60 }
    val nextIdx = mins.indexOfFirst { it > nowSec }.let { if (it >= 0) it else 0 }
    val prevIdx = if (nextIdx == 0) mins.lastIndex else nextIdx - 1
    var nextTarget = mins[nextIdx]
    if (nextTarget <= nowSec) nextTarget += 86400
    var prevTime = mins[prevIdx]
    if (prevTime > nowSec) prevTime -= 86400
    val total = (nextTarget - prevTime).coerceAtLeast(60)
    val elapsed = (nowSec - prevTime).coerceIn(0, total)
    val remainingMs = (nextTarget - nowSec).coerceAtLeast(0) * 1000L
    return formatRemaining(remainingMs) to (elapsed.toFloat() / total.toFloat()).coerceIn(0.04f, 1f)
}

/**
 * واجهة «أنا مسلم ومسلمونا» الهادئة والفاخرة لتطبيق ترتيلي.
 * تعمل جنباً إلى جنب مع الواجهة العصرية والواجهة الكلاسيكية دون حذف أيٍّ منهما.
 */
@Composable
fun AnaMuslimHomeScreen(
    viewModel: TarteeliViewModel,
    onSwitchStyle: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prayerData by viewModel.prayerTimes.collectAsState()
    val userStats by viewModel.userStats.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val khatmat by viewModel.khatmat.collectAsState()
    val todayDua by viewModel.todayDua.collectAsState()
    val tasbeehCount by viewModel.currentTasbeehCount.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val darkPref by viewModel.appDarkMode.collectAsState()
    val isDark = darkPref ?: androidx.compose.foundation.isSystemInDarkTheme()

    val nowTick = rememberNowTicker()
    val prayers = remember(prayerData) {
        listOf(prayerData.fajr, prayerData.dhuhr, prayerData.asr, prayerData.maghrib, prayerData.isha)
    }
    val (remainingText, arcProgress) = remember(prayers, nowTick) {
        computeNextPrayerProgress(prayers)
    }

    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val deepTeal = Color(0xFF0A3D36)
    val luminousGold = Color(0xFFE7C675)

    val activeKhatma = khatmat.firstOrNull { !it.isCompleted && it.currentPagesRead < it.totalPages }
    val doneDays = activeKhatma?.let { MoreStore.khatmaDoneDays(context, it.id).size } ?: 0
    val khatmaPct = if (activeKhatma != null && activeKhatma.targetDays > 0) {
        (doneDays * 100 / activeKhatma.targetDays).coerceIn(0, 100)
    } else 0
    val targetPages = (userStats?.dailyWirdTargetPages ?: 10).coerceAtLeast(1)
    val readPages = userStats?.todayWirdPagesRead ?: 0
    val lastSurah = userStats?.lastReadSurahName ?: "الفاتحة"
    val lastPage = userStats?.lastReadPageNumber ?: 1
    val isPlayingCairo = playbackState.isLiveRadio && playbackState.state == PlayerState.PLAYING

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("ana_muslim_home_screen"),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) الغلاف العلوي الهادئ (صورة المسجد والهلال + التاريخ + أزرار التبديل السريع)
        item {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_muslim_hero_1798519366599)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_muslim_hero_1798519366599,
                        contentDescription = "خلفية مسجد إسلامي عند الفجر",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // تدرّج لطيف يضمن وضوح النص العربي فوق الخلفية
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF041C1A).copy(alpha = 0.65f),
                                        Color(0xFF072B27).copy(alpha = 0.35f),
                                        Color(0xFF062320).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = greetingByHour(),
                                    color = luminousGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = prayerData.hijriDateFormatted.ifBlank { "ترتيلي" },
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (prayerData.gregorianDateFormatted.isNotBlank()) {
                                    Text(
                                        text = prayerData.gregorianDateFormatted,
                                        color = Color.White.copy(alpha = 0.82f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("muslim_notifications_btn")
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "الإشعارات", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { viewModel.setAppDarkMode(!isDark) },
                                    modifier = Modifier.testTag("muslim_dark_mode_btn")
                                ) {
                                    Icon(
                                        if (isDark) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode,
                                        contentDescription = "تبديل المظهر",
                                        tint = luminousGold
                                    )
                                }
                                IconButton(
                                    onClick = onOpenSearch,
                                    modifier = Modifier.testTag("muslim_search_btn")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "بحث شامل", tint = Color.White)
                                }
                            }
                        }

                        // الموقع + تبديل سريع بين التصاميم الثلاثة بدون حذف أي تصميم قديم
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { viewModel.openPrayerSettings() }
                                    .heightIn(min = 38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = luminousGold, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = prayerData.locationName.ifBlank { "الموقع" },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StyleMiniChip("العصرية") { onSwitchStyle(DashboardPrefs.HOME_MODERN) }
                                StyleMiniChip("القديمة") { onSwitchStyle(DashboardPrefs.HOME_CLASSIC) }
                            }
                        }
                    }
                }

                // 2) بطاقة الصلاة القادمة الدائرية المتداخلة مع الغلاف + شريط الصلوات الخمس
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, luminousGold.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = (-24).dp)
                        .testTag("muslim_prayer_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.setTab(AppNavTab.ADHAN) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "الصلاة القادمة",
                                    fontSize = 12.sp,
                                    color = onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = prayerData.nextPrayerName.ifBlank { "الصلاة" },
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = primary
                                )
                                Text(
                                    text = "متبقي $remainingText",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent
                                )
                                val nextObj = prayers.firstOrNull { it.isNext }
                                if (nextObj != null) {
                                    Text(
                                        text = "الأذان الساعة ${nextObj.timeFormatted}",
                                        fontSize = 11.sp,
                                        color = onSurfaceVariant
                                    )
                                }
                            }
                            PrayerCountdownRing(
                                progress = arcProgress,
                                timeText = remainingText,
                                ringColor = primary,
                                accentColor = luminousGold
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            prayers.forEach { p ->
                                val isNext = p.isNext
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isNext) deepTeal else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = if (isNext) BorderStroke(1.dp, luminousGold) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { viewModel.setTab(AppNavTab.ADHAN) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = prayerIcon(p.nameArabic),
                                            contentDescription = p.nameArabic,
                                            tint = if (isNext) luminousGold else primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = p.nameArabic,
                                            fontSize = 10.sp,
                                            fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isNext) Color.White else onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = p.timeFormatted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isNext) luminousGold else onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Box(Modifier.padding(horizontal = 16.dp)) { AlarmAccessCard() } }

        // 3) «عبادتي اليوم» — ملخص سريع مستوحى من مسلمونا
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("عبادتي اليوم", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = onSurface)
                    TextButton(onClick = { viewModel.openMore(MoreSub.PRAYER_TRACKER.name) }) {
                        Text("متابعة الصلوات", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DailyTrackerPill(
                        title = "الورد اليومي",
                        value = "$readPages/$targetPages ص",
                        icon = Icons.Default.MenuBook,
                        tint = Color(0xFF0F7A62),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.openMore(MoreSub.WIRD.name) }
                    )
                    DailyTrackerPill(
                        title = "التسبيح",
                        value = "$tasbeehCount",
                        icon = Icons.Default.RadioButtonChecked,
                        tint = Color(0xFF28547A),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.openMore(MoreSub.TASBEEH.name) }
                    )
                    DailyTrackerPill(
                        title = "الختمة",
                        value = if (activeKhatma != null) "$khatmaPct%" else "ابدأ",
                        icon = Icons.Default.Verified,
                        tint = GoldAccent,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.openMore(MoreSub.WIRD.name) }
                    )
                }
            }
        }

        // 4) شبكة الخدمات الإسلامية (أنا مسلم)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الخدمات الإسلامية", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = onSurface)
                    TextButton(onClick = onOpenCustomize) {
                        Text("تخصيص الواجهة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                val gridItems = listOf(
                    Triple("المصحف", Icons.Default.MenuBook, Color(0xFF0D6E5C)) to { viewModel.setTab(AppNavTab.QURAN) },
                    Triple("الأذكار", Icons.Default.Favorite, Color(0xFF157A6E)) to { viewModel.setTab(AppNavTab.AZKAR) },
                    Triple("القبلة", Icons.Default.Explore, Color(0xFFB8860B)) to { viewModel.openQibla() },
                    Triple("التسبيح", Icons.Default.TouchApp, Color(0xFF28547A)) to { viewModel.openMore(MoreSub.TASBEEH.name) },
                    Triple("الأذان", Icons.Default.Campaign, Color(0xFF0A4F48)) to { viewModel.setTab(AppNavTab.ADHAN) },
                    Triple("الحديث", Icons.Default.AutoStories, Color(0xFF7A1F2B)) to { viewModel.setTab(AppNavTab.HADITH) },
                    Triple("الختمة", Icons.Default.Bookmark, Color(0xFF1B5E20)) to { viewModel.openMore(MoreSub.WIRD.name) },
                    Triple("زاد المسلم", Icons.Default.Mosque, Color(0xFF6B4C93)) to { viewModel.openMore(MoreSub.ZAD_AL_MUSLIM.name) }
                )
                gridItems.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { (meta, action) ->
                            MuslimServiceTile(
                                title = meta.first,
                                icon = meta.second,
                                accent = meta.third,
                                modifier = Modifier.weight(1f),
                                onClick = action
                            )
                        }
                    }
                }
                // شريط إضافي للوصول السريع لباقي الأقسام
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickStripChip("التلاوات", Icons.Default.Headphones) { viewModel.setTab(AppNavTab.AUDIO) }
                    QuickStripChip("الأدعية", Icons.Default.VolunteerActivism) { viewModel.openMore(MoreSub.DUAS.name) }
                    QuickStripChip("المكتبة", Icons.Default.LibraryBooks) { viewModel.openMore(MoreSub.ISLAMIC_LIBRARY.name) }
                    QuickStripChip("المفضلة", Icons.Default.Star) { onOpenFavorites() }
                    QuickStripChip("التقويم", Icons.Default.CalendarMonth) { viewModel.openMore(MoreSub.CALENDAR.name) }
                    QuickStripChip("الويدجت", Icons.Default.Widgets) { viewModel.openMore(MoreSub.WIDGET.name) }
                }
            }
        }

        // 5) متابعة القراءة
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { viewModel.openMushafAtPage(lastPage) }
                    .testTag("muslim_continue_reading_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(deepTeal, primary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = luminousGold, modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("متابعة قراءة القرآن", fontSize = 11.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                        Text("سورة $lastSurah", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = onSurface)
                        Text("صفحة $lastPage من 604 • ${bookmarks.size} علامة", fontSize = 12.sp, color = onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "فتح", tint = primary)
                }
            }
        }

        // 6) إذاعة القرآن الكريم المباشرة
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(deepTeal, Color(0xFF105D52))))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(luminousGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Radio, contentDescription = null, tint = luminousGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("إذاعة القرآن الكريم", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            if (isPlayingCairo) "● جاري البث المباشر الآن" else "بث مباشر على مدار الساعة",
                            color = if (isPlayingCairo) luminousGold else Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                    IconButton(
                        onClick = { if (isPlayingCairo) viewModel.togglePlayPause() else viewModel.playCairoRadio() },
                        modifier = Modifier.background(luminousGold, CircleShape).testTag("muslim_radio_btn")
                    ) {
                        Icon(
                            if (isPlayingCairo) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlayingCairo) "إيقاف" else "تشغيل",
                            tint = Color(0xFF1F1600)
                        )
                    }
                }
            }
        }

        // 7) آية اليوم
        item {
            val (ayahText, ayahRef) = remember {
                val idx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % MUSLIM_DAILY_AYAHS.size
                MUSLIM_DAILY_AYAHS[idx]
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, luminousGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("آية اليوم", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = primary)
                        Row {
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("ayah", "$ayahText\n[$ayahRef]"))
                                Toast.makeText(context, "تم نسخ الآية", Toast.LENGTH_SHORT).show()
                            }) { Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = primary, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "$ayahText\n[$ayahRef] — تطبيق ترتيلي")
                                }
                                context.startActivity(Intent.createChooser(send, "مشاركة الآية"))
                            }) { Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = GoldAccent, modifier = Modifier.size(18.dp)) }
                        }
                    }
                    Text(
                        text = "﴿ $ayahText ﴾",
                        fontSize = 20.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = onSurface
                    )
                    Text(ayahRef, fontSize = 12.sp, color = GoldAccent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 8) حديث اليوم
        item {
            val h = viewModel.hadithOfTheDay
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { viewModel.setTab(AppNavTab.HADITH) }
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("حديث اليوم", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = primary)
                        Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent.copy(alpha = 0.16f)) {
                            Text(h.grade, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Text(h.matn, fontSize = 15.sp, lineHeight = 25.sp, color = onSurface)
                    Text("المصدر: ${h.reference}", fontSize = 11.sp, color = onSurfaceVariant)
                }
            }
        }

        // 9) دعاء اليوم
        item {
            val duaText = todayDua?.arabicText ?: "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ"
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { viewModel.openMore(MoreSub.DUAS.name) }
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("دعاء اليوم", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = primary)
                        Icon(Icons.Default.VolunteerActivism, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    }
                    Text(duaText, fontSize = 15.sp, lineHeight = 25.sp, color = onSurface)
                }
            }
        }
    }
}

@Composable
private fun StyleMiniChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .heightIn(min = 38.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PrayerCountdownRing(
    progress: Float,
    timeText: String,
    ringColor: Color,
    accentColor: Color
) {
    Box(
        modifier = Modifier.size(94.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 8.dp.toPx()
            val pad = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = ringColor.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(ringColor, accentColor, ringColor)),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0.04f, 1f),
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeText,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ringColor,
                maxLines = 1
            )
            Text(
                text = "متبقي",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DailyTrackerPill(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .heightIn(min = 78.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun MuslimServiceTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .heightIn(min = 80.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(21.dp))
            }
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QuickStripChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
        modifier = Modifier.heightIn(min = 48.dp)
    )
}
