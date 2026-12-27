package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Ayah
import com.example.data.model.Surah
import com.example.data.quran.QuranDataProvider
import com.example.ui.components.MushafPdfViewer
import com.example.ui.components.QuranBookPageView
import com.example.ui.components.ShareAyahDialog
import com.example.ui.components.TafsirBottomSheet
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.QuranReadingMode
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val currentPage by viewModel.currentPage.collectAsState()
    val readingMode by viewModel.quranReadingMode.collectAsState()
    val fontSize by viewModel.quranFontSize.collectAsState()
    val selectedAyahForTafsir by viewModel.selectedAyahForTafsir.collectAsState()
    val shareAyahItem by viewModel.shareAyahItem.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    var showIndexDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showJumpPageDialog by remember { mutableStateOf(false) }
    var showBrightnessDialog by remember { mutableStateOf(false) }
    var selectedIndexTab by remember { mutableStateOf(0) } // 0: Surahs, 1: Juz, 2: Bookmarks
    var pdfMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    // صفحة الصدقة الجارية: بتظهر ثانيتين أول ما المصحف يفتح
    var showDedication by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2000)
        showDedication = false
    }

    // الشاشة تفضل صاحية طول ما قارئ المصحف مفتوح، وترجع طبيعية أول ما يخرج
    val keepOnView = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(keepOnView) {
        keepOnView.keepScreenOn = true
        onDispose { keepOnView.keepScreenOn = false }
    }

    // Text-mode read-aloud (per-ayah) + current-verse highlight
    val context = LocalContext.current
    val mushafPrefs = remember { context.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE) }
    var textBrightness by remember { mutableStateOf(mushafPrefs.getFloat("screen_brightness", -1f)) }
    val activityWindow = (context as? android.app.Activity)?.window
    DisposableEffect(textBrightness, pdfMode) {
        if (!pdfMode && activityWindow != null) {
            val lp = activityWindow.attributes
            lp.screenBrightness = if (textBrightness in 0.05f..1f) textBrightness else android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            activityWindow.attributes = lp
        }
        onDispose {
            if (!pdfMode && activityWindow != null) {
                val lp = activityWindow.attributes
                lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                activityWindow.attributes = lp
            }
        }
    }
    var highlightedAyah by remember { mutableStateOf<Int?>(null) }
    var isReadingText by remember { mutableStateOf(false) }
    var readingAyahPos by remember { mutableStateOf(0) }
    var readingAyahTotal by remember { mutableStateOf(0) }
    var readingPageNum by remember { mutableStateOf(0) }
    // التشغيل التلقائي: شغّال افتراضيًا، ومحفوظ لو المستخدم قفله
    var autoNext by remember { mutableStateOf(com.example.data.more.AutoNextPrefs.on(context)) }
    val textPlayerHolder = remember { arrayOfNulls<com.example.data.audio.PageAyahPlayer>(1) }
    fun startPage(pageNum: Int, fromIndex: Int = 0) {
        val page = pageNum.coerceIn(1, 604)
        val pg = viewModel.quranRepo.getPage(page)
        val items = pg.ayahs.map { it.surahNumber to it.numberInSurah }
        if (items.isEmpty()) { isReadingText = false; return }
        readingPageNum = page
        readingAyahTotal = items.size
        readingAyahPos = fromIndex + 1
        val folder = mushafPrefs.getString("ayah_reciter", "Alafasy_128kbps") ?: "Alafasy_128kbps"
        textPlayerHolder[0]?.start(folder, items, fromIndex)
        isReadingText = true
    }


    DisposableEffect(Unit) {
        val player = com.example.data.audio.PageAyahPlayer(
            onAyah = { idx ->
                readingAyahPos = idx + 1
                val pg = viewModel.quranRepo.getPage(readingPageNum)
                highlightedAyah = pg.ayahs.getOrNull(idx)?.globalNumber
            },
            onFinished = {
                // الصفحة خلصت: لو التشغيل التلقائي شغّال، اللي بعدها تبدأ لوحدها لحد آخر المصحف
                if (autoNext && readingPageNum in 1 until 604) {
                    val nextPage = readingPageNum + 1
                    startPage(nextPage)
                    viewModel.openMushafAtPage(nextPage)
                } else {
                    isReadingText = false
                }
            },
            onError = { isReadingText = false }
        )
        textPlayerHolder[0] = player
        onDispose { player.stop(); textPlayerHolder[0] = null }
    }

    fun toggleTextReading() {
        if (isReadingText) {
            textPlayerHolder[0]?.stop()
            isReadingText = false
        } else {
            readingPageNum = currentPage
            val pg = viewModel.quranRepo.getPage(readingPageNum)
            val items = pg.ayahs.map { it.surahNumber to it.numberInSurah }
            readingAyahTotal = items.size
            readingAyahPos = 0
            val folder = mushafPrefs.getString("ayah_reciter", "Alafasy_128kbps") ?: "Alafasy_128kbps"
            textPlayerHolder[0]?.start(folder, items)
            isReadingText = true
        }
    }

    fun playFromAyah(ayah: com.example.data.model.Ayah) {
        readingPageNum = ayah.page
        val pg = viewModel.quranRepo.getPage(readingPageNum)
        val items = pg.ayahs.map { it.surahNumber to it.numberInSurah }
        val from = pg.ayahs.indexOfFirst { it.globalNumber == ayah.globalNumber }.coerceAtLeast(0)
        readingAyahTotal = items.size
        readingAyahPos = from + 1
        val folder = mushafPrefs.getString("ayah_reciter", "Alafasy_128kbps") ?: "Alafasy_128kbps"
        textPlayerHolder[0]?.start(folder, items, from)
        isReadingText = true
    }

    val pagerState = rememberPagerState(
        initialPage = currentPage - 1,
        pageCount = { 604 }
    )

    // Sync pager when page changes externally
    LaunchedEffect(currentPage) {
        if (pagerState.currentPage != currentPage - 1) {
            pagerState.scrollToPage(currentPage - 1)
        }
    }

    // Sync viewModel when user swipes pages
    LaunchedEffect(pagerState.currentPage) {
        viewModel.goToPage(pagerState.currentPage + 1)
        if (isReadingText && pagerState.currentPage + 1 != readingPageNum) {
            textPlayerHolder[0]?.stop()
            isReadingText = false
        }
    }

    Scaffold(
        topBar = {
            if (!pdfMode) TopAppBar(
                title = {
                    if (pdfMode) {
                        Text(
                            text = "المصحف الشريف",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    } else {
                    val pageData = viewModel.quranRepo.getPage(currentPage)
                    Column {
                        Text(
                            text = "سورة ${pageData.surahName}",
                            style = com.example.ui.screens.creamTitleStyle()
                        )
                        Text(
                            text = "الجزء ${com.example.data.quran.QuranRub.ar(pageData.juzNumber)} • الحزب ${com.example.data.quran.QuranRub.ar(com.example.data.quran.QuranRub.hizbAtPage(currentPage))} • صفحة ${com.example.data.quran.QuranRub.ar(currentPage)} من 604",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    }
                },
                actions = {
                    // Mushaf PDF Mode Toggle (المصحف المصوَّر)
                    IconButton(
                        onClick = { pdfMode = !pdfMode },
                        modifier = Modifier.testTag("mushaf_pdf_toggle")
                    ) {
                        Icon(
                            imageVector = if (pdfMode) Icons.Default.AutoStories else Icons.Default.PictureAsPdf,
                            contentDescription = if (pdfMode) "العودة للمصحف النصي" else "المصحف المصوَّر PDF",
                            tint = if (pdfMode) GoldAccent else EmeraldPrimary
                        )
                    }

                    if (!pdfMode) {
                    // Index (فهرس)
                    IconButton(
                        onClick = { showIndexDialog = true },
                        modifier = Modifier.testTag("quran_index_btn")
                    ) {
                        Icon(imageVector = Icons.Default.MenuBook, contentDescription = "فهرس السور والأجزاء", tint = MaterialTheme.colorScheme.primary)
                    }

                    // Search (بحث)
                    IconButton(
                        onClick = { showSearchDialog = true },
                        modifier = Modifier.testTag("quran_search_btn")
                    ) {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "بحث في القرآن", tint = MaterialTheme.colorScheme.primary)
                    }

                    // Quick Bookmark for current page
                    val currentPageBookmarked = bookmarks.any { it.pageNumber == currentPage }
                    IconButton(
                        onClick = {
                            val existing = bookmarks.firstOrNull { it.pageNumber == currentPage }
                            if (existing != null) {
                                viewModel.deleteBookmark(existing.id)
                                android.widget.Toast.makeText(context, "تم حذف العلامة المرجعية", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                val firstAyah = viewModel.quranRepo.getPage(currentPage).ayahs.firstOrNull()
                                if (firstAyah != null) {
                                    viewModel.addBookmark(firstAyah)
                                    android.widget.Toast.makeText(context, "تم حفظ العلامة لصفحة $currentPage", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("quran_quick_bookmark_btn")
                    ) {
                        Icon(
                            imageVector = if (currentPageBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (currentPageBookmarked) "إزالة العلامة المرجعية" else "حفظ علامة مرجعية",
                            tint = GoldAccent
                        )
                    }

                    // Brightness Control (الإضاءة)
                    IconButton(
                        onClick = { showBrightnessDialog = true },
                        modifier = Modifier.testTag("quran_brightness_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Brightness6,
                            contentDescription = "إضاءة القراءة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Reading Mode (ليلي / ورقي / نهاري)
                    IconButton(
                        onClick = {
                            val nextMode = when (readingMode) {
                                QuranReadingMode.LIGHT -> QuranReadingMode.SEPIA
                                QuranReadingMode.SEPIA -> QuranReadingMode.DARK
                                QuranReadingMode.DARK -> QuranReadingMode.LIGHT
                            }
                            viewModel.setQuranReadingMode(nextMode)
                        },
                        modifier = Modifier.testTag("reading_mode_btn")
                    ) {
                        Icon(
                            imageVector = when (readingMode) {
                                QuranReadingMode.LIGHT -> Icons.Default.WbSunny
                                QuranReadingMode.SEPIA -> Icons.Default.AutoStories
                                QuranReadingMode.DARK -> Icons.Default.DarkMode
                            },
                            contentDescription = "وضع القراءة",
                            tint = GoldAccent
                        )
                    }

                    // Zoom Controls
                    IconButton(onClick = { viewModel.changeQuranFontSize(2f) }) {
                        Icon(imageVector = Icons.Default.ZoomIn, contentDescription = "تكبير الخط")
                    }
                    IconButton(onClick = { viewModel.changeQuranFontSize(-2f) }) {
                        Icon(imageVector = Icons.Default.ZoomOut, contentDescription = "تصغير الخط")
                    }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
            if (showBrightnessDialog) {
                AlertDialog(
                    onDismissRequest = { showBrightnessDialog = false },
                    title = { Text("إضاءة شاشة القراءة", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (textBrightness < 0f) "تلقائي (إضاءة النظام)" else "${(textBrightness * 100).toInt()}٪",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = if (textBrightness < 0f) 0.5f else textBrightness,
                                onValueChange = { v ->
                                    textBrightness = v
                                    mushafPrefs.edit().putFloat("screen_brightness", v).apply()
                                },
                                valueRange = 0.05f..1.0f
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            textBrightness = -1f
                            mushafPrefs.edit().putFloat("screen_brightness", -1f).apply()
                            showBrightnessDialog = false
                        }) { Text("تلقائي") }
                    },
                    confirmButton = {
                        TextButton(onClick = { showBrightnessDialog = false }) { Text("تم") }
                    }
                )
            }
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_screen")
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(bottom = if (pdfMode) 0.dp else 70.dp)
        ) {
            if (pdfMode) {
                val dlStates by viewModel.surahDownloadStates.collectAsState()
                val jumpPage by viewModel.mushafJumpPage.collectAsState()
                LaunchedEffect(jumpPage) {
                    val p = jumpPage ?: return@LaunchedEffect
                    pdfMode = true
                    context.getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE)
                        .edit().putInt("last_page", p).apply()
                    viewModel.consumeMushafJump()
                }
                MushafPdfViewer(
                    manager = viewModel.mushafManager,
                    modifier = Modifier.fillMaxSize(),
                    onSwitchToText = { pdfMode = false },
                    onOpenTafsir = { pdfMode = false },
                    onDownloadSurah = { folder, surah -> viewModel.downloadSurahForAyahFolder(folder, surah) },
                    localSurahPath = { folder, surah ->
                        // بنقرا الحالة هنا عشان الشاشة تتحدّث أول ما التنزيل يخلص
                        dlStates.hashCode()
                        viewModel.downloadedSurahPath(folder, surah)
                    },
                    downloadProgress = { folder, surah ->
                        val id = viewModel.reciterIdForAyahFolder(folder)
                        (dlStates[id + "_" + surah] as? com.example.data.download.SurahDownloadStatus.Downloading)?.progress
                    },
                    jumpToPage = jumpPage,
                    initialAyahReciter = viewModel.khatmaReaderReciter(),
                    onPageChange = { viewModel.goToPage(it) }
                )
                // التفسير بقى في الشريط السفلي بتاع المصحف (شوف MushafPdfViewer)
            } else {
            // Horizontal Real Page Turning Book Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { pageIndex ->
                val pageData = viewModel.quranRepo.getPage(pageIndex + 1)
                QuranBookPageView(
                    page = pageData,
                    readingMode = readingMode,
                    fontSizeSp = fontSize,
                    onAyahClick = { ayah ->
                        highlightedAyah = ayah.globalNumber
                        viewModel.selectAyahForTafsir(ayah)
                    },
                    highlightAyahGlobal = highlightedAyah
                )
            }

            if (showDedication) {
                com.example.ui.components.DedicationSplash(
                    modifier = Modifier.fillMaxSize(),
                    onDone = { showDedication = false }
                )
            }

            // مربع أسود صغير فيه الكسر والحزب
            com.example.ui.components.RubBoundaryToast(
                page = currentPage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 150.dp)
            )

            // Bottom floating controls: quick jump badge + round index/listen buttons
            if (!pdfMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick Page Jump badge
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 6.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .clickable { showJumpPageDialog = true }
                        .testTag("jump_page_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ImportContacts, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "الصفحة $currentPage (اضغط للانتقال السريع)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        )
                    }
                }

                // Reading status chip while listening + the automatic-next switch
                if (isReadingText) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "يُقرأ الآن: آية $readingAyahPos من $readingAyahTotal",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = if (autoNext) GoldAccent else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    autoNext = !autoNext
                                    com.example.data.more.AutoNextPrefs.setOn(context, autoNext)
                                }
                                .testTag("auto_next_toggle")
                        ) {
                            Text(
                                text = if (autoNext) "تلقائي" else "تلقائي مقفول",
                                color = if (autoNext) EmeraldDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Circular floating buttons: index (green) + listen (gold)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        shadowElevation = 6.dp,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldAccent),
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .clickable { showIndexDialog = true }
                            .testTag("quran_index_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FormatListBulleted,
                                contentDescription = "فهرس السور والأجزاء",
                                tint = Color.White
                            )
                        }
                    }
                    Surface(
                        color = GoldAccent,
                        shape = CircleShape,
                        shadowElevation = 6.dp,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, EmeraldPrimary),
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .clickable { toggleTextReading() }
                            .testTag("quran_listen_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isReadingText) Icons.Default.Stop else Icons.Default.Headphones,
                                contentDescription = "استمع للصفحة بصوت القارئ",
                                tint = EmeraldDark
                            )
                        }
                    }
                }
            }
            }
            }
        }
    }

    // Tafsir Bottom Sheet
    if (selectedAyahForTafsir != null) {
        TafsirBottomSheet(
            ayah = selectedAyahForTafsir,
            onDismiss = { viewModel.selectAyahForTafsir(null) },
            onBookmark = { ayah ->
                viewModel.addBookmark(ayah)
            },
            onShareAyah = { ayah ->
                viewModel.selectAyahForTafsir(null)
                viewModel.setShareAyah(ayah)
            },
            onPlayFromHere = { ayah ->
                viewModel.selectAyahForTafsir(null)
                playFromAyah(ayah)
            }
        )
    }

    // Share Ayah Dialog
    if (shareAyahItem != null) {
        ShareAyahDialog(
            ayah = shareAyahItem,
            onDismiss = { viewModel.setShareAyah(null) }
        )
    }

    // Quran Index Dialog (Surahs, Juz, Bookmarks)
    if (showIndexDialog) {
        Dialog(onDismissRequest = { showIndexDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .testTag("quran_index_dialog"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "فهرس القرآن الكريم",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        IconButton(onClick = { showIndexDialog = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }

                    // Index Tabs
                    TabRow(
                        selectedTabIndex = selectedIndexTab,
                        containerColor = Color.Transparent,
                        contentColor = EmeraldPrimary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Tab(
                            selected = selectedIndexTab == 0,
                            onClick = { selectedIndexTab = 0 },
                            text = { Text("السور (114)") }
                        )
                        Tab(
                            selected = selectedIndexTab == 1,
                            onClick = { selectedIndexTab = 1 },
                            text = { Text("الأجزاء (30)") }
                        )
                        Tab(
                            selected = selectedIndexTab == 2,
                            onClick = { selectedIndexTab = 2 },
                            text = { Text("العلامات (${bookmarks.size})") }
                        )
                    }

                    // Content
                    when (selectedIndexTab) {
                        0 -> {
                            // Surahs List
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(QuranDataProvider.surahList) { surah ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewModel.goToSurah(surah.number)
                                                showIndexDialog = false
                                            },
                                        color = if (surah.number == viewModel.currentSurahNumber.value) EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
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
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(GoldAccent.copy(alpha = 0.2f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${surah.number}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = GoldAccent
                                                        )
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = "سورة ${surah.name}",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = "${surah.revelationType} • ${surah.versesCount} آية",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "ص ${surah.startPage}",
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
                        1 -> {
                            // Juz List
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(QuranDataProvider.juzList) { juz ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewModel.goToPage(juz.startPage)
                                                showIndexDialog = false
                                            },
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = juz.nameArabic,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = "يبدأ بسورة ${juz.startSurah}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "ص ${juz.startPage}",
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
                        2 -> {
                            // Bookmarks
                            if (bookmarks.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(imageVector = Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("لا توجد علامات مرجعية محفوظة بعد", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(bookmarks) { bookmark ->
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    viewModel.goToPage(bookmark.pageNumber)
                                                    showIndexDialog = false
                                                },
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(imageVector = Icons.Default.Bookmark, contentDescription = null, tint = GoldAccent)
                                                    Column {
                                                        Text(
                                                            text = "سورة ${bookmark.surahName} (الآية ${bookmark.ayahNumber})",
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                        )
                                                        Text(
                                                            text = "صفحة ${bookmark.pageNumber}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }

                                                IconButton(onClick = { viewModel.deleteBookmark(bookmark.id) }) {
                                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف العلامة", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Search Dialog
    if (showSearchDialog) {
        Dialog(onDismissRequest = { showSearchDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .testTag("quran_search_dialog"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "البحث في آيات القرآن الكريم",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        )
                        IconButton(onClick = { showSearchDialog = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        placeholder = { Text("اكتب كلمة أو آية للبحث...") },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("quran_search_input"),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    if (searchResults.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) "ابحث عن أي سورة أو كلمة في القرآن" else "لم يتم العثور على نتائج",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "تم العثور على ${searchResults.size} نتيجة:",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        )

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(searchResults) { resultAyah ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewModel.goToPage(resultAyah.page)
                                            showSearchDialog = false
                                        },
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "سورة ${resultAyah.surahName} • آية ${resultAyah.numberInSurah}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            )
                                            Text(
                                                text = "ص ${resultAyah.page}",
                                                style = MaterialTheme.typography.labelSmall.copy(color = GoldAccent)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "﴿ ${resultAyah.text} ﴾",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 22.sp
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
    }

    // Jump Page Slider Dialog
    if (showJumpPageDialog) {
        var sliderVal by remember { mutableStateOf(currentPage.toFloat()) }
        AlertDialog(
            onDismissRequest = { showJumpPageDialog = false },
            title = { Text("الانتقال إلى صفحة محددة", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "الصفحة: ${sliderVal.toInt()}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        valueRange = 1f..604f,
                        steps = 603,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.goToPage(sliderVal.toInt())
                        showJumpPageDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("انتقل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpPageDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
