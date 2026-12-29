package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PlayerState
import com.example.ui.components.InteractiveTasbeehWidget
import com.example.ui.components.PrayerTimesCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel

@Composable
fun HomeScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profilePrefs = androidx.compose.runtime.remember { context.getSharedPreferences("tarteeli_profile", Context.MODE_PRIVATE) }
    var greetingName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(profilePrefs.getString("name", "") ?: "") }
    androidx.compose.runtime.DisposableEffect(profilePrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "name") greetingName = prefs.getString("name", "") ?: ""
        }
        profilePrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { profilePrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val prayerData by viewModel.prayerTimes.collectAsState()
    val todayDua by viewModel.todayDua.collectAsState()
    val userStats by viewModel.userStats.collectAsState()
    val tasbeehPreset by viewModel.activeTasbeehPreset.collectAsState()
    val tasbeehCount by viewModel.currentTasbeehCount.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val updateInfo by viewModel.updateInfo.collectAsState()

    // التصميم الفاتح الجديد: خلفية منت + زخرفة جامع مرسومة، ورأس بعنوان كبير
    val cream = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM
    // لاندسكيب: بنقصّر الهيدر والشرائح عشان كارت المواقيت يبان من غير تمرير.
    // مش بنعتمد على رقم ارتفاع ثابت: موبايل 720×1600 بـ280dpi بيطلع 411dp في اللاندسكيب
    // (أكبر من ٣٦٠)، فشرط «أقل من ٣٦٠» كان مش هيتفعّل على الجهاز ده خالص.
    // الشرط بقى: العرض أكبر من الارتفاع (لاندسكيب) والارتفاع قصير — والوضع الرأسي ما بيتأثرش.
    val compactLandscape = androidx.compose.ui.platform.LocalConfiguration.current.let {
        it.screenWidthDp > it.screenHeightDp && it.screenHeightDp < 480
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (cream) Modifier.background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(com.example.ui.theme.CreamMint, androidx.compose.ui.graphics.Color(0xFFFDFCF8))
                    )
                ) else Modifier
            )
            .padding(horizontal = 16.dp)
            .testTag("home_screen"),
        verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 4.dp else 16.dp),
        contentPadding = PaddingValues(top = if (compactLandscape) 4.dp else 12.dp, bottom = 90.dp)
    ) {
        // صلاحيات التنبيهات: بيظهر فوق خالص لما يكون فيه حاجة ناقصة، وبيختفي لوحده لما كله تمام
        item { com.example.ui.components.AlarmAccessCard() }
        item {
            val name = greetingName
            val darkPref by viewModel.appDarkMode.collectAsState()
            val isDark = darkPref ?: androidx.compose.foundation.isSystemInDarkTheme()
            // فوق خلفية صورة، النص الغامق مش بيتقرأ: بنحوله لأبيض
            val onWallpaper = androidx.compose.runtime.remember {
                com.example.data.theme.WallpaperStore.selectedId(
                    context, com.example.data.theme.WallpaperScreen.HOME
                ) != com.example.data.theme.WallpaperStore.DEFAULT_ID
            }
            val titleColor = if (onWallpaper) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.primary
            val subColor = if (onWallpaper) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            if (cream) {
                val nameIsArabic = name.any { it.code in 0x0600..0x06FF }
                val creamGreeting = when {
                    name.isBlank() -> "أهلاً بك"
                    nameIsArabic -> "أهلاً يا $name"
                    else -> "أهلاً بك"
                }
                CreamHomeHeader(
                    greeting = creamGreeting,
                    subtitle = "مواقيت الصلاة والقرآن في مكان واحد",
                    isDark = isDark,
                    onToggleDark = { viewModel.setAppDarkMode(!isDark) },
                    compact = compactLandscape
                )
                if (!compactLandscape) {
                    Spacer(modifier = Modifier.height(4.dp))
                    CreamSubLine(text = prayerData.hijriDateFormatted)
                }
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    // الاسم اللي المستخدم كتبه بنفسه في أول تشغيل (shared_prefs/tarteeli_profile).
                    // لو الاسم مش عربي منعرضهوش زي ما هو، ومش بنحرّفه — بنقول «أهلاً بك».
                    val nameIsArabic = name.any { it.code in 0x0600..0x06FF }
                    val greeting = when {
                        name.isBlank() -> "أهلاً بك في ترتيلي"
                        nameIsArabic -> "أهلاً يا $name"
                        else -> "أهلاً بك"
                    }
                    Text(greeting, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = titleColor)
                    Text(prayerData.hijriDateFormatted, color = subColor, fontSize = 14.sp)
                }
                IconButton(
                    onClick = { viewModel.setAppDarkMode(!isDark) },
                    modifier = Modifier.testTag("home_dark_mode_btn")
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Default.WbSunny else Icons.Default.DarkMode,
                        contentDescription = if (isDark) "الوضع النهاري" else "الوضع الليلي",
                        tint = titleColor
                    )
                }
            }
            if (!compactLandscape) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            com.example.data.more.DashboardPrefs.setHomeStyle(context, com.example.data.more.DashboardPrefs.HOME_TARTEELY)
                            viewModel.setAppTheme(com.example.ui.theme.THEME_TARTEELY)
                        },
                        label = { Text("ترتيلي الجديد", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("switch_to_tarteely_btn")
                    )
                    AssistChip(
                        onClick = {
                            com.example.data.more.DashboardPrefs.setHomeStyle(context, com.example.data.more.DashboardPrefs.HOME_MUSLIM)
                            viewModel.setAppTheme(com.example.ui.theme.THEME_MUSLIMUNA)
                        },
                        label = { Text("أنا مسلم", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.Mosque, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("switch_to_muslim_btn")
                    )
                    AssistChip(
                        onClick = {
                            com.example.data.more.DashboardPrefs.setHomeStyle(context, com.example.data.more.DashboardPrefs.HOME_MODERN)
                            viewModel.setAppTheme(com.example.ui.theme.THEME_CREAM)
                        },
                        label = { Text("العصرية", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.Dashboard, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("switch_to_modern_btn")
                    )
                    AssistChip(
                        onClick = { viewModel.openMore(MoreSub.SEARCH.name) },
                        label = { Text("بحث شامل", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("classic_open_search_btn")
                    )
                    AssistChip(
                        onClick = { viewModel.openMore(MoreSub.CUSTOMIZE.name) },
                        label = { Text("التخصيص", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.Palette, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("classic_open_customize_btn")
                    )
                }
            }
        }
        item {
            val themeId by viewModel.appTheme.collectAsState()
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 2.dp else 6.dp)) {
                if (!compactLandscape) com.example.ui.theme.TughraDivider()
                if (!compactLandscape) {
                    Text("شكل التطبيق", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState())
                ) {
                    com.example.ui.theme.AppThemes.forEach { t ->
                        val sel = themeId == t.id
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                                .clickable { viewModel.setAppTheme(t.id) }
                                .testTag("theme_" + t.id)
                        ) {
                            Text(
                                (if (sel) "✓ " else "") + t.title,
                                fontSize = if (compactLandscape) 11.sp else 13.sp,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    horizontal = if (compactLandscape) 10.dp else 14.dp,
                                    vertical = if (compactLandscape) 4.dp else 8.dp
                                )
                            )
                        }
                    }
                }
            }
        }
        item {
            val upd = updateInfo
            if (upd != null) UpdateCard(
                info = upd,
                onDownload = {
                    try {
                        context.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(upd.url))
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {}
                },
                onDismiss = { viewModel.dismissUpdate() }
            )
        }
        // في اللاندسكيب القصير بنشيل سطر «تحقق من التحديث» من الرئيسية: هو اللي كان
        // بيدفع كارت المواقيت تحت شريط التابات. الزرار موجود زي ما هو في الوضع الرأسي.
        if (!compactLandscape) {
            item {
                val status by viewModel.updateStatus.collectAsState()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { viewModel.checkForUpdate(force = true) },
                        modifier = Modifier.testTag("check_update_btn")
                    ) { Text("تحقق من التحديث", fontSize = 14.sp) }
                    if (status != null) Text(status!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("update_status"))
                }
            }
        }
        // 5 Prayer Times Card
        item {
            PrayerTimesCard(
                prayerData = prayerData,
                onOpenSettings = { viewModel.openPrayerSettings() }
            )
        }

        item { TodayBoardCard(viewModel) }

        item {
            FeatureGrid(
                viewModel,
                onOpen = { viewModel.openMore(it.name) },
                wallpaperScreen = com.example.data.theme.WallpaperScreen.HOME
            )
        }
        // Welcome Header with Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().testTag("hero_banner_card"),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_quran_hero),
                        contentDescription = "المصحف الشريف",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Gradient Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC08261C), Color(0xF504140E))
                                )
                            )
                    )

                    // Text Content
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = GoldAccent.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "تطبيق ترتيلي المبارك",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2A1E00)
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "أهلاً بك في رحاب القرآن الكريم",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Text(
                                text = "${prayerData.gregorianDateFormatted} • ${prayerData.hijriDateFormatted}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = GoldAccent.copy(alpha = 0.95f),
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }
        }

        // Ramadan Countdown Card (العد التنازلي لرمضان)
        item {
            com.example.ui.components.RamadanCountdownCard(onClick = { viewModel.openMore("RAMADAN") })
        }

        // Daily Wird & Continue Reading Card
        item {
            val stats = userStats
            val targetPages = stats?.dailyWirdTargetPages ?: 10
            val readPages = stats?.todayWirdPagesRead ?: 0
            val lastSurah = stats?.lastReadSurahName ?: "الفاتحة"
            val lastPage = stats?.lastReadPageNumber ?: 1
            val progressPercent = (readPages.toFloat() / targetPages.toFloat()).coerceIn(0f, 1f)

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth().testTag("daily_wird_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "الورد اليومي للقرآن الكريم",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "أنجزت $readPages من أصل $targetPages صفحات اليوم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // +1 Page Quick Action
                        Button(
                            onClick = {
                                viewModel.incrementWirdPage()
                                Toast.makeText(context, "تمت إضافة صفحة للورد اليومي 🌿", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.testTag("increment_wird_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ صفحة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Progress Bar
                    LinearProgressIndicator(
                        progress = { progressPercent },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = EmeraldPrimary.copy(alpha = 0.15f)
                    )

                    // Continue Reading Action Banner
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.goToPage(lastPage)
                                viewModel.setTab(AppNavTab.QURAN)
                            }
                            .testTag("continue_reading_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "واصل القراءة: سورة $lastSurah (صفحة $lastPage)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Live Cairo Quran Radio Banner
        item {
            val isPlayingCairo = playbackState.isLiveRadio && playbackState.state == PlayerState.PLAYING

            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().testTag("cairo_radio_quick_card"),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmeraldDark, EmeraldPrimary)
                            )
                        )
                        .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(GoldAccent.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radio,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "إذاعة القرآن الكريم من القاهرة",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = if (isPlayingCairo) "● جاري البث المباشر الآن" else "بث مباشر رسمي ٢٤ ساعة",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isPlayingCairo) GoldLight else Color.White.copy(alpha = 0.8f)
                                    )
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (isPlayingCairo) viewModel.togglePlayPause() else viewModel.playCairoRadio()
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .background(GoldAccent, CircleShape)
                                .testTag("play_cairo_radio_btn")
                        ) {
                            Icon(
                                imageVector = if (isPlayingCairo) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlayingCairo) "إيقاف" else "تشغيل الإذاعة",
                                tint = Color(0xFF2B1D00),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Shortcuts Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "الأقسام والخدمات السريعة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickShortcutItem(
                        title = "المصحف الشريف",
                        subtitle = "تصفح كتابي واقعي",
                        icon = Icons.Default.AutoStories,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab(AppNavTab.QURAN) }
                    )
                    QuickShortcutItem(
                        title = "كبار القرّاء",
                        subtitle = "مصر والعالم الإسلامي",
                        icon = Icons.Default.Headphones,
                        color = Color(0xFF8D5B18),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab(AppNavTab.AUDIO) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickShortcutItem(
                        title = "الأحاديث والسيرة",
                        subtitle = "البخاري ومسلم والسيرة",
                        icon = Icons.Default.AutoStories,
                        color = Color(0xFFC5A059),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab(AppNavTab.HADITH) }
                    )
                    QuickShortcutItem(
                        title = "الأذكار اليومية",
                        subtitle = "الصباح والمساء والنوم",
                        icon = Icons.Default.WbSunny,
                        color = Color(0xFF0F6E56),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab(AppNavTab.AZKAR) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickShortcutItem(
                        title = "مواقيت الصلاة",
                        subtitle = "الأذان ومواقيت اليوم",
                        icon = Icons.Default.Schedule,
                        color = Color(0xFF28547A),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab(AppNavTab.ADHAN) }
                    )
                    QuickShortcutItem(
                        title = "الإحصائيات",
                        subtitle = "تقدمك في الورد والصلاة",
                        icon = Icons.Default.Analytics,
                        color = Color(0xFF1B5E20),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setTab(AppNavTab.STATS) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickShortcutItem(
                        title = "إعدادات المواقيت",
                        subtitle = "الدولة والمدينة والـ GPS",
                        icon = Icons.Default.Tune,
                        color = Color(0xFF9C411A),
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.openPrayerSettings() }
                    )
                    QuickShortcutItem(
                        title = "تحديث فوري",
                        subtitle = "مزامنة Aladhan API",
                        icon = Icons.Default.Sync,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.refreshPrayerTimes() }
                    )
                }
            }
        }

        // Featured Hadith Card
        item {
            val dailyHadith = viewModel.hadithOfTheDay
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldAccent.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                    .clickable { viewModel.setTab(AppNavTab.HADITH) }
                    .testTag("home_daily_hadith_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "حديث نبوي شريف",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        Surface(
                            color = GoldAccent.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = dailyHadith.grade,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = dailyHadith.matn,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 24.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dailyHadith.reference,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TextButton(
                            onClick = { viewModel.setTab(AppNavTab.HADITH) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = "قراءة الشرح والسيرة 🌿",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Interactive Tasbeeh Counter
        item {
            InteractiveTasbeehWidget(
                currentCount = tasbeehCount,
                preset = tasbeehPreset,
                onTap = { viewModel.tapTasbeeh() },
                onReset = { viewModel.resetTasbeeh() }
            )
        }

        // Dua of the Day Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth().testTag("dua_of_the_day_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "دعاء اليوم (${todayDua.dayOfWeek})",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText(
                                    "دعاء اليوم",
                                    "${todayDua.arabicText}\n[${todayDua.source}]\n- عبر تطبيق ترتيلي"
                                )
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "تم نسخ دعاء اليوم", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "نسخ الدعاء", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Text(
                        text = "« ${todayDua.arabicText} »",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 28.sp,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldPrimary.copy(alpha = 0.05f))
                            .padding(14.dp)
                    )

                    Text(
                        text = todayDua.source,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UpdateCard(
    info: com.example.data.update.UpdateInfo,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("update_card"),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                "فيه نسخة جديدة",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column {
                Text(
                    "نسخة " + info.versionCode + " من ترتيلي نزلت" +
                        (if (info.sizeMb > 0) " (حوالي " + info.sizeMb + " ميجا)" else ""),
                    fontSize = 14.sp
                )
                if (info.notes.isNotBlank()) {
                    Text(
                        info.notes,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDownload, modifier = Modifier.testTag("update_download")) { Text("تحميل") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("update_later")) { Text("لاحقًا") }
        }
    )
}
