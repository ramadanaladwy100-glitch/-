package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlayerState
import com.example.data.more.DashboardPrefs
import com.example.data.more.WidgetThemeHelper
import com.example.data.notifications.AlarmClock
import com.example.ui.components.AlarmAccessCard
import com.example.ui.components.InteractiveTasbeehWidget
import com.example.ui.components.RamadanCountdownCard
import com.example.ui.components.formatRemaining
import com.example.ui.components.rememberNowTicker
import com.example.ui.theme.Brand
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import java.util.Calendar

private val DASHBOARD_DAILY_AYAHS = listOf(
    "إِنَّ مَعَ الْعُسْرِ يُسْرًا" to "سورة الشرح • آية 6",
    "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ" to "سورة الرعد • آية 28",
    "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ" to "سورة البقرة • آية 152",
    "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ" to "سورة الطلاق • آية 3",
    "وَقُل رَّبِّ زِدْنِي عِلْمًا" to "سورة طه • آية 114",
    "وَاصْبِرْ فَإِنَّ اللَّهَ لَا يُضِيعُ أَجْرَ الْمُحْسِنِينَ" to "سورة هود • آية 115",
    "وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ" to "سورة الحديد • آية 4",
    "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا" to "سورة البقرة • آية 286",
    "وَمَا تَوْفِيقِي إِلَّا بِاللَّهِ عَلَيْهِ تَوَكَّلْتُ وَإِلَيْهِ أُنِيبُ" to "سورة هود • آية 88",
    "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ" to "سورة إبراهيم • آية 7",
    "إِنَّ اللَّهَ مَعَ الصَّابِرِينَ" to "سورة البقرة • آية 153",
    "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِينَا عَذَابَ النَّارِ" to "سورة البقرة • آية 201"
)

private fun timeAwareGreeting(name: String): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val base = when {
        hour in 4..11 -> "صباح الخير"
        hour in 12..16 -> "طاب يومك"
        else -> "مساء الخير"
    }
    val isArabic = name.any { it.code in 0x0600..0x06FF }
    return if (name.isNotBlank() && isArabic) "$base، $name" else base
}

/**
 * لوحة القيادة العصرية لتطبيق ترتيلي (تعمل جنبًا إلى جنب مع الواجهة الكلاسيكية دون إلغائها).
 * قابلة للتخصيص الكامل من مركز التخصيص.
 */
@Composable
fun ModernHomeDashboard(
    viewModel: TarteeliViewModel,
    onSwitchToClassic: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profilePrefs = remember { context.getSharedPreferences("tarteeli_profile", Context.MODE_PRIVATE) }
    var profileName by remember { mutableStateOf(profilePrefs.getString("name", "") ?: "") }
    DisposableEffect(profilePrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, k ->
            if (k == "name") profileName = p.getString("name", "") ?: ""
        }
        profilePrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { profilePrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val prayerData by viewModel.prayerTimes.collectAsState()
    val userStats by viewModel.userStats.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val khatmat by viewModel.khatmat.collectAsState()
    val todayDua by viewModel.todayDua.collectAsState()
    val tasbeehPreset by viewModel.activeTasbeehPreset.collectAsState()
    val tasbeehCount by viewModel.currentTasbeehCount.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val darkPref by viewModel.appDarkMode.collectAsState()
    val isDark = darkPref ?: androidx.compose.foundation.isSystemInDarkTheme()
    val hiddenSections by DashboardPrefs.hiddenSections.collectAsState()
    val shortcutOrder by DashboardPrefs.shortcutOrder.collectAsState()
    val isOnline = remember { WidgetThemeHelper.isOnline(context) }

    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("modern_home_dashboard"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // بطاقة صلاحيات المنبهات عند وجود نقص
        item { AlarmAccessCard() }

        // شريط علوي أنيق مع تحية حسب الوقت + بحث + مفضلة + إشعارات + مظهر
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = timeAwareGreeting(profileName),
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                prayerData.hijriDateFormatted.takeIf { it.isNotBlank() },
                                prayerData.gregorianDateFormatted.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            fontSize = 12.sp,
                            color = onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("dash_notifications_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "مركز الإشعارات",
                                tint = onSurface
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setAppDarkMode(!isDark) },
                            modifier = Modifier.testTag("dash_dark_mode_btn")
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Default.WbSunny else Icons.Default.DarkMode,
                                contentDescription = if (isDark) "الوضع الفاتح" else "الوضع الداكن",
                                tint = if (isDark) GoldAccent else primary
                            )
                        }
                    }
                }

                // شريط بحث شامل سريع + أزرار التخصيص والواجهة الكلاسيكية
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = surface,
                        tonalElevation = 2.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenSearch() }
                            .testTag("dash_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "ابحث عن سورة، آية، حديث، ذكر...",
                                fontSize = 13.sp,
                                color = onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoldAccent.copy(alpha = 0.16f),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                DashboardPrefs.setHomeStyle(context, DashboardPrefs.HOME_MUSLIM)
                                viewModel.setAppTheme(com.example.ui.theme.THEME_MUSLIMUNA)
                            }
                            .testTag("dash_switch_to_muslim_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "تصميم أنا مسلم ومسلمونا",
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "أنا مسلم",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = primary.copy(alpha = 0.12f),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSwitchToClassic() }
                            .testTag("switch_to_classic_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ViewAgenda,
                                contentDescription = "الواجهة الكلاسيكية",
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "الكلاسيكية",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // تنبيه لطيف في حالة عدم وجود إنترنت
                AnimatedVisibility(visible = !isOnline) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldAccent.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "وضع عدم الاتصال — المصحف والأذكار والمواقيت المحلية تعمل بشكل طبيعي",
                                fontSize = 11.sp,
                                color = onSurface,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        // ١) بطاقة الصلاة القادمة ومواقيت الصلاة بشكل فاخر وأنيق
        if (DashboardPrefs.SEC_PRAYER_TIMES !in hiddenSections) {
            item {
                ModernPrayerHeroCard(
                    prayerData = prayerData,
                    onOpenAdhan = { viewModel.setTab(AppNavTab.ADHAN) },
                    onOpenSettings = { viewModel.openPrayerSettings() }
                )
            }
        }

        // ٢) اختصارات سريعة قابلة لإعادة الترتيب من مركز التخصيص
        if (DashboardPrefs.SEC_QUICK_SHORTCUTS !in hiddenSections) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الوصول السريع",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = onSurface
                        )
                        TextButton(
                            onClick = onOpenCustomize,
                            modifier = Modifier.testTag("dash_customize_shortcuts_btn")
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تخصيص", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    val shown = shortcutOrder.take(8)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        shown.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { id ->
                                    val meta = shortcutMeta(id)
                                    ModernShortcutTile(
                                        title = meta.title,
                                        icon = meta.icon,
                                        accent = meta.color,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            when (id) {
                                                DashboardPrefs.SC_QURAN -> viewModel.setTab(AppNavTab.QURAN)
                                                DashboardPrefs.SC_AZKAR -> viewModel.setTab(AppNavTab.AZKAR)
                                                DashboardPrefs.SC_QIBLA -> viewModel.openQibla()
                                                DashboardPrefs.SC_TASBEEH -> viewModel.openMore(MoreSub.TASBEEH.name)
                                                DashboardPrefs.SC_AUDIO -> viewModel.setTab(AppNavTab.AUDIO)
                                                DashboardPrefs.SC_HADITH -> viewModel.setTab(AppNavTab.HADITH)
                                                DashboardPrefs.SC_WIRD -> viewModel.openMore(MoreSub.WIRD.name)
                                                DashboardPrefs.SC_SEARCH -> onOpenSearch()
                                                DashboardPrefs.SC_FAVORITES -> onOpenFavorites()
                                                DashboardPrefs.SC_NOTIFICATIONS -> onOpenNotifications()
                                                DashboardPrefs.SC_CUSTOMIZE -> onOpenCustomize()
                                                DashboardPrefs.SC_WIDGETS -> viewModel.openMore(MoreSub.WIDGET.name)
                                            }
                                        }
                                    )
                                }
                                repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        // ٣) قسم آخر ما تم قراءته والعلامات المرجعية
        if (DashboardPrefs.SEC_LAST_READ !in hiddenSections) {
            item {
                val lastSurah = userStats?.lastReadSurahName ?: "الفاتحة"
                val lastPage = userStats?.lastReadPageNumber ?: 1
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = surface,
                    tonalElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            viewModel.openMushafAtPage(lastPage)
                        }
                        .testTag("dash_last_read_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(primary, Brand.light))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "آخر ما تم قراءته",
                                fontSize = 11.sp,
                                color = GoldAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "سورة $lastSurah",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = onSurface
                            )
                            Text(
                                text = "صفحة $lastPage من 604 • ${bookmarks.size} علامة مرجعية",
                                fontSize = 12.sp,
                                color = onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = primary.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("متابعة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primary)
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ٤) قسم متابعة الورد اليومي والختمة
        if (DashboardPrefs.SEC_WIRD_KHATMA !in hiddenSections) {
            item {
                val targetPages = (userStats?.dailyWirdTargetPages ?: 10).coerceAtLeast(1)
                val readPages = userStats?.todayWirdPagesRead ?: 0
                val progress = (readPages.toFloat() / targetPages.toFloat()).coerceIn(0f, 1f)
                val activeKhatma = khatmat.firstOrNull { !it.isCompleted && it.currentPagesRead < it.totalPages }
                val doneDays = activeKhatma?.let { com.example.data.more.MoreStore.khatmaDoneDays(context, it.id).size } ?: 0
                val khatmaPct = if (activeKhatma != null && activeKhatma.targetDays > 0) {
                    (doneDays * 100 / activeKhatma.targetDays).coerceIn(0, 100)
                } else 0

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dash_wird_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الورد اليومي والختمة",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = onSurface
                                )
                                Text(
                                    text = if (activeKhatma != null) {
                                        "ختمتك: $khatmaPct٪ • ورد اليوم: $readPages / $targetPages صفحات"
                                    } else {
                                        "أنجزت $readPages من $targetPages صفحات اليوم"
                                    },
                                    fontSize = 12.sp,
                                    color = onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.incrementWirdPage()
                                    Toast.makeText(context, "تمت إضافة صفحة للورد اليومي", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("dash_add_wird_page_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("صفحة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape),
                            color = primary,
                            trackColor = primary.copy(alpha = 0.14f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.openMore(MoreSub.WIRD.name) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (activeKhatma != null) "عرض خطة الختمة" else "ابدأ ختمة جديدة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.openMore(MoreSub.HIFZ.name) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("الحفظ والمراجعة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // ٥) آية اليوم
        if (DashboardPrefs.SEC_DAILY_VERSE !in hiddenSections) {
            item {
                val (verse, ref) = remember {
                    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                    DASHBOARD_DAILY_AYAHS[day % DASHBOARD_DAILY_AYAHS.size]
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = primary.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth().testTag("dash_daily_ayah_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "آية اليوم",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = primary
                            )
                            IconButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("آية اليوم", "﴿ $verse ﴾\n[$ref]\n- عبر تطبيق ترتيلي"))
                                    Toast.makeText(context, "تم نسخ الآية", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الآية", tint = primary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "﴿ $verse ﴾",
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = onSurface
                        )
                        Text(
                            text = ref,
                            fontSize = 12.sp,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ٦) لوحة اليوم (الأذكار + الختمة + القبلة)
        if (DashboardPrefs.SEC_TODAY_BOARD !in hiddenSections) {
            item { TodayBoardCard(viewModel) }
        }

        // ٧) إذاعة القرآن الكريم المباشرة
        if (DashboardPrefs.SEC_RADIO !in hiddenSections) {
            item {
                val isPlayingCairo = playbackState.isLiveRadio && playbackState.state == PlayerState.PLAYING
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth().testTag("dash_radio_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Brand.dark, primary)))
                            .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(GoldAccent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Radio, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إذاعة القرآن الكريم",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = when {
                                    isPlayingCairo -> "● جاري البث المباشر الآن"
                                    !isOnline -> "تحتاج إلى إنترنت للبث المباشر"
                                    else -> "بث مباشر ٢٤ ساعة من القاهرة"
                                },
                                fontSize = 12.sp,
                                color = if (isPlayingCairo) GoldAccent else Color.White.copy(alpha = 0.82f)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isPlayingCairo) viewModel.togglePlayPause() else viewModel.playCairoRadio()
                            },
                            modifier = Modifier
                                .background(GoldAccent, CircleShape)
                                .testTag("dash_radio_play_btn")
                        ) {
                            Icon(
                                imageVector = if (isPlayingCairo) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlayingCairo) "إيقاف" else "تشغيل",
                                tint = Color(0xFF2B1D00)
                            )
                        }
                    }
                }
            }
        }

        // ٨) العد التنازلي لرمضان
        if (DashboardPrefs.SEC_RAMADAN !in hiddenSections) {
            item { RamadanCountdownCard(onClick = { viewModel.openMore(MoreSub.RAMADAN.name) }) }
        }

        // ٩) حديث اليوم مع مصدره ودرجته
        if (DashboardPrefs.SEC_HADITH !in hiddenSections) {
            item {
                val h = viewModel.hadithOfTheDay
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = surface,
                    tonalElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { viewModel.setTab(AppNavTab.HADITH) }
                        .testTag("dash_hadith_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حديث اليوم", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = primary)
                            Surface(color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = h.grade,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(h.matn, fontSize = 15.sp, lineHeight = 25.sp, fontWeight = FontWeight.Medium, color = onSurface)
                        Text("المصدر: ${h.reference}", fontSize = 12.sp, color = onSurfaceVariant)
                    }
                }
            }
        }

        // ١٠) دعاء اليوم ومصدره
        if (DashboardPrefs.SEC_DUA !in hiddenSections) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().testTag("dash_dua_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("دعاء اليوم (${todayDua.dayOfWeek})", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = primary)
                            IconButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("دعاء اليوم", "${todayDua.arabicText}\n[${todayDua.source}]\n- عبر تطبيق ترتيلي"))
                                    Toast.makeText(context, "تم نسخ الدعاء", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الدعاء", tint = onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "« ${todayDua.arabicText} »",
                            fontSize = 16.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("المصدر: ${todayDua.source}", fontSize = 12.sp, color = onSurfaceVariant)
                    }
                }
            }
        }

        // ١١) السبحة الإلكترونية التفاعلية
        if (DashboardPrefs.SEC_TASBEEH !in hiddenSections) {
            item {
                InteractiveTasbeehWidget(
                    currentCount = tasbeehCount,
                    preset = tasbeehPreset,
                    onTap = { viewModel.tapTasbeeh() },
                    onReset = { viewModel.resetTasbeeh() }
                )
            }
        }

        // شريط سريع لمركز المفضلة والتخصيص والعودة للواجهة الكلاسيكية
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenFavorites,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dash_open_favorites_btn")
                ) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("المفضلة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenCustomize,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dash_open_customize_btn")
                ) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مركز التخصيص", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModernPrayerHeroCard(
    prayerData: com.example.data.model.PrayerTimesData,
    onOpenAdhan: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val now = rememberNowTicker()
    val adhanOrder = listOf(prayerData.fajr, prayerData.dhuhr, prayerData.asr, prayerData.maghrib, prayerData.isha)
    var nextIdx = -1
    var nextAt = 0L
    for (i in adhanOrder.indices) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, adhanOrder[i].hour24)
            set(Calendar.MINUTE, adhanOrder[i].minute)
        }
        if (cal.timeInMillis > now) {
            nextIdx = i
            nextAt = cal.timeInMillis
            break
        }
    }
    if (nextIdx < 0) {
        nextIdx = 0
        nextAt = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, adhanOrder[0].hour24)
            set(Calendar.MINUTE, adhanOrder[0].minute)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }
    val nextPrayer = adhanOrder[nextIdx]
    val storedAdhan = AlarmClock.get(context, AlarmClock.adhanKey(nextIdx))
    val scheduled = storedAdhan != null && kotlin.math.abs(storedAdhan - nextAt) <= 120_000L

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable { onOpenAdhan() }
            .testTag("modern_prayer_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Brand.dark, Brand.primary, Brand.light)
                    )
                )
        ) {
            // زخرفة هندسية هادئة داخل الكارت
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = GoldAccent.copy(alpha = 0.09f),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.08f, size.height * 0.12f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.minDimension * 0.45f,
                    center = Offset(size.width * 0.92f, size.height * 0.85f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // الموقع وزر الإعدادات
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "الموقع",
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = prayerData.locationName,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenSettings() }
                            .testTag("modern_prayer_settings_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = "ضبط المواقيت", tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("ضبط", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // الصلاة القادمة + العد التنازلي الحي
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "الصلاة القادمة",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = nextPrayer.nameArabic,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (scheduled) "🔔 المنبه مجدول" else "اضغط لضبط تنبيه الأذان",
                            fontSize = 11.sp,
                            color = if (scheduled) Color(0xFFB9F6CA) else GoldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = nextPrayer.timeFormatted,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldAccent
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "بعد ${formatRemaining(nextAt - now)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // شريط مواقيت الصلاة الخمس + الشروق
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prayerData.allPrayers.forEach { p ->
                        val isNext = p.nameArabic == nextPrayer.nameArabic
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isNext) GoldAccent else Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.widthIn(min = 58.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = p.nameArabic,
                                    fontSize = 11.sp,
                                    fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isNext) Color(0xFF1F1600) else Color.White.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                                Text(
                                    text = p.timeFormatted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNext) Color(0xFF1F1600) else Color.White,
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

private data class ShortcutMeta(val title: String, val icon: ImageVector, val color: Color)

@Composable
private fun shortcutMeta(id: String): ShortcutMeta = when (id) {
    DashboardPrefs.SC_QURAN -> ShortcutMeta("المصحف", Icons.Default.MenuBook, MaterialTheme.colorScheme.primary)
    DashboardPrefs.SC_AZKAR -> ShortcutMeta("الأذكار", Icons.Default.Favorite, Color(0xFF0F7A62))
    DashboardPrefs.SC_QIBLA -> ShortcutMeta("القبلة", Icons.Default.Explore, Color(0xFFB8860B))
    DashboardPrefs.SC_TASBEEH -> ShortcutMeta("التسبيح", Icons.Default.RadioButtonChecked, Color(0xFF28547A))
    DashboardPrefs.SC_AUDIO -> ShortcutMeta("التلاوات", Icons.Default.Headphones, Color(0xFF8D5B18))
    DashboardPrefs.SC_HADITH -> ShortcutMeta("الحديث", Icons.Default.AutoStories, Color(0xFF7A1F2B))
    DashboardPrefs.SC_WIRD -> ShortcutMeta("الختمة", Icons.Default.Bookmark, Color(0xFF1B5E20))
    DashboardPrefs.SC_SEARCH -> ShortcutMeta("البحث", Icons.Default.Search, MaterialTheme.colorScheme.primary)
    DashboardPrefs.SC_FAVORITES -> ShortcutMeta("المفضلة", Icons.Default.Star, Color(0xFFC98A2E))
    DashboardPrefs.SC_NOTIFICATIONS -> ShortcutMeta("الإشعارات", Icons.Default.Notifications, Color(0xFF3E6B89))
    DashboardPrefs.SC_CUSTOMIZE -> ShortcutMeta("التخصيص", Icons.Default.Palette, Color(0xFF6A4C93))
    else -> ShortcutMeta("الويدجت", Icons.Default.Widgets, Color(0xFF0C5C52))
}

@Composable
private fun ModernShortcutTile(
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
            .heightIn(min = 78.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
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
                Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(21.dp))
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
