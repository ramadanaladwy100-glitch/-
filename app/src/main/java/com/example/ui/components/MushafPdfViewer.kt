package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Bookmarks
import android.content.Intent
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ImportContacts
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.mushaf.MushafBookmarkStore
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
private const val KEY_PAGE_SCALE = "page_scale"

private fun surahNameForPage(page: Int): String {
    var name = "الفاتحة"
    for (s in QuranDataProvider.surahList) {
        if (s.startPage <= page) name = s.name else break
    }
    return name
}

private fun surahNumberForPage(page: Int): Int {
    var num = 1
    for (s in QuranDataProvider.surahList) {
        if (s.startPage <= page) num = s.number else break
    }
    return num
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
    modifier: Modifier = Modifier,
    onSwitchToText: (() -> Unit)? = null,
    /** فتح التفسير من الشريط السفلي (بيتنقل للمصحف النصي) */
    onOpenTafsir: (() -> Unit)? = null,
    /** تنزيل سورة كاملة بصوت القارئ المختار (نفس ملفات قسم القرآن) */
    onDownloadSurah: ((String, Int) -> Unit)? = null,
    /** مسار السورة المحمّلة على الجهاز، أو null لو مش محمّلة */
    localSurahPath: ((String, Int) -> String?)? = null,
    /** نسبة التنزيل الجارية، أو null */
    downloadProgress: ((String, Int) -> Float?)? = null,
    /** صفحة نفتحها فورًا (من الختمة مثلًا) */
    jumpToPage: Int? = null,
    initialAyahReciter: String? = null,
    /** بيتنادى كل ما الصفحة تتغير — الختمة بتستخدمه تتابع القراءة لوحدها */
    onPageChange: ((Int) -> Unit)? = null
) {
    // مسار العرض الأصلي من نسخة 255: SVG من مصحف المدينة، صفحة كاملة في المنتصف.
    Box(modifier = modifier.fillMaxSize()) {
        MushafPdfPager(
            pdfManager = manager,
            onSwitchToText = onSwitchToText,
            onOpenTafsir = onOpenTafsir,
            onDownloadSurah = onDownloadSurah,
            localSurahPath = localSurahPath,
            downloadProgress = downloadProgress,
            jumpToPage = jumpToPage,
            initialAyahReciter = initialAyahReciter,
            onPageChange = onPageChange
        )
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
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "مصحف المدينة النبوية (حفص عن عاصم) كاملاً 604 صفحات، من مصدر موثوق (إسلام ويب - وزارة الأوقاف والشؤون الإسلامية بقطر). يُنزَّل مرة واحدة (حوالي 66 ميجا) ثم يعمل بدون إنترنت.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        if (progress != null) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(64.dp),
                color = MaterialTheme.colorScheme.primary,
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
private fun MushafPdfPager(
    pdfManager: com.example.data.mushaf.MushafPdfManager,
    onSwitchToText: (() -> Unit)? = null,
    onOpenTafsir: (() -> Unit)? = null,
    onDownloadSurah: ((String, Int) -> Unit)? = null,
    localSurahPath: ((String, Int) -> String?)? = null,
    downloadProgress: ((String, Int) -> Float?)? = null,
    jumpToPage: Int? = null,
    initialAyahReciter: String? = null,
    onPageChange: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val pdfState by pdfManager.state.collectAsState()
    // نسخة واحدة بس: مصحف المدينة. لو كان على الجهاز ملف النسخة القديمة (الأميري) بيتشال هنا.
    remember {
        try {
            java.io.File(context.filesDir, "mushaf_amiri.pdf").delete()
            java.io.File(context.filesDir, "mushaf_amiri.pdf.part").delete()
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove("mushaf_edition").remove("amiri_last_page").apply()
        } catch (_: Exception) {}
    }
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val svgPages = remember { com.example.data.mushaf.MadinahSvgPages(context) }
    val pageCount = com.example.data.mushaf.MadinahSvgPages.PAGES

    val lastPage = remember { prefs.getInt(KEY_LAST_PAGE, 1).coerceIn(1, pageCount) }
    val pagerState = rememberPagerState(initialPage = lastPage - 1, pageCount = { pageCount })

    // الختمة بتتابع القراءة لوحدها: كل صفحة بتوصل لها بتبلّغ بره
    LaunchedEffect(pagerState.currentPage) {
        onPageChange?.invoke(pagerState.currentPage + 1)
    }

    // لو جاي من الختمة بطلب صفحة معينة، نروح لها
    LaunchedEffect(jumpToPage) {
        val p = jumpToPage ?: return@LaunchedEffect
        if (p in 1..pageCount) {
            pagerState.scrollToPage(p - 1)
            prefs.edit().putInt(KEY_LAST_PAGE, p).apply()
        }
    }

    // تكبير أساسي محفوظ لصفحة المصحف حتى تظهر أكبر للقارئ
    var nightMode by remember {
        mutableStateOf(
            prefs.getBoolean(
                "night_mode",
                context.getSharedPreferences("tarteeli_app", android.content.Context.MODE_PRIVATE).getBoolean("dark_mode", false)
            )
        )
    }
    var baseScale by remember { mutableStateOf(prefs.getFloat(KEY_PAGE_SCALE, 1f).coerceIn(0.6f, 1f)) }

    fun setBaseScale(v: Float) {
        baseScale = v.coerceIn(0.6f, 1f)
        prefs.edit().putFloat(KEY_PAGE_SCALE, baseScale).apply()
    }

    var uiVisible by remember { mutableStateOf(true) }
    // الشريط السفلي ما يغطيش آخر سطور الصفحة: بنقيس ارتفاع الشريطين
    // وبنحجز مساحتهم من مساحة الصفحة، فالصفحة بتتحجم في النص بدل ما تتغطى.
    var topBarPx by remember { mutableStateOf(0) }
    var bottomBarPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val topInset by animateDpAsState(
        targetValue = if (uiVisible) with(density) { topBarPx.toDp() } else 0.dp,
        animationSpec = tween(180),
        label = "mushafTopInset"
    )
    val bottomInset by animateDpAsState(
        targetValue = if (uiVisible) with(density) { bottomBarPx.toDp() } else 0.dp,
        animationSpec = tween(180),
        label = "mushafBottomInset"
    )
    // أول ما يفتح المصحف ومفيش ملف كامل: بنوريه نزّل كام والباقي يكمّل بزر واحد
    var showDownloadPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val start = pdfManager.state.value
        if (start !is MushafState.Ready) {
            val partial = when (start) {
                is MushafState.NotDownloaded -> start.partialBytes
                is MushafState.Failed -> start.partialBytes
                is MushafState.Downloading -> start.downloadedBytes
                else -> 0L
            }
            if (partial > 0 || !prefs.getBoolean("download_prompt_seen", false)) {
                showDownloadPrompt = true
                prefs.edit().putBoolean("download_prompt_seen", true).apply()
            }
        }
    }
    var showIndexDialog by remember { mutableStateOf(false) }
    var showRubIndex by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var selectedIndexTab by remember { mutableStateOf(0) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showBrightnessDialog by remember { mutableStateOf(false) }
    var showMoreDialog by remember { mutableStateOf(false) }
    var brightness by remember { mutableStateOf(prefs.getFloat("screen_brightness", -1f)) }
    DisposableEffect(Unit) {
        val act = context.findActivity()
        onDispose {
            try {
                act?.window?.let { w -> val lp = w.attributes; lp.screenBrightness = -1f; w.attributes = lp }
            } catch (_: Exception) {}
        }
    }
    LaunchedEffect(brightness) {
        val act = context.findActivity()
        try {
            act?.window?.let { w -> val lp = w.attributes; lp.screenBrightness = brightness; w.attributes = lp }
        } catch (_: Exception) {}
    }

    val bookmarkStore = remember(prefs) { MushafBookmarkStore(prefs) }
    val savedPages = remember(bookmarkStore) { bookmarkStore.savedPages() }
    var bookmarkPage by remember(bookmarkStore) { mutableStateOf(savedPages.singleOrNull()) }
    var legacyBookmarkPages by remember(bookmarkStore) {
        mutableStateOf(if (savedPages.size > 1) savedPages else emptyList())
    }

    val scope = rememberCoroutineScope()

    // حفظ آخر صفحة مقروءة تلقائياً
    LaunchedEffect(pagerState.currentPage) {
        prefs.edit().putInt(KEY_LAST_PAGE, pagerState.currentPage + 1).apply()
    }

    fun saveBookmark(page: Int?) {
        bookmarkStore.save(page)
        bookmarkPage = page
        legacyBookmarkPages = emptyList()
    }

    fun jumpToPage(page: Int) {
        val target = page.coerceIn(1, pageCount) - 1
        scope.launch { pagerState.scrollToPage(target) }
    }

    val currentPage = pagerState.currentPage + 1
    val isCurrentBookmarked = currentPage == bookmarkPage

    // ---- قراءة الصفحة بصوت القارئ (آية بآية) ----
    var isReading by remember { mutableStateOf(false) }
    // التشغيل التلقائي: شغّال افتراضيًا، والدوس على الشارة بيقفله ويفضل محفوظ
    var autoNext by remember { mutableStateOf(com.example.data.more.AutoNextPrefs.on(context)) }
    var readingPaused by remember { mutableStateOf(false) }
    var readingAyah by remember { mutableStateOf(0) }
    var readingTotal by remember { mutableStateOf(0) }
    var readError by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var ayahReciter by remember { mutableStateOf(initialAyahReciter ?: prefs.getString("ayah_reciter", "Alafasy_128kbps") ?: "Alafasy_128kbps") }
    var playingPage by remember { mutableStateOf(currentPage) }
    val playingPageState = rememberUpdatedState(playingPage)
    val currentPageState = rememberUpdatedState(currentPage)
    val reciterState = rememberUpdatedState(ayahReciter)
    val savedAudioState = rememberUpdatedState(localSurahPath)
    var localAudioError by remember { mutableStateOf<String?>(null) }
    val reciterIdByFolder = remember { com.example.data.audio.AyahReciters.FROM_APP_ID.entries.associate { (id, folder) -> folder to id } }
    val playerHolder = remember { arrayOfNulls<com.example.data.audio.PageAyahPlayer>(1) }

    // ---- تشغيل السورة المحمّلة كاملة من الجهاز (بدون نت) ----
    var localPlaying by remember { mutableStateOf(false) }
    var localPreparing by remember { mutableStateOf(false) }
    var localAyah by remember { mutableStateOf<Int?>(null) }
    var localInForeground by remember { mutableStateOf(false) }
    var localTitle by remember { mutableStateOf("") }
    val localPlayer = remember { arrayOfNulls<android.media.MediaPlayer>(1) }
    fun stopLocal() {
        try { localPlayer[0]?.stop() } catch (_: Exception) {}
        try { localPlayer[0]?.release() } catch (_: Exception) {}
        localPlayer[0] = null
        localPlaying = false
        localPreparing = false
        localAyah = null
        if (localInForeground) {
            localInForeground = false
            com.example.data.audio.PlaybackService.stop(context)
        }
    }
    /** إيقاف مؤقت/تشغيل من إشعار الخلفية */
    fun toggleLocal() {
        val mp = localPlayer[0] ?: return
        try {
            if (mp.isPlaying) mp.pause() else mp.start()
            localPlaying = mp.isPlaying
            com.example.data.audio.PlaybackService.update(
                context,
                localTitle,
                "استماع من الجهاز بدون نت",
                localPlaying
            )
        } catch (_: Exception) {
        }
    }
    /** Play the original recording from disk; do not guess or fall back to the network. */
    fun playLocal(path: String, surahNumber: Int, ayahNumber: Int? = null) {
        try { com.example.data.audio.AppAudioManager.current?.stop() } catch (_: Exception) {}
        playerHolder[0]?.stop()
        isReading = false
        stopLocal()
        val folder = reciterState.value
        val file = File(path)
        localAudioError = null
        localAyah = ayahNumber
        fun unavailable() {
            stopLocal()
            localAudioError = "مش متاح نحدد بداية الآية في التسجيل المحمّل ده. تقدر تشغّل السورة من أولها بدون نت."
        }
        try {
            val mp = android.media.MediaPlayer()
            localPlayer[0] = mp
            localPreparing = true
            fun begin(player: android.media.MediaPlayer) {
                if (localPlayer[0] !== player || !localPreparing) return
                try {
                    player.start()
                    localPreparing = false
                    localPlaying = true
                    val name = QuranDataProvider.surahList.firstOrNull { it.number == surahNumber }?.name.orEmpty()
                    localTitle = "سورة $name"
                    localInForeground = true
                    com.example.data.audio.PlaybackService.start(
                        context = context, title = localTitle, subtitle = "استماع من الجهاز بدون نت", playing = true,
                        toggle = { toggleLocal() }, stop = { stopLocal() }
                    )
                } catch (_: Exception) {
                    stopLocal()
                    localAudioError = "تعذّر تشغيل ملف السورة المحمّل."
                }
            }
            mp.setAudioAttributes(android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA).build())
            mp.setDataSource(path)
            mp.setOnCompletionListener { if (localPlayer[0] === it) stopLocal() }
            mp.setOnErrorListener { player, _, _ ->
                if (localPlayer[0] === player) {
                    stopLocal()
                    localAudioError = "تعذّر تشغيل ملف السورة المحمّل."
                }
                true
            }
            mp.setOnSeekCompleteListener { begin(it) }
            mp.setOnPreparedListener { player ->
                if (localPlayer[0] !== player) return@setOnPreparedListener
                if (ayahNumber == null) {
                    begin(player)
                } else {
                    val start = runCatching {
                        val id = reciterIdByFolder[folder] ?: return@runCatching null
                        com.example.data.audio.OfflineAyahTimings.get(context)
                            .startMs(id, surahNumber, ayahNumber, file.length(), player.duration)
                    }.getOrNull()
                    if (start == null) unavailable()
                    else if (start == 0) begin(player)
                    else try {
                        if (android.os.Build.VERSION.SDK_INT >= 26) player.seekTo(start.toLong(), android.media.MediaPlayer.SEEK_CLOSEST)
                        else player.seekTo(start)
                    } catch (_: Exception) { unavailable() }
                }
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            stopLocal()
            localAudioError = "تعذّر تشغيل ملف السورة المحمّل."
        }
    }
    DisposableEffect(Unit) { onDispose { stopLocal() } }

    var showAyahPicker by remember { mutableStateOf(false) }
    fun startReadingPage(page: Int, from: Int = 0, exactAyah: Boolean = false) {
        val ayahs = com.example.data.quran.QuranSurahTextProvider.getPage(page).ayahs
        val selected = ayahs.getOrNull(from)
        if (exactAyah && selected != null) {
            val local = savedAudioState.value?.invoke(reciterState.value, selected.surahNumber)
            if (local != null) {
                playLocal(local, selected.surahNumber, selected.numberInSurah)
                return
            }
        }
        // التلاوة آية بآية هي اللي تشتغل لوحدها
        try { com.example.data.audio.AppAudioManager.current?.stop() } catch (_: Exception) {}
        stopLocal()
        playingPage = page
        val items = ayahs.map { it.surahNumber to it.numberInSurah }
        readingTotal = items.size
        readingAyah = 0
        readError = false
        readingPaused = false
        playerHolder[0]?.start(reciterState.value, items, from)
        // الحالة بعد التشغيل زي المصحف النصي: لو المشغّل رجّع خطأ فورًا، onError بيمسحها؛
        // ولو الصوت اتأخر، الشارة بتظهر مع الدوسة على طول
        isReading = true
    }

    DisposableEffect(Unit) {
        val player = com.example.data.audio.PageAyahPlayer(
            onAyah = { readingAyah = it + 1 },
            onFinished = {
                // الصفحة خلصت: لو التشغيل التلقائي مفتوح، اللي بعدها تبدأ لوحدها
                if (com.example.data.more.AutoNextPrefs.on(context)) {
                    val next = playingPageState.value + 1
                    if (next <= pageCount) {
                        jumpToPage(next)
                        startReadingPage(next)
                    } else {
                        isReading = false
                    }
                } else {
                    isReading = false
                }
            },
            onError = { isReading = false; readError = true },
            context = context,
            subtitle = "سورة ${surahNameForPage(currentPageState.value)} — صفحة ${currentPageState.value}"
        )
        playerHolder[0] = player
        onDispose { player.stop(); playerHolder[0] = null }
    }

    if (showDownloadPrompt && pdfState !is MushafState.Ready) {
        AlertDialog(
            onDismissRequest = { showDownloadPrompt = false },
            title = { Text("نزّل المصحف كامل؟", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("صفحات المصحف بتيجي من النت صفحة صفحة. نزّله كامل مرة واحدة (حوالي ٦٦ ميجا) وتقدر تحفظ الملف أو تفتحه بقارئ PDF من غير إنترنت.")
                    when (val st = pdfState) {
                        is MushafState.Downloading -> {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "نزّلت ${mb(st.downloadedBytes)} من ${mb(st.totalBytes)} ميجا (${(st.progress * 100).toInt()}%)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is MushafState.Failed -> {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "التنزيل وقف عند ${mb(st.partialBytes)} من ${mb(st.totalBytes)} ميجا — ${st.message}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        is MushafState.NotDownloaded -> if (st.partialBytes > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "نزّلت ${mb(st.partialBytes)} من ${mb(st.totalBytes)} ميجا، والباقي بيكمّل من نفس المكان.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        else -> {}
                    }
                }
            },
            confirmButton = {
                if (pdfState is MushafState.Downloading) {
                    TextButton(onClick = { pdfManager.cancelDownload() }) { Text("إيقاف مؤقت") }
                } else {
                    val partial = when (val st = pdfState) {
                        is MushafState.NotDownloaded -> st.partialBytes
                        is MushafState.Failed -> st.partialBytes
                        else -> 0L
                    }
                    TextButton(
                        onClick = { pdfManager.download() },
                        modifier = Modifier.testTag("mushaf_prompt_download")
                    ) { Text(if (partial > 0) "كمّل التنزيل" else "نزّل المصحف كامل", fontWeight = FontWeight.Bold) }
                }
            },
            dismissButton = { TextButton(onClick = { showDownloadPrompt = false }) { Text("بعدين") } }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(top = topInset, bottom = bottomInset),
            beyondViewportPageCount = 1
        ) { pageIndex ->
            Box(Modifier.fillMaxSize()) {
                MushafPdfPage(
                    svgPages = svgPages,
                    pageIndex = pageIndex,
                    baseScale = baseScale,
                    nightMode = nightMode,
                    onTap = { uiVisible = !uiVisible }
                )
                if (bookmarkPage == pageIndex + 1) {
                    MushafBookmarkRibbon(
                        visible = true,
                        modifier = Modifier.align(Alignment.TopStart).padding(top = 54.dp, start = 6.dp)
                    )
                }
            }
        }

        // مربع أسود صغير فيه الكسر والحزب، بيظهر ثانية عند بداية ربع أو حزب أو جزء.
        // والشريط ظاهر بيتحط فوقه عشان يبان كامل بدل ما يطلع وراه.
        com.example.ui.components.RubBoundaryToast(
            page = currentPage,
            modifier = Modifier.align(Alignment.BottomCenter).padding(
                bottom = if (uiVisible) bottomInset + 12.dp else 120.dp
            )
        )

        // الشريط العلوي: سورة، جزء، صفحة فقط
        androidx.compose.animation.AnimatedVisibility(
            visible = uiVisible,
            modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { topBarPx = it.height }
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سورة ${surahNameForPage(currentPage)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "الجزء ${com.example.data.quran.QuranRub.ar(juzNumberForPage(currentPage))} • الحزب ${com.example.data.quran.QuranRub.ar(com.example.data.quran.QuranRub.hizbAtPage(currentPage))} • صفحة ${com.example.data.quran.QuranRub.ar(currentPage)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("mushaf_header_page")
                    )
                }
            }
        }

        // القائمة السفلية (تظهر بلمسة على الصفحة)
        if (uiVisible) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .onSizeChanged { bottomBarPx = it.height }
                    .testTag("mushaf_bottom_menu")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).navigationBarsPadding()) {
                    // شريط الاستماع
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                if (localInForeground) toggleLocal()
                                else if (localPreparing) stopLocal()
                                else if (!isReading) startReadingPage(currentPage)
                                else if (readingPaused) { playerHolder[0]?.resume(); readingPaused = false }
                                else { playerHolder[0]?.pause(); readingPaused = true }
                            }, modifier = Modifier.testTag("mushaf_listen_btn")) {
                                Icon(
                                    if (localPlaying || (isReading && !readingPaused)) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "استمع للصفحة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (isReading) {
                                IconButton(onClick = { playerHolder[0]?.stop(); isReading = false; readingPaused = false }) {
                                    Icon(Icons.Default.Stop, contentDescription = "إيقاف", tint = MaterialTheme.colorScheme.primary)
                                }
                                Text("آية $readingAyah/$readingTotal", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                // شارة «تلقائي»: وقت التشغيل بس، والدوس عليها بيقلب الحفظ
                                Surface(
                                    color = if (autoNext) GoldAccent else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            autoNext = !autoNext
                                            com.example.data.more.AutoNextPrefs.setOn(context, autoNext)
                                        }
                                        .testTag("mushaf_auto_next_toggle")
                                ) {
                                    Text(
                                        text = if (autoNext) "تلقائي" else "تلقائي مقفول",
                                        color = if (autoNext) com.example.ui.theme.EmeraldDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Text("استماع", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.weight(1f)
                        ) {
                            TextButton(onClick = { showAyahPicker = true }, modifier = Modifier.testTag("mushaf_pick_ayah_btn")) {
                                Text("ابدأ من آية", fontSize = 12.sp, maxLines = 1)
                            }
                            TextButton(onClick = { showReciterDialog = true }) {
                                Text(
                                    text = if (readError) "تعذر التشغيل" else com.example.data.audio.AyahReciters.nameOf(ayahReciter),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // السورة كاملة: تنزيل مرة واحدة، وبعد كده تشتغل من الجهاز بدون نت
                            val surahNo = surahNumberForPage(currentPage)
                            val savedPath = localSurahPath?.invoke(ayahReciter, surahNo)
                            val dlProgress = downloadProgress?.invoke(ayahReciter, surahNo)
                            when {
                                localInForeground || localPreparing || savedPath != null -> IconButton(
                                    onClick = {
                                        if (localInForeground || localPreparing) stopLocal()
                                        else savedPath?.let { playLocal(it, surahNo) }
                                    },
                                    modifier = Modifier.testTag("mushaf_play_downloaded")
                                ) {
                                    Icon(
                                        if (localInForeground || localPreparing) Icons.Default.Stop else Icons.Default.PlayCircle,
                                        contentDescription = if (localInForeground || localPreparing) "إيقاف تشغيل السورة المحمّلة" else "تشغيل السورة المحمّلة من أولها بدون نت",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                dlProgress != null -> Text(
                                    text = "${(dlProgress * 100).toInt()}%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp).testTag("mushaf_download_progress")
                                )
                                onDownloadSurah != null -> IconButton(
                                    onClick = { onDownloadSurah(ayahReciter, surahNo) },
                                    modifier = Modifier.testTag("mushaf_download_surah")
                                ) {
                                    Icon(
                                        Icons.Default.Download,
                                        contentDescription = "حمّل السورة للاستماع بدون نت",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    if (localInForeground || localPreparing) {
                        val ayah = localAyah
                        Text(
                            text = if (localPreparing) "جارٍ تجهيز التسجيل المحمّل…"
                                else if (ayah != null) "تشغيل من الآية $ayah بدون نت"
                                else "تشغيل السورة المحمّلة بدون نت",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 5.dp).testTag("mushaf_local_audio_status")
                        )
                    }
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                    val openTafsir = onOpenTafsir
                    val baseCells = listOf(
                        Triple("بحث", Icons.Default.Search) { showSearchDialog = true },
                        Triple(if (isCurrentBookmarked) "إزالة العلامة" else "إضافة علامة", if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder) { saveBookmark(if (isCurrentBookmarked) null else currentPage) },
                        Triple("الانتقال للعلامة", Icons.Default.Bookmarks) { showBookmarksDialog = true },
                        Triple("السطوع", Icons.Default.BrightnessMedium) { showBrightnessDialog = true },
                        Triple(if (nightMode) "نهاري" else "ليلي", if (nightMode) Icons.Default.WbSunny else Icons.Default.DarkMode) {
                            nightMode = !nightMode
                            prefs.edit().putBoolean("night_mode", nightMode).apply()
                        },
                        Triple("الفهرس", Icons.Default.FormatListBulleted) { selectedIndexTab = 0; showIndexDialog = true },
                        Triple("الأجزاء", Icons.Default.PieChart) { selectedIndexTab = 1; showIndexDialog = true },
                        Triple("فهرس الأرباع", Icons.Default.TableRows) { showRubIndex = true },
                        Triple("الصفحات", Icons.Default.Description) { showJumpDialog = true },
                        Triple("مشاركة", Icons.Default.Share) {
                            try {
                                val ayahs = com.example.data.quran.QuranSurahTextProvider.getPage(currentPage).ayahs
                                val body = "سورة ${surahNameForPage(currentPage)} - صفحة $currentPage\n\n" +
                                    ayahs.joinToString(" ") { it.text } + "\n\n(من تطبيق ترتيلي)"
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, body)
                                }
                                context.startActivity(Intent.createChooser(send, "مشاركة الصفحة"))
                            } catch (_: Exception) {}
                        },
                        Triple("المزيد", Icons.Default.MoreHoriz) { showMoreDialog = true }
                    )
                    // التفسير أول عنصر في الشريط السفلي (زي 315)
                    val cells = if (openTafsir != null)
                        listOf(Triple("التفسير", Icons.Default.AutoStories) { openTafsir() }) + baseCells
                    else baseCells
                    cells.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { (label, icon, action) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { action() }
                                        .padding(vertical = 8.dp)
                                        .testTag("mushaf_menu_" + label),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        localAudioError?.let { message ->
            AlertDialog(
                onDismissRequest = { localAudioError = null },
                title = { Text("التشغيل بدون نت") },
                text = { Text(message, modifier = Modifier.testTag("mushaf_local_audio_error")) },
                confirmButton = { TextButton(onClick = { localAudioError = null }) { Text("تمام") } }
            )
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
                                    startReadingPage(currentPage, i, exactAyah = true)
                                },
                                modifier = Modifier.fillMaxWidth().testTag("mushaf_ayah_${a.surahNumber}_${a.numberInSurah}")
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
    }

    // فهرس الأجزاء والأحزاب وأرباعها
    if (showRubIndex) {
        com.example.ui.screens.MushafIndexScreen(
            currentPage = currentPage,
            onJump = { p ->
                showRubIndex = false
                jumpToPage(p)
            },
            onClose = { showRubIndex = false }
        )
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                        Tab(selected = selectedIndexTab == 0, onClick = { selectedIndexTab = 0 }, text = { Text("السور (114)") })
                        Tab(selected = selectedIndexTab == 1, onClick = { selectedIndexTab = 1 }, text = { Text("الأجزاء (30)") })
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
                                                Text("${surah.number}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                                            }
                                            Column {
                                                Text("سورة ${surah.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(surah.revelationType, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text("ص ${surah.startPage}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
                                                Text("${juz.number}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                                            }
                                            Column {
                                                Text(juz.nameArabic, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text("يبدأ بسورة ${juz.startSurah}", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text("ص ${juz.startPage}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Old bookmarks are choices for migration, not active bookmarks.
    if (showBookmarksDialog) {
        val choosingLegacyBookmark = legacyBookmarkPages.isNotEmpty()
        val pages = if (choosingLegacyBookmark) legacyBookmarkPages else listOfNotNull(bookmarkPage)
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
                            text = if (choosingLegacyBookmark) "اختار علامة واحدة" else "العلامة المرجعية",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        )
                        IconButton(onClick = { showBookmarksDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (choosingLegacyBookmark) {
                        Text("عندك أكتر من علامة من النسخة القديمة. اختار الصفحة اللي عايز تحتفظ بعلامتها.",
                            style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (pages.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "لا توجد علامة بعد. اضغط «إضافة علامة» لحفظ الصفحة الحالية.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(pages) { page ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (choosingLegacyBookmark) saveBookmark(page)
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
                                        if (!choosingLegacyBookmark) {
                                            IconButton(onClick = { saveBookmark(null) }) {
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
    }

    // البحث في نص القرآن
    if (showSearchDialog) {
        var query by remember { mutableStateOf("") }
        var results by remember { mutableStateOf<List<com.example.data.model.Ayah>>(emptyList()) }
        var corpus by remember { mutableStateOf<List<Pair<com.example.data.model.Ayah, String>>?>(null) }
        LaunchedEffect(query) {
            val q = com.example.data.assistant.KnowledgeIndex.normalize(query.trim())
            if (q.length < 2) {
                results = emptyList()
            } else {
                kotlinx.coroutines.delay(250)
                results = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    val data = corpus ?: runCatching {
                        (1..114).flatMap { sn ->
                            com.example.data.quran.QuranSurahTextProvider.getAyahsForSurah(sn)
                                .map { it to com.example.data.assistant.KnowledgeIndex.normalize(it.cleanText) }
                        }
                    }.getOrElse { emptyList() }
                    corpus = data
                    data.asSequence().filter { it.second.contains(q) }.map { it.first }.take(60).toList()
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            confirmButton = { TextButton(onClick = { showSearchDialog = false }) { Text("إغلاق") } },
            title = { Text("بحث في القرآن", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
            text = {
                Column {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("اكتب كلمة أو آية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mushaf_search_field")
                    )
                    androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.heightIn(max = 380.dp).testTag("mushaf_search_results")) {
                        items(results.size) { i ->
                            val a = results[i]
                            TextButton(
                                onClick = { showSearchDialog = false; jumpToPage(a.page) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${a.surahName} ${a.numberInSurah} (ص ${a.page}): ${a.text}", fontSize = 13.sp, maxLines = 2, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        )
    }

    // السطوع
    if (showBrightnessDialog) {
        AlertDialog(
            onDismissRequest = { showBrightnessDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    prefs.edit().putFloat("screen_brightness", brightness).apply()
                    showBrightnessDialog = false
                }) { Text("تم") }
            },
            dismissButton = {
                TextButton(onClick = {
                    brightness = -1f
                    prefs.edit().putFloat("screen_brightness", -1f).apply()
                    showBrightnessDialog = false
                }) { Text("افتراضي") }
            },
            title = { Text("سطوع الشاشة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
            text = {
                Slider(
                    value = if (brightness < 0f) 0.5f else brightness,
                    onValueChange = { brightness = it.coerceIn(0.05f, 1f) },
                    valueRange = 0.05f..1f,
                    modifier = Modifier.testTag("mushaf_brightness_slider")
                )
            }
        )
    }

    // المزيد: الوضع الليلي وحجم الصفحة
    if (showMoreDialog) {
        AlertDialog(
            onDismissRequest = { showMoreDialog = false },
            confirmButton = { TextButton(onClick = { showMoreDialog = false }) { Text("إغلاق") } },
            title = { Text("المزيد", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (val st = pdfState) {
                        is com.example.data.mushaf.MushafState.NotDownloaded -> Column(Modifier.fillMaxWidth()) {
                            val partial = st.partialBytes
                            val total = if (st.totalBytes > 0) st.totalBytes else DEFAULT_PDF_BYTES
                            Text(
                                if (partial > 0) "نزّلت ${mb(partial)} من ${mb(total)} ميجا" else "المصحف كامل ${mb(total)} ميجا — لسه مش منزّل",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (partial > 0) {
                                LinearProgressIndicator(
                                    progress = { (partial.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                            }
                            TextButton(
                                onClick = { pdfManager.download() },
                                modifier = Modifier.fillMaxWidth().testTag("mushaf_pdf_download")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (partial > 0) "كمّل التنزيل من ${mb(partial)} ميجا" else "تنزيل المصحف كامل PDF (${mb(total)} ميجا)",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        is com.example.data.mushaf.MushafState.Downloading -> Column(Modifier.fillMaxWidth()) {
                            Text(
                                "جارٍ تنزيل المصحف: ${mb(st.downloadedBytes)} من ${mb(st.totalBytes)} ميجا (${(st.progress * 100).toInt()}%)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                            TextButton(onClick = { pdfManager.cancelDownload() }) { Text("إيقاف مؤقت", color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                        }
                        is com.example.data.mushaf.MushafState.Ready -> Column(Modifier.fillMaxWidth()) {
                            Text("نسخة PDF جاهزة على الجهاز (63 ميجا)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val msg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            try { "اتحفظ في " + pdfManager.saveToDownloads() }
                                            catch (e: Exception) { "مقدرتش أحفظ الملف: ${e.message}" }
                                        }
                                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("mushaf_pdf_save")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ نسخة PDF في التنزيلات", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = {
                                    try {
                                        val uri = pdfManager.shareUri()
                                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(android.content.Intent.createChooser(send, "مشاركة المصحف"))
                                    } catch (e: Exception) {
                                        android.widget.Toast.makeText(context, "مقدرتش أشارك الملف", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("mushaf_pdf_share")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة ملف المصحف", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        is com.example.data.mushaf.MushafState.Failed -> Column(Modifier.fillMaxWidth()) {
                            Text(
                                "التنزيل وقف عند ${mb(st.partialBytes)} من ${mb(st.totalBytes)} ميجا",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(st.message, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(
                                onClick = { pdfManager.download() },
                                modifier = Modifier.fillMaxWidth().testTag("mushaf_pdf_retry")
                            ) { Text("كمّل التنزيل من مكانه", color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                        }
                    }
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("حجم الصفحة ${(baseScale * 100).toInt()}٪")
                        Row {
                            IconButton(onClick = { setBaseScale(baseScale - 0.1f) }, modifier = Modifier.testTag("mushaf_zoom_out")) {
                                Icon(Icons.Default.ZoomOut, contentDescription = "تصغير الصفحة", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { setBaseScale(baseScale + 0.1f) }, modifier = Modifier.testTag("mushaf_zoom_in")) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "تكبير الصفحة", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (onSwitchToText != null) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                        TextButton(
                            onClick = { showMoreDialog = false; onSwitchToText() },
                            modifier = Modifier.fillMaxWidth().testTag("mushaf_text_mode_btn")
                        ) {
                            Icon(Icons.Default.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text("المصحف النصي", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        )
    }

    // الانتقال إلى صفحة
    if (showJumpDialog) {
        var jumpText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("الانتقال إلى صفحة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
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
                ) { Text("انتقال", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

private fun Context.findActivity(): android.app.Activity? {
    var c: Context = this
    while (c is android.content.ContextWrapper) {
        if (c is android.app.Activity) return c
        c = c.baseContext
    }
    return null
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
            .testTag("mushaf_page")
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

/** حجم ملف المصحف الكامل على الخادم (66,264,063 بايت) — بنستخدمه للعرض قبل أول اتصال. */
private const val DEFAULT_PDF_BYTES = 66_264_063L

/** حجم بالميجا للعرض للمستخدم. */
private fun mb(bytes: Long): String {
    if (bytes <= 0) return "0"
    val value = bytes / 1_048_576.0
    return if (value >= 10) String.format(java.util.Locale.US, "%.0f", value) else String.format(java.util.Locale.US, "%.1f", value)
}
