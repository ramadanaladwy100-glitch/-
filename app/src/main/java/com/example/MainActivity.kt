package com.example

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.*
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import com.example.ui.viewmodel.TarteeliViewModelFactory

class MainActivity : ComponentActivity() {

    private fun requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }

    private val viewModel: TarteeliViewModel by viewModels {
        TarteeliViewModelFactory(application)
    }

    override fun onResume() {
        super.onResume()
        // On returning from Settings, reconcile local alarms and retry the missed summary.
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.example.data.notifications.BootReceiver.rearmLocal(applicationContext)
        }
        // كل مرة التطبيق يرجع للمقدمة (الفاصل ٦ ساعات جوه shouldCheck)
        try { viewModel.checkForUpdate() } catch (_: Exception) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        com.example.data.notifications.CrashLog.install(applicationContext)
        super.onCreate(savedInstanceState)
        com.example.data.quran.QuranSurahTextProvider.init(this)
        com.example.data.more.FontPrefs.load(this)
        com.example.data.more.CardBackgroundPrefs.load(this)
        com.example.data.more.PageQualityPrefs.load(this)
        try { viewModel.checkForUpdate() } catch (_: Exception) {}
        try { intent?.getStringExtra("open_tab")?.let { viewModel.setTab(com.example.ui.viewmodel.AppNavTab.valueOf(it)) } } catch (_: Exception) {}
        // فتح قسم فرعي مباشرة (بيستخدمه الإشعار وفي اختبار الشاشات)
        try { intent?.getStringExtra("open_more")?.let { viewModel.openMore(it) } } catch (_: Exception) {}
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        setContent {
            val appDark by viewModel.appDarkMode.collectAsState()
            val appThemeId by viewModel.appTheme.collectAsState()
            val appFontId by com.example.data.more.FontPrefs.appFont.collectAsState()
            val quranFontId by com.example.data.more.FontPrefs.quranFont.collectAsState()
            MyApplicationTheme(
                darkTheme = appDark ?: androidx.compose.foundation.isSystemInDarkTheme(),
                themeId = appThemeId,
                fontFamily = com.example.ui.theme.fontById(appFontId).family
            ) {
                // Ensure natural RTL layout direction for Arabic Quran App
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    com.example.ui.theme.LocalQuranFont provides (com.example.ui.theme.fontById(quranFontId).family
                        ?: androidx.compose.ui.text.font.FontFamily.Serif)
                ) {
                    // التطبيق بيفتح على الشاشة الرئيسية على طول — مفيش أنيميشن افتتاحي
                    var showGuide by androidx.compose.runtime.saveable.rememberSaveable {
                        androidx.compose.runtime.mutableStateOf(!com.example.data.more.GuidePrefs.seen(this@MainActivity))
                    }
                    Box(Modifier.fillMaxSize()) {
                        TarteeliMainApp(viewModel = viewModel)
                        if (showGuide) {
                            com.example.ui.screens.GuideScreen(onDone = {
                                showGuide = false
                                com.example.data.more.GuidePrefs.markSeen(this@MainActivity)
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TarteeliMainApp(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val isPrayerSettingsOpen by viewModel.isPrayerSettingsOpen.collectAsState()
    val isQiblaOpen by viewModel.isQiblaOpen.collectAsState()
    val isTvModeOpen by viewModel.isTvModeOpen.collectAsState()
    val tvSurah by viewModel.tvSurah.collectAsState()
    val tvAyah by viewModel.tvAyah.collectAsState()
    val tvReciterId by viewModel.tvReciterId.collectAsState()
    val isAsmaOpen by viewModel.isAsmaOpen.collectAsState()
    val prayerSettings by viewModel.prayerSettings.collectAsState()
    val prayerData by viewModel.prayerTimes.collectAsState()
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    val profile = androidx.compose.runtime.remember { appCtx.getSharedPreferences("tarteeli_profile", android.content.Context.MODE_PRIVATE) }
    var showName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(!profile.contains("name")) }
    var name by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    if (showName) AlertDialog(
        onDismissRequest = {}, title = { Text("اسمك إيه؟") },
        text = { OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text("اسمك") }, singleLine = true) },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
            profile.edit().putString("name", name.trim()).apply(); showName = false
        }) { Text("ابدأ") } }
    )
    androidx.compose.runtime.LaunchedEffect(prayerData) {
        try {
            val items = prayerData.allPrayers
            com.example.data.more.MoreStore.savePrayerTimes(appCtx, items.map { it.nameArabic }, items.map { it.hour24 }, items.map { it.minute })
            com.example.data.more.PrayerWidgetProvider.refresh(appCtx)
            com.example.data.more.ClockWidgetProvider.refresh(appCtx)
            com.example.data.more.TarteeliClockWidgetProvider.refreshAll(appCtx)
        } catch (_: Exception) {}
    }

    val khatmatList by viewModel.khatmat.collectAsState()
    androidx.compose.runtime.LaunchedEffect(khatmatList, prayerSettings) {
        try {
            val active = khatmatList.firstOrNull { !it.isCompleted && it.currentPagesRead < it.totalPages }
            val doneDays = active?.let { com.example.data.more.MoreStore.khatmaDoneDays(appCtx, it.id).size } ?: 0
            com.example.data.more.MoreStore.saveKhatmaSummary(
                appCtx,
                active?.let { com.example.data.more.KhatmaPlan.daySummary(it, doneDays) } ?: ""
            )
            com.example.data.more.MoreStore.saveKhatmaPercent(
                appCtx,
                if (active != null && active.targetDays > 0) (doneDays * 100 / active.targetDays) else 0
            )
            com.example.data.more.KhatmaWidgetProvider.refresh(appCtx)
            com.example.data.more.AyahWidgetProvider.refresh(appCtx)
            com.example.data.more.SalawatWidgetProvider.refresh(appCtx)
            com.example.data.more.MoreStore.saveLocation(appCtx, prayerSettings.latitude, prayerSettings.longitude)
            com.example.data.more.MoreStore.saveLocationLabel(appCtx, prayerSettings.cityArabic)
            com.example.data.more.PrayerWidgetProvider.refresh(appCtx)
        } catch (_: Exception) {}
    }

    BackHandler(enabled = isTvModeOpen || isPrayerSettingsOpen || isQiblaOpen || isAsmaOpen || currentTab != AppNavTab.HOME) {
        viewModel.goBackInApp()
    }

    if (isTvModeOpen) {
        com.example.ui.screens.TvModeHost(
            viewModel = viewModel,
            surahNumber = tvSurah,
            startAyah = tvAyah,
            reciterId = tvReciterId,
            onExit = { viewModel.closeTvMode() }
        )
    } else if (isPrayerSettingsOpen) {
        PrayerSettingsScreen(
            viewModel = viewModel,
            onNavigateBack = { viewModel.closePrayerSettings() }
        )
    } else if (isQiblaOpen) {
        if (com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM) {
            Box(Modifier.fillMaxSize()) {
                com.example.ui.screens.CreamBackdrop()
                QiblaCompassScreen(
                    latitude = prayerSettings.latitude,
                    longitude = prayerSettings.longitude,
                    locationName = "${prayerSettings.cityArabic}، ${prayerSettings.countryArabic}",
                    onClose = { viewModel.closeQibla() }
                )
            }
        } else com.example.ui.components.WallpaperBox(com.example.data.theme.WallpaperScreen.QIBLA) {
            QiblaCompassScreen(
                latitude = prayerSettings.latitude,
                longitude = prayerSettings.longitude,
                locationName = "${prayerSettings.cityArabic}، ${prayerSettings.countryArabic}",
                onClose = { viewModel.closeQibla() }
            )
        }
    } else if (isAsmaOpen) {
        AsmaUlHusnaScreen(onClose = { viewModel.closeAsma() })
    } else {
        Scaffold(
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                ) {
                    // Persistent Floating Mini-Player
                    MiniPlayerBar(
                        playback = playbackState,
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onStop = { viewModel.stopAudio() },
                        onOpenFullPlayer = { viewModel.setTab(AppNavTab.AUDIO) }
                    )

                    // Material 3 Navigation Bar
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        modifier = Modifier.testTag("main_navigation_bar")
                    ) {
                        listOf(AppNavTab.HOME, AppNavTab.QURAN, AppNavTab.ADHAN, AppNavTab.AZKAR, AppNavTab.MORE).forEach { tab ->
                            val isSelected = currentTab == tab || (tab == AppNavTab.MORE && currentTab in listOf(AppNavTab.HADITH, AppNavTab.AUDIO, AppNavTab.STATS))
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { if (tab == AppNavTab.MORE) viewModel.openMore(null) else viewModel.setTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = when (tab) {
                                            AppNavTab.HOME -> if (isSelected) Icons.Default.Home else Icons.Default.Home
                                            AppNavTab.QURAN -> if (isSelected) Icons.Default.MenuBook else Icons.Default.Book
                                            AppNavTab.HADITH -> if (isSelected) Icons.Default.AutoStories else Icons.Default.HistoryEdu
                                            AppNavTab.AUDIO -> if (isSelected) Icons.Default.Radio else Icons.Default.Headphones
                                            AppNavTab.ADHAN -> if (isSelected) Icons.Default.Campaign else Icons.Default.Campaign
                                            AppNavTab.AZKAR -> if (isSelected) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                                            AppNavTab.STATS -> if (isSelected) Icons.Default.Analytics else Icons.Default.BarChart
                                            AppNavTab.MORE -> Icons.Default.Apps
                                        },
                                        contentDescription = tab.title,
                                        tint = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = GoldAccent.copy(alpha = 0.2f),
                                    selectedIconColor = EmeraldPrimary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tabTransition"
                ) { tab ->
                    val tabContent: @Composable () -> Unit = {
                        when (tab) {
                            AppNavTab.HOME -> HomeScreen(viewModel = viewModel)
                            AppNavTab.QURAN -> QuranScreen(viewModel = viewModel)
                            AppNavTab.HADITH -> HadithScreen(viewModel = viewModel)
                            AppNavTab.AUDIO -> AudioScreen(viewModel = viewModel)
                            AppNavTab.ADHAN -> AdhanScreen(viewModel = viewModel)
                            AppNavTab.AZKAR -> AzkarScreen(viewModel = viewModel)
                            AppNavTab.STATS -> StatsScreen(viewModel = viewModel)
                            AppNavTab.MORE -> MoreScreenHost(viewModel = viewModel)
                        }
                    }
                    // خلفية الشاشة المختارة. شاشة القرآن نفسها مش هنا: الورق بيفضل فاتح وبدون أي خلفية
                    val wallpaperScreen = when (tab) {
                        AppNavTab.HOME -> com.example.data.theme.WallpaperScreen.HOME
                        AppNavTab.ADHAN -> com.example.data.theme.WallpaperScreen.PRAYER
                        AppNavTab.AZKAR -> com.example.data.theme.WallpaperScreen.AZKAR
                        else -> null
                    }
                    // التصميم الفاتح الجديد: خلفية منت وزخرفة جامع بدل خلفية الصورة
                    val creamTheme = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM
                    if (creamTheme) {
                        Box(Modifier.fillMaxSize()) {
                            com.example.ui.screens.CreamBackdrop()
                            tabContent()
                        }
                    } else if (wallpaperScreen != null) {
                        com.example.ui.components.WallpaperBox(wallpaperScreen) { tabContent() }
                    } else {
                        tabContent()
                    }
                }
            }
        }
    }
}

@Composable
fun MoreScreenHost(viewModel: TarteeliViewModel) {
    val sub by viewModel.moreDestination.collectAsState()
    val current = sub?.let { n -> MoreSub.entries.firstOrNull { it.name == n } }
    when (current) {
        null -> MoreHubScreen(
            viewModel = viewModel,
            onOpen = { viewModel.openMore(it.name) },
        )
        MoreSub.RAMADAN -> RamadanScreen(viewModel = viewModel, onBack = { viewModel.openMore(null) })
        MoreSub.PRAYER_TRACKER -> PrayerTrackerScreen(onBack = { viewModel.openMore(null) })
        MoreSub.WIRD -> WirdScreen(viewModel = viewModel, onBack = { viewModel.openMore(null) })
        MoreSub.FASTING -> FastingScreen(onBack = { viewModel.openMore(null) })
        MoreSub.QIYAM -> QiyamScreen(onBack = { viewModel.openMore(null) })
        MoreSub.QADA -> QadaScreen(onBack = { viewModel.openMore(null) })
        MoreSub.DUAS -> DuasLibraryScreen(onBack = { viewModel.openMore(null) })
        MoreSub.HIFZ -> HifzScreen(viewModel = viewModel, onBack = { viewModel.openMore(null) })
        MoreSub.WIDGET -> WidgetInfoScreen(onBack = { viewModel.openMore(null) })
        MoreSub.TASBEEH -> TasbeehFullScreen(viewModel, onBack = { viewModel.openMore(null) })
        MoreSub.CALENDAR -> HijriCalendarScreen(onBack = { viewModel.openMore(null) })
        MoreSub.RECITERS -> OnlineRecitersScreen(viewModel, onBack = { viewModel.openMore(null) })
        MoreSub.RECORDER -> RecorderScreen(onBack = { viewModel.openMore(null) })
        MoreSub.DOWNLOADS -> DownloadsScreen(viewModel = viewModel, onBack = { viewModel.openMore(null) })
        MoreSub.RADIO -> AudioScreen(viewModel = viewModel, radioOnly = true, onBack = { viewModel.openMore(null) })
        MoreSub.SALAWAT -> SalawatScreen(onBack = { viewModel.openMore(null) })
        MoreSub.HADITH_PDF -> HadithPdfScreen(onBack = { viewModel.openMore(null) })
        MoreSub.TOOLS -> ReaderToolsScreen(viewModel, onBack = { viewModel.openMore(null) })
        MoreSub.LIBRARY -> LibraryScreen(onBack = { viewModel.openMore(null) })
        MoreSub.ISLAMIC_LIBRARY -> IslamicLibraryScreen(onBack = { viewModel.openMore(null) })
        MoreSub.LECTURES -> LecturesScreen(onBack = { viewModel.openMore(null) })
        MoreSub.FONTS -> FontsScreen(onBack = { viewModel.openMore(null) })
        MoreSub.WALLPAPERS -> WallpaperSettingsScreen(onClose = { viewModel.openMore(null) })
        MoreSub.CLOCK -> PrayerClockScreen(viewModel = viewModel, onClose = { viewModel.openMore(null) })
        MoreSub.REWARD -> ShareRewardScreen(onBack = { viewModel.openMore(null) })
        MoreSub.FIQH -> FiqhScreen(onBack = { viewModel.openMore(null) })
        MoreSub.HAJJ -> HajjScreen(onBack = { viewModel.openMore(null) })
        MoreSub.QISAS -> QisasScreen(onBack = { viewModel.openMore(null) })
        MoreSub.OUR_APPS -> OurAppsScreen(onBack = { viewModel.openMore(null) })
        MoreSub.DIAG -> com.example.ui.screens.AlarmDiagScreen(onBack = { viewModel.openMore(null) })
        MoreSub.GUIDE -> com.example.ui.screens.GuideScreen(
            showBack = true,
            onDone = { viewModel.openMore(null) }
        )
    }
}
