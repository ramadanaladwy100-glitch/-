package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ImportContacts
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.mushaf.MushafPdfManager
import com.example.data.mushaf.MushafState
import com.example.data.quran.QuranDataProvider
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val MUSHAF_PAGES = 604
private const val PREFS = "tarteeli_mushaf"
private const val KEY_LAST_PAGE = "last_page"
private const val KEY_BOOKMARKS = "page_bookmarks"
private const val KEY_PAGE_SCALE = "page_scale"

private fun surahNameForPage(page: Int): String {
    var name = "الفاتحة"
    for (s in QuranDataProvider.surahList) {
        if (s.startPage <= page) name = s.name else break
    }
    return name
}

private fun juzNumberForPage(page: Int): Int {
    var juz = 1
    for (j in QuranDataProvider.juzList) {
        if (j.startPage <= page) juz = j.number else break
    }
    return juz
}

@Composable
fun MushafPdfViewer(
    manager: MushafPdfManager,
    modifier: Modifier = Modifier
) {
    // مصحف المدينة النبوية (SVG من مجمع الملك فهد): تُنزَّل الصفحات عند الحاجة وتُحفظ
    Box(modifier = modifier.fillMaxSize()) {
        MushafPdfPager()
    }
}

@Composable
private fun MushafDownloadPrompt(
    progress: Float?,
    error: String?,
    resumedBytes: Long,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "المصحف الشريف",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "مصحف المدينة النبوية (حفص عن عاصم) كاملاً ٦٠٤ صفحات، من مصدر موثوق (إسلام ويب - وزارة الأوقاف والشؤون الإسلامية بقطر). يُنزَّل مرة واحدة (حوالي ٦٦ ميجا) ثم يعمل بدون إنترنت.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        if (progress != null) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(64.dp),
                color = EmeraldPrimary,
                trackColor = EmeraldPrimary.copy(alpha = 0.15f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "جارٍ تنزيل المصحف... ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onCancel) {
                Text("إيقاف مؤقت (يكمل لاحقاً من حيث توقف)", color = MaterialTheme.colorScheme.error)
            }
        } else {
            if (error != null) {
                Text(
                    text = "تعذر التنزيل: $error",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (resumedBytes > 0) {
                Text(
                    text = "تم تنزيل ${resumedBytes / (1024 * 1024)} ميجا من قبل، سيُستكمل من حيث توقف",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldAccent
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("mushaf_download_btn")
            ) {
                Text(if (error != null || resumedBytes > 0) "استكمال التنزيل" else "تنزيل المصحف الآن", color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MushafPdfPager() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val svgPages = remember { com.example.data.mushaf.MadinahSvgPages(context) }
    val pageCount = com.example.data.mushaf.MadinahSvgPages.PAGES

    val lastPage = remember { prefs.getInt(KEY_LAST_PAGE, 1).coerceIn(1, pageCount) }
    val pagerState = rememberPagerState(initialPage = lastPage - 1, pageCount = { pageCount })

    // تكبير أساسي محفوظ لصفحة المصحف حتى تظهر أكبر للقارئ
    var nightMode by remember { mutableStateOf(prefs.getBoolean("night_mode", false)) }
    var baseScale by remember { mutableStateOf(prefs.getFloat(KEY_PAGE_SCALE, 1f).coerceIn(0.6f, 1f)) }

    fun setBaseScale(v: Float) {
        baseScale = v.coerceIn(0.6f, 1f)
        prefs.edit().putFloat(KEY_PAGE_SCALE, baseScale).apply()
    }

    var uiVisible by remember { mutableStateOf(true) }
    var showIndexDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var selectedIndexTab by remember { mutableStateOf(0) }

    var bookmarks by remember {
        mutableStateOf(
            prefs.getStringSet(KEY_BOOKMARKS, emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.sorted() ?: emptyList()
        )
    }

    val scope = rememberCoroutineScope()

    // حفظ آخر صفحة مقروءة تلقائياً
    LaunchedEffect(pagerState.currentPage) {
        prefs.edit().putInt(KEY_LAST_PAGE, pagerState.currentPage + 1).apply()
    }

    fun toggleBookmark(page: Int) {
        bookmarks = if (page in bookmarks) bookmarks - page else (bookmarks + page).sorted()
        prefs.edit().putStringSet(KEY_BOOKMARKS, bookmarks.map { it.toString() }.toSet()).apply()
    }

    fun jumpToPage(page: Int) {
        val target = page.coerceIn(1, pageCount) - 1
        scope.launch { pagerState.scrollToPage(target) }
    }

    val currentPage = pagerState.currentPage + 1
    val isCurrentBookmarked = currentPage in bookmarks

    // ---- قراءة الصفحة بصوت القارئ (آية بآية) ----
    var isReading by remember { mutableStateOf(false) }
    var readingPaused by remember { mutableStateOf(false) }
    var readingAyah by remember { mutableStateOf(0) }
    var readingTotal by remember { mutableStateOf(0) }
    var readError by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var ayahReciter by remember { mutableStateOf(prefs.getString("ayah_reciter", "Alafasy_128kbps") ?: "Alafasy_128kbps") }
    var playingPage by remember { mutableStateOf(currentPage) }
    val playingPageState = rememberUpdatedState(playingPage)
    val currentPageState = rememberUpdatedState(currentPage)
    val reciterState = rememberUpdatedState(ayahReciter)
    val playerHolder = remember { arrayOfNulls<com.example.data.audio.PageAyahPlayer>(1) }

    var showAyahPicker by remember { mutableStateOf(false) }

    fun startReadingPage(page: Int, from: Int = 0) {
        playingPage = page
        val ayahs = com.example.data.quran.QuranSurahTextProvider.getPage(page).ayahs
        val items = ayahs.map { it.surahNumber to it.numberInSurah }
        readingTotal = items.size
        readingAyah = 0
        readError = false
        isReading = true
        readingPaused = false
        playerHolder[0]?.start(reciterState.value, items, from)
    }

    DisposableEffect(Unit) {
        val player = com.example.data.audio.PageAyahPlayer(
            onAyah = { readingAyah = it + 1 },
            onFinished = {
                val next = playingPageState.value + 1
                if (next <= pageCount) {
                    jumpToPage(next)
                    startReadingPage(next)
                } else {
                    isReading = false
                }
            },
            onError = { isReading = false; readError = true }
        )
        playerHolder[0] = player
        onDispose { player.stop(); playerHolder[0] = null }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1
        ) { pageIndex ->
            MushafPdfPage(
                svgPages = svgPages,
                pageIndex = pageIndex,
                baseScale = baseScale,
                nightMode = nightMode,
                onTap = { uiVisible = !uiVisible }
            )
        }

        // الشريط العلوي
        androidx.compose.animation.AnimatedVisibility(
            visible = uiVisible,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { nightMode = !nightMode; prefs.edit().putBoolean("night_mode", nightMode).apply() }) {
                            Icon(androidx.compose.material.icons.Icons.Default.DarkMode, "الوضع الليلي", tint = EmeraldPrimary)
                        }
                        IconButton(
                            onClick = { showIndexDialog = true },
                            modifier = Modifier.testTag("mushaf_index_btn")
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = "فهرس السور والأجزاء", tint = EmeraldPrimary)
                        }
                        IconButton(
                            onClick = { showBookmarksDialog = true },
                            modifier = Modifier.testTag("mushaf_bookmarks_btn")
                        ) {
                            BadgedBox(badge = {
                                if (bookmarks.isNotEmpty()) {
                                    Badge(containerColor = GoldAccent) { Text("${bookmarks.size}", color = Color(0xFF2B1D00)) }
                                }
                            }) {
                                Icon(Icons.Default.Bookmark, contentDescription = "العلامات", tint = EmeraldPrimary)
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "سورة ${surahNameForPage(currentPage)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        )
                        Text(
                            text = "الجزء ${juzNumberForPage(currentPage)} • صفحة $currentPage من $pageCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showJumpDialog = true },
                            modifier = Modifier.testTag("mushaf_jump_btn")
                        ) {
                            Icon(Icons.Default.ImportContacts, contentDescription = "انتقال إلى صفحة", tint = EmeraldPrimary)
                        }
                        IconButton(
                            onClick = { toggleBookmark(currentPage) },
                            modifier = Modifier.testTag("mushaf_bookmark_toggle")
                        ) {
                            Icon(
                                imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isCurrentBookmarked) "إزالة العلامة" else "حفظ علامة",
                                tint = if (isCurrentBookmarked) GoldAccent else EmeraldPrimary
                            )
                        }
                    }
                }
            }
        }

        // أزرار تكبير وتصغير الصفحة (محفوظة تلقائياً)
        if (uiVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = CircleShape,
                    shadowElevation = 4.dp
                ) {
                    IconButton(
                        onClick = { setBaseScale(baseScale + 0.1f) },
                        modifier = Modifier.testTag("mushaf_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "تكبير الصفحة", tint = EmeraldPrimary)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${(baseScale * 100).toInt()}٪",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = CircleShape,
                    shadowElevation = 4.dp
                ) {
                    IconButton(
                        onClick = { setBaseScale(baseScale - 0.1f) },
                        modifier = Modifier.testTag("mushaf_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "تصغير الصفحة", tint = EmeraldPrimary)
                    }
                }
            }
        }

        // قراءة الصفحة بصوت القارئ
        if (uiVisible) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 56.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (!isReading) startReadingPage(currentPage)
                        else if (readingPaused) { playerHolder[0]?.resume(); readingPaused = false }
                        else { playerHolder[0]?.pause(); readingPaused = true }
                    }) {
                        Icon(
                            if (isReading && !readingPaused) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "قراءة الصفحة بصوت القارئ",
                            tint = EmeraldPrimary
                        )
                    }
                    if (isReading) {
                        IconButton(onClick = { playerHolder[0]?.stop(); isReading = false; readingPaused = false }) {
                            Icon(Icons.Default.Stop, contentDescription = "إيقاف", tint = EmeraldPrimary)
                        }
                        Text("آية $readingAyah/$readingTotal", fontSize = 12.sp, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showAyahPicker = true }, modifier = Modifier.testTag("mushaf_pick_ayah_btn")) {
                        Text("ابدأ من آية", fontSize = 12.sp)
                    }
                    TextButton(onClick = { showReciterDialog = true }) {
                        Text(if (readError) "تعذر التشغيل، تأكد من النت" else com.example.data.audio.AyahReciters.nameOf(ayahReciter), fontSize = 12.sp)
                    }
                }
            }
        }

        if (showAyahPicker) {
            val pageAyahs = com.example.data.quran.QuranSurahTextProvider.getPage(currentPage).ayahs
            AlertDialog(
                onDismissRequest = { showAyahPicker = false },
                confirmButton = { TextButton(onClick = { showAyahPicker = false }) { Text("إغلاق") } },
                title = { Text("ابدأ التلاوة من آية (صفحة $currentPage)") },
                text = {
                    androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.testTag("ayah_picker_list")) {
                        items(pageAyahs.size) { i ->
                            val a = pageAyahs[i]
                            val preview = a.text.split(" ").take(6).joinToString(" ")
                            TextButton(
                                onClick = {
                                    showAyahPicker = false
                                    startReadingPage(currentPage, i)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${a.surahName} ${a.numberInSurah}: $preview ...", fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Start, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            )
        }

        if (showReciterDialog) {
            AlertDialog(
                onDismissRequest = { showReciterDialog = false },
                confirmButton = { TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") } },
                title = { Text("القارئ (آية بآية)") },
                text = {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(com.example.data.audio.AyahReciters.LIST.size) { i ->
                            val (folder, name) = com.example.data.audio.AyahReciters.LIST[i]
                            TextButton(onClick = {
                                ayahReciter = folder
                                prefs.edit().putString("ayah_reciter", folder).apply()
                                showReciterDialog = false
                                if (isReading) startReadingPage(currentPage)
                            }) { Text((if (folder == ayahReciter) "✓ " else "") + name) }
                        }
                    }
                }
            )
        }

        // رقم الصفحة أسفل الشاشة
        if (uiVisible) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Text(
                    text = "صفحة $currentPage من $pageCount",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }

    // فهرس السور والأجزاء
    if (showIndexDialog) {
        Dialog(onDismissRequest = { showIndexDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .testTag("mushaf_index_dialog"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "فهرس المصحف",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        )
                        IconButton(onClick = { showIndexDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }

                    TabRow(
                        selectedTabIndex = selectedIndexTab,
                        containerColor = Color.Transparent,
                        contentColor = EmeraldPrimary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Tab(selected = selectedIndexTab == 0, onClick = { selectedIndexTab = 0 }, text = { Text("السور (١١٤)") })
                        Tab(selected = selectedIndexTab == 1, onClick = { selectedIndexTab = 1 }, text = { Text("الأجزاء (٣٠)") })
                    }

                    when (selectedIndexTab) {
                        0 -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(QuranDataProvider.surahList) { surah ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            jumpToPage(surah.startPage)
                                            showIndexDialog = false
                                        },
                                    color = if (surah.name == surahNameForPage(currentPage)) EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(
                                                modifier = Modifier.size(32.dp).clip(CircleShape).background(GoldAccent.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${surah.number}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary))
                                            }
                                            Column {
                                                Text("سورة ${surah.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(surah.revelationType, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text("ص ${surah.startPage}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                                    }
                                }
                            }
                        }
                        else -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(QuranDataProvider.juzList) { juz ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            jumpToPage(juz.startPage)
                                            showIndexDialog = false
                                        },
                                    color = if (juz.number == juzNumberForPage(currentPage)) EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(
                                                modifier = Modifier.size(32.dp).clip(CircleShape).background(GoldAccent.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${juz.number}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary))
                                            }
                                            Column {
                                                Text(juz.nameArabic, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text("يبدأ بسورة ${juz.startSurah}", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text("ص ${juz.startPage}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // العلامات المرجعية
    if (showBookmarksDialog) {
        Dialog(onDismissRequest = { showBookmarksDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.7f)
                    .testTag("mushaf_bookmarks_dialog"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "العلامات المرجعية",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        )
                        IconButton(onClick = { showBookmarksDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (bookmarks.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "لا توجد علامات بعد. اضغط على أيقونة العلامة أعلى الشاشة لحفظ أي صفحة.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(bookmarks) { page ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            jumpToPage(page)
                                            showBookmarksDialog = false
                                        },
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = GoldAccent)
                                            Column {
                                                Text("صفحة $page", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(
                                                    "سورة ${surahNameForPage(page)} • الجزء ${juzNumberForPage(page)}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { toggleBookmark(page) }) {
                                            Icon(Icons.Default.Close, contentDescription = "حذف العلامة", tint = MaterialTheme.colorScheme.error)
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

    // الانتقال إلى صفحة
    if (showJumpDialog) {
        var jumpText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("الانتقال إلى صفحة", fontWeight = FontWeight.Bold, color = EmeraldPrimary) },
            text = {
                OutlinedTextField(
                    value = jumpText,
                    onValueChange = { input -> jumpText = input.filter { it.isDigit() }.take(3) },
                    label = { Text("رقم الصفحة (1 - $pageCount)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("mushaf_jump_field")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        jumpText.toIntOrNull()?.let { jumpToPage(it) }
                        showJumpDialog = false
                    }
                ) { Text("انتقال", color = EmeraldPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun MushafPdfPage(
    svgPages: com.example.data.mushaf.MadinahSvgPages,
    pageIndex: Int,
    baseScale: Float,
    nightMode: Boolean,
    onTap: () -> Unit
) {
    var attempt by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(initialValue = null, pageIndex, attempt) {
        failed = false
        value = withContext(Dispatchers.IO) { svgPages.render(pageIndex + 1, 1400) }
        if (value == null) failed = true
        // حمّل الصفحتين التاليتين مسبقًا ليكون التقليب سريعًا
        withContext(Dispatchers.IO) {
            for (n in pageIndex + 2..minOf(pageIndex + 3, com.example.data.mushaf.MadinahSvgPages.PAGES)) svgPages.ensure(n)
        }
    }

    var pinchScale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val scale = baseScale * pinchScale

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE9F2EA))
            .pointerInput(pageIndex) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (pinchScale > 1f) {
                            pinchScale = 1f
                            offset = Offset.Zero
                        } else {
                            pinchScale = 2.2f
                        }
                    }
                )
            }
            .then(
                if (pinchScale > 1f) {
                    Modifier.pointerInput(pageIndex) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            pinchScale = (pinchScale * zoom).coerceIn(1f, 4f)
                            offset += pan
                            if (pinchScale <= 1f) offset = Offset.Zero
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                colorFilter = if (nightMode) androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                    androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(
                        -1f,0f,0f,0f,255f, 0f,-1f,0f,0f,255f, 0f,0f,-1f,0f,255f, 0f,0f,0f,1f,0f
                    ))
                ) else null,
                contentDescription = "صفحة المصحف ${pageIndex + 1}",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
        } else if (failed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("تعذر تحميل الصفحة. تأكد من الإنترنت ثم أعد المحاولة.", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { attempt++ }) { Text("إعادة المحاولة") }
            }
        } else {
            CircularProgressIndicator(color = GoldAccent)
        }
    }
}
