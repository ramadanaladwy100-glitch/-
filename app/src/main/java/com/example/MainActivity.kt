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
        // استعادة مستوى صوت النظام السابق إذا أُغلقت الخدمة فجأة أثناء الأذان
        runCatching { com.example.data.notifications.VolumeBoostManager.restorePendingIfAny(applicationContext) }
        // On returning from Settings, reconcile local alarms and retry the missed summary.
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.example.data.notifications.BootReceiver.rearmLocal(applicationContext)
        }
        // كل مرة التطبيق يرجع للمقدمة (الفاصل ٦ ساعات جوه shouldCheck)
        try { viewModel.checkForUpdate() } catch (_: Exception) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        com.example.data.notifications.CrashLog.install(applicationContext)
        runCatching { com.example.data.notifications.VolumeBoostManager.restorePendingIfAny(applicationContext) }
        super.onCreate(savedInstanceState)
        com.example.data.quran.QuranSurahTextProvider.init(this)
        com.example.data.more.FontPrefs.load(this)
        com.example.data.more.CardBackgroundPrefs.load(this)
        com.example.data.more.PageQualityPrefs.load(this)
        com.example.data.more.DashboardPrefs.load(this)
        try { viewModel.checkForUpdate() } catch (_: Exception) {}
        handleNavigationIntent(intent)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        setContent {
            val appDark by viewModel.appDarkMode.collectAsState()
            val appThemeId by viewModel.appTheme.collectAsState()
            val appFontId by com.example.data.more.FontPrefs.appFont.collectAsState()
            val quranFontId by com.example.data.more.FontPrefs.quranFont.collectAsState()
            val uiFontScale by com.example.data.more.DashboardPrefs.uiFontScale.collectAsState()
            val showSplashPref by com.example.data.more.DashboardPrefs.showSplash.collectAsState()
            MyApplicationTheme(
                darkTheme = appDark ?: androidx.compose.foundation.isSystemInDarkTheme(),
                themeId = appThemeId,
                fontFamily = com.example.ui.theme.fontById(appFontId).family,
                fontScale = uiFontScale
            ) {
                // Ensure natural RTL layout direction for Arabic Quran App
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    com.example.ui.theme.LocalQuranFont provides (com.example.ui.theme.fontById(quranFontId).family
                        ?: androidx.compose.ui.text.font.FontFamily.Serif)
                ) {
                    var splashDone by androidx.compose.runtime.saveable.rememberSaveable {
                        androidx.compose.runtime.mutableStateOf(!showSplashPref)
                    }
                    var showGuide by androidx.compose.runtime.saveable.rememberSaveable {
                        androidx.compose.runtime.mutableStateOf(!com.example.data.more.GuidePrefs.seen(this@MainActivity))
                    }
                    Box(Modifier.fillMaxSize()) {
                        TarteeliMainApp(viewModel = viewModel)
                        if (showGuide && splashDone) {
                            com.example.ui.screens.GuideScreen(onDone = {
                                showGuide = false
                                com.example.data.more.GuidePrefs.markSeen(this@MainActivity)
                            })
                        }
                        if (!splashDone) {
                            com.example.ui.screens.TarteelySplashScreen(
                                onFinished = { splashDone = true }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: android.content.Intent?) {
        if (intent == null) return
        try {
            intent.getStringExtra("open_tab")?.let {
                viewModel.setTab(com.example.ui.viewmodel.AppNavTab.valueOf(it))
            }
        } catch (_: Exception) {}
        try {
            intent.getStringExtra("open_more")?.let { viewModel.openMore(it) }
        } catch (_: Exception) {}
        try {
            val qPage = intent.getIntExtra("open_quran_page", 0)
            if (qPage in 1..604) viewModel.openMushafAtPage(qPage)
        } catch (_: Exception) {}
        try {
            when (intent.getStringExtra("navigate_to")) {
                "qibla" -> viewModel.openQibla()
                "quran" -> viewModel.setTab(com.example.ui.viewmodel.AppNavTab.QURAN)
                "adhan_settings" -> viewModel.openPrayerSettings()
            }
        } catch (_: Exception) {}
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
        onDismissRequest = {
            profile.edit().putString("name", "").apply()
            showName = false
        },
        title = { Text("اسمك إيه؟") },
        text = { OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text("اسمك (اختياري)") }, singleLine = true) },
        dismissButton = {
            TextButton(onClick = {
                profile.edit().putString("name", "").apply()
                showName = false
            }) { Text("تخطي") }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
            profile.edit().putString("name", name.trim()).apply(); showName = false
        }) { Text("ابدأ") } }
    )
    androidx.compose.runtime.LaunchedEffect(prayerData) {
        try {
            val items = prayerData.allPrayers
            com.example.data.more.MoreStore.savePrayerTimes(appCtx, items.map { it.nameArabic }, items.map { it.hour24 }, items.map { it.minute })
            com.example.data.more.WidgetConfigStore.refreshAll(appCtx)
            com.example.data.more.WidgetUpdateReceiver.scheduleNextPrayerTransition(appCtx)
        } catch (_: Exception) {}
    }

    val khatmatList by viewModel.khatmat.collectAsState()
    androidx.compose.runtime.LaunchedEffect(khatmatList, prayerSettings) {
        try {
            val active = khatmatList.firstOrNull { !it.isCompleted && it.currentPagesRead < it.totalPages }
            val doneDays = active?.let { com.example.data.more.MoreStore.khatmaDoneDays(appCtx, it.id).size } ?: 0
            val pct = if (active != null && active.targetDays > 0) (doneDays * 100 / active.targetDays).coerceIn(0, 100) else 0
            com.example.data.more.MoreStore.saveKhatmaSummary(
                appCtx,
                active?.let { com.example.data.more.KhatmaPlan.daySummary(it, doneDays) } ?: ""
            )
            com.example.data.more.MoreStore.saveKhatmaPercent(appCtx, pct)
            if (active != null) {
                val info = com.example.data.more.KhatmaPlan.compute(active)
                val todayIdx = com.example.data.more.KhatmaPlan.todayIndex(active)
                val range = com.example.data.more.KhatmaPlan.wird(active, todayIdx)
                com.example.data.more.WidgetConfigStore.saveKhatmaDetails(
                    context = appCtx,
                    pagesToday = info.pagesToday,
                    pagesRead = active.currentPagesRead,
                    totalPages = active.totalPages,
                    daysLeft = info.daysLeft,
                    percent = pct,
                    rangeText = range?.let { "(ص ${it.startPage}–${it.endPage})" } ?: ""
                )
            }
            com.example.data.more.MoreStore.saveLocation(appCtx, prayerSettings.latitude, prayerSettings.longitude)
            com.example.data.more.MoreStore.saveLocationLabel(appCtx, prayerSettings.cityArabic)
            com.example.data.more.KhatmaWidgetProvider.refresh(appCtx)
            com.example.data.more.PrayerWidgetProvider.refresh(appCtx)
            com.example.data.more.PrayerClockMediumWidgetProvider.refresh(appCtx)
            com.example.data.more.PrayerClockLargeWidgetProvider.refresh(appCtx)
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
        val currentThemeId = com.example.ui.theme.LocalAppTheme.current.id
        if (currentThemeId == com.example.ui.theme.THEME_TARTEELY) {
            Box(Modifier.fillMaxSize()) {
                com.example.ui.components.TarteelyGeometricBackdrop()
                QiblaCompassScreen(
                    latitude = prayerSettings.latitude,
                    longitude = prayerSettings.longitude,
                    locationName = "${prayerSettings.cityArabic}، ${prayerSettings.countryArabic}",
                    onClose = { viewModel.closeQibla() }
                )
            }
        } else if (currentThemeId == com.example.ui.theme.THEME_MUSLIMUNA) {
            Box(Modifier.fillMaxSize()) {
                com.example.ui.screens.MuslimunaBackdrop()
                QiblaCompassScreen(
                    latitude = prayerSettings.latitude,
                    longitude = prayerSettings.longitude,
                    locationName = "${prayerSettings.cityArabic}، ${prayerSettings.countryArabic}",
                    onClose = { viewModel.closeQibla() }
                )
            }
        } else if (currentThemeId == com.example.ui.theme.THEME_CREAM) {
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
        val tId = com.example.ui.theme.LocalAppTheme.current.id
        if (tId == com.example.ui.theme.THEME_TARTEELY) {
            Box(Modifier.fillMaxSize()) {
                com.example.ui.components.TarteelyGeometricBackdrop()
                AsmaUlHusnaScreen(onClose = { viewModel.closeAsma() })
            }
        } else if (tId == com.example.ui.theme.THEME_MUSLIMUNA) {
            Box(Modifier.fillMaxSize()) {
                com.example.ui.screens.MuslimunaBackdrop()
                AsmaUlHusnaScreen(onClose = { viewModel.closeAsma() })
            }
        } else {
            AsmaUlHusnaScreen(onClose = { viewModel.closeAsma() })
        }
    } else {
        val currentMore by viewModel.moreDestination.collectAsState()
        val homeStyle by com.example.data.more.DashboardPrefs.homeStyle.collectAsState()
        val useHubChrome = homeStyle == com.example.data.more.DashboardPrefs.HOME_TARTEELY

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
                        onOpenFullPlayer = { viewModel.pushMore(MoreSub.QURAN_AUDIO_HUB.name) }
                    )

                    // Material 3 Navigation Bar
                    val tarteelyNav = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_TARTEELY
                    val muslimunaNav = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_MUSLIMUNA
                    val styledNav = tarteelyNav || muslimunaNav
                    val isDarkSurface = MaterialTheme.colorScheme.background.red < 0.25f
                    if (styledNav) {
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDarkSurface) 0.35f else 0.42f)
                        )
                    }
                    NavigationBar(
                        containerColor = when {
                            tarteelyNav -> if (isDarkSurface) Color(0xFF0D211B) else Color(0xFFFFFCF5)
                            muslimunaNav -> if (isDarkSurface) Color(0xFF0A201D) else Color(0xFFFCFEFD)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        tonalElevation = if (styledNav) 0.dp else 6.dp,
                        modifier = Modifier.testTag("main_navigation_bar")
                    ) {
                        val activeNavColor = if (styledNav) {
                            if (isDarkSurface) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        } else MaterialTheme.colorScheme.primary
                        val navIndicator = if (styledNav) {
                            MaterialTheme.colorScheme.secondary.copy(alpha = if (isDarkSurface) 0.20f else 0.16f)
                        } else activeNavColor.copy(alpha = 0.14f)

                        if (useHubChrome) {
                            val navEntries = listOf(
                                Triple("الرئيسية", Icons.Default.Home, "home") to (currentTab == AppNavTab.HOME),
                                Triple("القرآن", Icons.Default.MenuBook, "quran") to (
                                    currentTab == AppNavTab.QURAN ||
                                        (currentTab == AppNavTab.MORE && currentMore in setOf(
                                            MoreSub.QURAN_HUB.name, MoreSub.QURAN_TAFSIR.name, MoreSub.QURAN_ASBAB.name,
                                            MoreSub.QURAN_IRAB.name, MoreSub.QURAN_MEANINGS.name, MoreSub.QURAN_AUDIO_HUB.name,
                                            MoreSub.RADIO.name, MoreSub.WIRD.name, MoreSub.HIFZ.name, MoreSub.RECITERS.name, MoreSub.DOWNLOADS.name
                                        ))
                                ),
                                Triple("الصلاة", Icons.Default.Mosque, "prayer") to (
                                    currentTab == AppNavTab.ADHAN ||
                                        (currentTab == AppNavTab.MORE && currentMore in setOf(
                                            MoreSub.PRAYER_HUB.name, MoreSub.PRAYER_TIMES.name, MoreSub.ADHAN_CONTROL.name,
                                            MoreSub.MUEZZIN_PICKER.name, MoreSub.IQAMA_CONTROL.name, MoreSub.PRE_PRAYER_CONTROL.name,
                                            MoreSub.ADHAN_AUDIO_SETTINGS.name, MoreSub.PRAYER_TRACKER.name
                                        ))
                                ),
                                Triple("الأذكار", Icons.Default.Spa, "azkar") to (
                                    currentTab == AppNavTab.AZKAR ||
                                        (currentTab == AppNavTab.MORE && currentMore in setOf(
                                            MoreSub.AZKAR_HUB.name, MoreSub.AZKAR_MORNING.name, MoreSub.AZKAR_EVENING.name,
                                            MoreSub.AZKAR_POST_PRAYER.name, MoreSub.AZKAR_SLEEP.name, MoreSub.AZKAR_HOME.name,
                                            MoreSub.AZKAR_MOSQUE.name, MoreSub.AZKAR_WUDU_FOOD.name, MoreSub.TASBEEH.name
                                        ))
                                ),
                                Triple("الأقسام", Icons.Default.Apps, "more") to (
                                    currentTab in listOf(AppNavTab.HADITH, AppNavTab.AUDIO, AppNavTab.STATS) ||
                                        (currentTab == AppNavTab.MORE && currentMore !in setOf(
                                            MoreSub.QURAN_HUB.name, MoreSub.QURAN_TAFSIR.name, MoreSub.QURAN_ASBAB.name,
                                            MoreSub.QURAN_IRAB.name, MoreSub.QURAN_MEANINGS.name, MoreSub.QURAN_AUDIO_HUB.name,
                                            MoreSub.RADIO.name, MoreSub.WIRD.name, MoreSub.HIFZ.name, MoreSub.RECITERS.name, MoreSub.DOWNLOADS.name,
                                            MoreSub.PRAYER_HUB.name, MoreSub.PRAYER_TIMES.name, MoreSub.ADHAN_CONTROL.name,
                                            MoreSub.MUEZZIN_PICKER.name, MoreSub.IQAMA_CONTROL.name, MoreSub.PRE_PRAYER_CONTROL.name,
                                            MoreSub.ADHAN_AUDIO_SETTINGS.name, MoreSub.PRAYER_TRACKER.name,
                                            MoreSub.AZKAR_HUB.name, MoreSub.AZKAR_MORNING.name, MoreSub.AZKAR_EVENING.name,
                                            MoreSub.AZKAR_POST_PRAYER.name, MoreSub.AZKAR_SLEEP.name, MoreSub.AZKAR_HOME.name,
                                            MoreSub.AZKAR_MOSQUE.name, MoreSub.AZKAR_WUDU_FOOD.name, MoreSub.TASBEEH.name
                                        ))
                                )
                            )
                            navEntries.forEach { (triple, isSelected) ->
                                val (label, icon, tag) = triple
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = {
                                        when (tag) {
                                            "home" -> viewModel.setTab(AppNavTab.HOME)
                                            "quran" -> viewModel.openMore(MoreSub.QURAN_HUB.name)
                                            "prayer" -> viewModel.openMore(MoreSub.PRAYER_HUB.name)
                                            "azkar" -> viewModel.openMore(MoreSub.AZKAR_HUB.name)
                                            else -> viewModel.openMore(MoreSub.ISLAMIYAT_HUB.name)
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (isSelected) activeNavColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 10.5.sp
                                            ),
                                            color = if (isSelected) activeNavColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = navIndicator,
                                        selectedIconColor = activeNavColor,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_$tag")
                                )
                            }
                        } else {
                            listOf(AppNavTab.HOME, AppNavTab.QURAN, AppNavTab.ADHAN, AppNavTab.AZKAR, AppNavTab.MORE).forEach { tab ->
                                val isSelected = currentTab == tab || (tab == AppNavTab.MORE && currentTab in listOf(AppNavTab.HADITH, AppNavTab.AUDIO, AppNavTab.STATS))
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { if (tab == AppNavTab.MORE) viewModel.openMore(null) else viewModel.setTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = when (tab) {
                                                AppNavTab.HOME -> Icons.Default.Home
                                                AppNavTab.QURAN -> if (isSelected) Icons.Default.MenuBook else Icons.Default.Book
                                                AppNavTab.HADITH -> if (isSelected) Icons.Default.AutoStories else Icons.Default.HistoryEdu
                                                AppNavTab.AUDIO -> if (isSelected) Icons.Default.Radio else Icons.Default.Headphones
                                                AppNavTab.ADHAN -> Icons.Default.Campaign
                                                AppNavTab.AZKAR -> if (isSelected) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                                                AppNavTab.STATS -> if (isSelected) Icons.Default.Analytics else Icons.Default.BarChart
                                                AppNavTab.MORE -> Icons.Default.Apps
                                            },
                                            contentDescription = tab.title,
                                            tint = if (isSelected) activeNavColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 10.sp
                                            ),
                                            color = if (isSelected) activeNavColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = navIndicator,
                                        selectedIconColor = activeNavColor,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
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
                            AppNavTab.HOME -> {
                                when (homeStyle) {
                                    com.example.data.more.DashboardPrefs.HOME_CLASSIC -> HomeScreen(viewModel = viewModel)
                                    com.example.data.more.DashboardPrefs.HOME_MODERN -> ModernHomeDashboard(
                                        viewModel = viewModel,
                                        onSwitchToClassic = {
                                            com.example.data.more.DashboardPrefs.setHomeStyle(
                                                appCtx,
                                                com.example.data.more.DashboardPrefs.HOME_CLASSIC
                                            )
                                            val activeId = viewModel.appTheme.value
                                            if (activeId == com.example.ui.theme.THEME_TARTEELY || activeId == com.example.ui.theme.THEME_MUSLIMUNA) {
                                                viewModel.setAppTheme(com.example.ui.theme.THEME_EMERALD)
                                            }
                                        },
                                        onOpenSearch = { viewModel.pushMore(MoreSub.SEARCH.name) },
                                        onOpenFavorites = { viewModel.pushMore(MoreSub.FAVORITES.name) },
                                        onOpenNotifications = { viewModel.pushMore(MoreSub.NOTIFICATIONS.name) },
                                        onOpenCustomize = { viewModel.pushMore(MoreSub.CUSTOMIZE.name) }
                                    )
                                    com.example.data.more.DashboardPrefs.HOME_MUSLIM -> AnaMuslimHomeScreen(
                                        viewModel = viewModel,
                                        onSwitchStyle = { newStyle ->
                                            com.example.data.more.DashboardPrefs.setHomeStyle(appCtx, newStyle)
                                            when (newStyle) {
                                                com.example.data.more.DashboardPrefs.HOME_MUSLIM ->
                                                    viewModel.setAppTheme(com.example.ui.theme.THEME_MUSLIMUNA)
                                                com.example.data.more.DashboardPrefs.HOME_TARTEELY ->
                                                    viewModel.setAppTheme(com.example.ui.theme.THEME_TARTEELY)
                                                com.example.data.more.DashboardPrefs.HOME_CLASSIC ->
                                                    viewModel.setAppTheme(com.example.ui.theme.THEME_EMERALD)
                                                com.example.data.more.DashboardPrefs.HOME_MODERN ->
                                                    viewModel.setAppTheme(com.example.ui.theme.THEME_CREAM)
                                            }
                                        },
                                        onOpenSearch = { viewModel.pushMore(MoreSub.SEARCH.name) },
                                        onOpenFavorites = { viewModel.pushMore(MoreSub.FAVORITES.name) },
                                        onOpenNotifications = { viewModel.pushMore(MoreSub.NOTIFICATIONS.name) },
                                        onOpenCustomize = { viewModel.pushMore(MoreSub.CUSTOMIZE.name) }
                                    )
                                    else -> TarteelyHomeScreen(
                                        viewModel = viewModel,
                                        onOpenSub = { sub -> viewModel.openMore(sub.name) }
                                    )
                                }
                            }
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
                    val activeThemeId = com.example.ui.theme.LocalAppTheme.current.id
                    if (activeThemeId == com.example.ui.theme.THEME_TARTEELY && tab != AppNavTab.QURAN) {
                        Box(Modifier.fillMaxSize()) {
                            com.example.ui.components.TarteelyGeometricBackdrop()
                            tabContent()
                        }
                    } else if (activeThemeId == com.example.ui.theme.THEME_MUSLIMUNA && tab != AppNavTab.QURAN) {
                        Box(Modifier.fillMaxSize()) {
                            com.example.ui.screens.MuslimunaBackdrop()
                            tabContent()
                        }
                    } else if (activeThemeId == com.example.ui.theme.THEME_CREAM) {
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
    val back: () -> Unit = { viewModel.popMore() }
    val push: (MoreSub) -> Unit = { viewModel.pushMore(it.name) }

    when (current) {
        null -> MoreHubScreen(
            viewModel = viewModel,
            onOpen = push
        )

        // ==== الأقسام الرئيسية السبعة المستقلة ====
        MoreSub.QURAN_HUB -> QuranHubScreen(viewModel = viewModel, onBack = back, onOpenSub = push)
        MoreSub.PRAYER_HUB -> PrayerHubScreen(viewModel = viewModel, onBack = back, onOpenSub = push)
        MoreSub.AZKAR_HUB -> AzkarHubScreen(onBack = back, onOpenSub = push)
        MoreSub.SUNNAH_HUB -> SunnahHubScreen(onBack = back, onOpenSub = push)
        MoreSub.RUQYAH_HUB -> RuqyahHubScreen(onBack = back, onOpenSub = push)
        MoreSub.PROPHETS_HUB -> ProphetStoriesHubScreen(onBack = back, onSearchGlobal = { push(MoreSub.SEARCH) })
        MoreSub.ISLAMIYAT_HUB -> IslamiyatHubScreen(viewModel = viewModel, onBack = back, onOpenSub = push)

        // ==== فروع القرآن الكريم ====
        MoreSub.QURAN_TAFSIR -> QuranScienceBrowserScreen(mode = QuranScienceMode.TAFSIR, onBack = back)
        MoreSub.QURAN_ASBAB -> QuranScienceBrowserScreen(mode = QuranScienceMode.ASBAB, onBack = back)
        MoreSub.QURAN_IRAB -> QuranScienceBrowserScreen(mode = QuranScienceMode.IRAB, onBack = back)
        MoreSub.QURAN_MEANINGS -> QuranScienceBrowserScreen(mode = QuranScienceMode.MEANINGS, onBack = back)
        MoreSub.QURAN_AUDIO_HUB -> AudioScreen(viewModel = viewModel)

        // ==== فروع الصلاة ====
        MoreSub.PRAYER_TIMES -> PrayerTimesDetailScreen(
            viewModel = viewModel,
            onBack = back,
            onOpenSettings = { viewModel.openPrayerSettings() },
            onOpenQibla = { viewModel.openQibla() }
        )
        MoreSub.ADHAN_CONTROL -> AdhanControlScreen(
            viewModel = viewModel,
            onBack = back,
            onOpenDiag = { push(MoreSub.DIAG) },
            onOpenAudioSettings = { push(MoreSub.ADHAN_AUDIO_SETTINGS) }
        )
        MoreSub.MUEZZIN_PICKER -> MuezzinPickerScreen(viewModel = viewModel, onBack = back)
        MoreSub.IQAMA_CONTROL -> IqamaControlScreen(viewModel = viewModel, onBack = back)
        MoreSub.PRE_PRAYER_CONTROL -> PrePrayerControlScreen(viewModel = viewModel, onBack = back)
        MoreSub.ADHAN_AUDIO_SETTINGS -> AdhanAudioSettingsScreen(viewModel = viewModel, onNavigateBack = back)

        // ==== فروع الأذكار (كل باب في صفحة مستقلة) ====
        MoreSub.AZKAR_MORNING -> AzkarCategoryReaderScreen(categoryId = "morning", viewModel = viewModel, onBack = back)
        MoreSub.AZKAR_EVENING -> AzkarCategoryReaderScreen(categoryId = "evening", viewModel = viewModel, onBack = back)
        MoreSub.AZKAR_POST_PRAYER -> AzkarCategoryReaderScreen(categoryId = "post_prayer", viewModel = viewModel, onBack = back)
        MoreSub.AZKAR_SLEEP -> AzkarCategoryReaderScreen(categoryId = "sleep", viewModel = viewModel, onBack = back)
        MoreSub.AZKAR_HOME -> AzkarCategoryReaderScreen(categoryId = "home", viewModel = viewModel, onBack = back)
        MoreSub.AZKAR_MOSQUE -> AzkarCategoryReaderScreen(categoryId = "mosque", viewModel = viewModel, onBack = back)
        MoreSub.AZKAR_WUDU_FOOD -> AzkarCategoryReaderScreen(categoryId = "wudu_food", viewModel = viewModel, onBack = back)

        // ==== فروع السنة النبوية (كل كتاب في صفحة مستقلة) ====
        MoreSub.HADITH_BOOK_ABUDAWUD -> HadithBookDetailScreen(bookId = "abudawud", viewModel = viewModel, onBack = back)
        MoreSub.HADITH_BOOK_TIRMIDHI -> HadithBookDetailScreen(bookId = "tirmidhi", viewModel = viewModel, onBack = back)
        MoreSub.HADITH_BOOK_NASAI -> HadithBookDetailScreen(bookId = "nasai", viewModel = viewModel, onBack = back)
        MoreSub.HADITH_BOOK_IBNMAJAH -> HadithBookDetailScreen(bookId = "ibnmajah", viewModel = viewModel, onBack = back)
        MoreSub.HADITH_BOOK_RIYAD -> HadithBookDetailScreen(bookId = "riyad", viewModel = viewModel, onBack = back)
        MoreSub.HADITH_BOOK_NAWAWI -> HadithBookDetailScreen(bookId = "nawawi40", viewModel = viewModel, onBack = back)
        MoreSub.HADITH_SEERAH -> HadithSeerahPage(viewModel = viewModel, onBack = back)
        MoreSub.HADITH_DAILY -> HadithDailyPage(viewModel = viewModel, onBack = back)
        MoreSub.HADITH_FAVORITES -> HadithFavoritesPage(viewModel = viewModel, onBack = back)

        // ==== فروع الرقية الشرعية ====
        MoreSub.RUQYAH_FULL -> RuqyahStandaloneScreen(mode = RuqyahPageMode.FULL, onBack = back)
        MoreSub.RUQYAH_VERSES -> RuqyahStandaloneScreen(mode = RuqyahPageMode.VERSES, onBack = back)
        MoreSub.RUQYAH_DUAS -> RuqyahStandaloneScreen(mode = RuqyahPageMode.DUAS, onBack = back)
        MoreSub.RUQYAH_FORTIFY -> RuqyahStandaloneScreen(mode = RuqyahPageMode.FORTIFY, onBack = back)
        MoreSub.RUQYAH_AUDIO -> RuqyahScreen(onBack = back)

        // ==== فروع الإسلاميات ====
        MoreSub.SEASONS_OBEDIENCE -> SeasonsOfObedienceScreen(onBack = back, onOpenSub = push)

        // ==== جميع الشاشات الموجودة سابقاً (محفوظة ١٠٠٪ دون حذف) ====
        MoreSub.RAMADAN -> RamadanScreen(viewModel = viewModel, onBack = back)
        MoreSub.PRAYER_TRACKER -> PrayerTrackerScreen(onBack = back)
        MoreSub.WIRD -> WirdScreen(viewModel = viewModel, onBack = back)
        MoreSub.FASTING -> FastingScreen(onBack = back)
        MoreSub.QIYAM -> QiyamScreen(onBack = back)
        MoreSub.QADA -> QadaScreen(onBack = back)
        MoreSub.DUAS -> DuasLibraryScreen(onBack = back)
        MoreSub.HIFZ -> HifzScreen(viewModel = viewModel, onBack = back)
        MoreSub.WIDGET -> WidgetInfoScreen(onBack = back)
        MoreSub.TASBEEH -> TasbeehFullScreen(viewModel, onBack = back)
        MoreSub.CALENDAR -> HijriCalendarScreen(onBack = back)
        MoreSub.RECITERS -> OnlineRecitersScreen(viewModel, onBack = back)
        MoreSub.RECORDER -> RecorderScreen(onBack = back)
        MoreSub.DOWNLOADS -> DownloadsScreen(viewModel = viewModel, onBack = back)
        MoreSub.RADIO -> AudioScreen(viewModel = viewModel, radioOnly = true, onBack = back)
        MoreSub.SALAWAT -> SalawatScreen(onBack = back)
        MoreSub.HADITH_PDF -> HadithPdfScreen(onBack = back)
        MoreSub.TOOLS -> ReaderToolsScreen(viewModel, onBack = back)
        MoreSub.LIBRARY -> LibraryScreen(onBack = back)
        MoreSub.ISLAMIC_LIBRARY -> IslamicLibraryScreen(onBack = back)
        MoreSub.LECTURES -> LecturesScreen(onBack = back)
        MoreSub.FONTS -> FontsScreen(onBack = back)
        MoreSub.WALLPAPERS -> WallpaperSettingsScreen(onClose = back)
        MoreSub.CLOCK -> PrayerClockScreen(viewModel = viewModel, onClose = back)
        MoreSub.REWARD -> ShareRewardScreen(onBack = back)
        MoreSub.FIQH -> FiqhScreen(onBack = back)
        MoreSub.HAJJ -> HajjScreen(onBack = back)
        MoreSub.QISAS -> ProphetStoriesHubScreen(onBack = back, onSearchGlobal = { push(MoreSub.SEARCH) })
        MoreSub.OUR_APPS -> OurAppsScreen(onBack = back)
        MoreSub.DIAG -> com.example.ui.screens.AlarmDiagScreen(onBack = back)
        MoreSub.SEARCH -> GlobalSearchScreen(viewModel = viewModel, onBack = back)
        MoreSub.FAVORITES -> FavoritesScreen(viewModel = viewModel, onBack = back)
        MoreSub.NOTIFICATIONS -> NotificationsCenterScreen(viewModel = viewModel, onBack = back)
        MoreSub.CUSTOMIZE -> CustomizationCenterScreen(viewModel = viewModel, onBack = back)
        MoreSub.RUQYAH -> RuqyahHubScreen(onBack = back, onOpenSub = push)
        MoreSub.TADABBUR -> IslamicKnowledgeScreen(kind = com.example.data.knowledge.KnowledgeKind.TADABBUR, onBack = back)
        MoreSub.AKHLAQ -> IslamicKnowledgeScreen(kind = com.example.data.knowledge.KnowledgeKind.AKHLAQ, onBack = back)
        MoreSub.SCHOLARS -> IslamicKnowledgeScreen(kind = com.example.data.knowledge.KnowledgeKind.SCHOLARS, onBack = back)
        MoreSub.OCCASIONS -> IslamicKnowledgeScreen(kind = com.example.data.knowledge.KnowledgeKind.OCCASIONS, onBack = back)
        MoreSub.ZAD_AL_MUSLIM -> ZadAlMuslimScreen(onBack = back)
        MoreSub.GUIDE -> com.example.ui.screens.GuideScreen(
            showBack = true,
            onDone = back
        )
    }
}
