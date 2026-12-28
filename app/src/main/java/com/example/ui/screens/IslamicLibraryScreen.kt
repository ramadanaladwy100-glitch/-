package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.islamiclib.IslamicBook
import com.example.data.islamiclib.IslamicLibrary
import com.example.data.islamiclib.IslamicReader
import com.example.data.islamiclib.LibCategory
import com.example.data.islamiclib.LibPage
import com.example.data.islamiclib.LibPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

private const val LIB_BASE = "https://raw.githubusercontent.com/ramadanaladwy100-glitch/tarteeli-downloads/main/library/"

/** «المكتبة الإسلامية»: ٤ تصنيفات، أغلفة، بحث بالاسم والمؤلف، مفضلة، وقراءة جوه التطبيق. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicLibraryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val books = remember { IslamicLibrary.load(ctx) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<LibCategory?>(null) }
    var favOnly by remember { mutableStateOf(false) }
    var offlineOnly by remember { mutableStateOf(false) }
    var favorites by remember { mutableStateOf(LibPrefs.favorites(ctx)) }
    var downloadedTick by remember { mutableIntStateOf(0) }
    var downloadingSlug by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<IslamicBook?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val shown = remember(books, query, category, favOnly, offlineOnly, favorites, downloadedTick) {
        books.filter { b ->
            val isLocal = b.bundled || LibPrefs.downloaded(ctx, b)
            (category == null || b.category == category) &&
                (!favOnly || favorites.contains(b.slug)) &&
                (!offlineOnly || isLocal) &&
                (query.isBlank() || b.name.contains(query.trim(), true) || b.author.contains(query.trim(), true))
        }
    }

    val current = open
    if (current != null) {
        IslamicBookReader(book = current, onBack = { open = null })
    } else {
    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = { Text("المكتبة الإسلامية", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") }
                }
            )
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).testTag("islamic_library")) {
            SectionHeaderBanner(
                title = "المكتبة الإسلامية",
                subtitle = "كتب مصنفة بمصدرها وترخيصها — مع علامة واضحة لما يعمل بدون إنترنت",
                image = R.drawable.header_library,
                testTag = "lib_header"
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("lib_search"),
                placeholder = { Text("ابحث باسم الكتاب أو المؤلف") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .horizontalScrollCompat(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LibChip("الكل", category == null) { category = null }
                LibCategory.entries.forEach { c -> LibChip(c.title, category == c) { category = c } }
                LibChip(
                    if (offlineOnly) "بدون إنترنت ✓" else "بدون إنترنت",
                    offlineOnly
                ) { offlineOnly = !offlineOnly }
                LibChip(
                    if (favOnly) "المفضلة ✓" else "المفضلة",
                    favOnly
                ) { favOnly = !favOnly }
            }
            if (shown.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (offlineOnly) Icons.Default.CloudOff else Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = when (category) {
                                LibCategory.FIQH -> "كتب الفقه الكاملة غير مضمنة في هذا الدليل بعد. يمكنك تصفح قسم «الفقه الميسر (عمدة الفقه)» وقسم «زاد المسلم» لأحكام الطهارة والصلاة والجنائز بدون إنترنت."
                                LibCategory.AQIDAH -> "لا توجد كتب مصنفة تحت العقيدة في الحزمة الحالية بعد. يمكنك البحث عن كتب التزكية والتفسير والحديث المتاحة بدون إنترنت."
                                else -> "لا توجد كتب مطابقة للبحث أو التصفية الحالية."
                            },
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(12.dp, 4.dp, 12.dp, 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).testTag("lib_grid")
                ) {
                    items(shown, key = { "${it.slug}_$downloadedTick" }) { b ->
                        val isDownloaded = LibPrefs.downloaded(ctx, b)
                        BookCard(
                            book = b,
                            favorite = favorites.contains(b.slug),
                            downloaded = isDownloaded,
                            isDownloading = downloadingSlug == b.slug,
                            lastPage = LibPrefs.lastPage(ctx, b.slug),
                            onOpen = {
                                if (!b.available) {
                                    message = "«${b.name}» غير متاح: حقوقه محفوظة ولا توجد نسخة نصية مسموح بإعادة نشرها."
                                    scope.launch { snack.showSnackbar(message!!) }
                                } else open = b
                            },
                            onFavorite = {
                                LibPrefs.toggleFavorite(ctx, b.slug)
                                favorites = LibPrefs.favorites(ctx)
                            },
                            onDownload = {
                                if (downloadingSlug != null) return@BookCard
                                downloadingSlug = b.slug
                                scope.launch {
                                    val ok = downloadBook(ctx, b)
                                    downloadingSlug = null
                                    if (ok) downloadedTick++
                                    message = if (ok) "تم تحميل «${b.name}» للعمل بدون إنترنت" else "فشل تحميل «${b.name}» — تأكد من الاتصال بالإنترنت"
                                    snack.showSnackbar(message!!)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun LibChip(label: String, active: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, fontSize = 13.sp) },
        modifier = Modifier.testTag("lib_chip_$label")
    )
}

@Composable
private fun Modifier.horizontalScrollCompat(): Modifier =
    this.horizontalScroll(rememberScrollState())

@Composable
private fun BookCard(
    book: IslamicBook,
    favorite: Boolean,
    downloaded: Boolean,
    isDownloading: Boolean,
    lastPage: Int,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onDownload: () -> Unit
) {
    val isOfflineReady = book.bundled || downloaded
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpen() }.testTag("lib_book_${book.slug}"),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Box {
                Image(
                    painter = androidx.compose.ui.res.painterResource(IslamicLibrary.coverOf(book.slug)),
                    contentDescription = book.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(16.dp, 16.dp, 0.dp, 0.dp))
                )
                if (favorite) {
                    Icon(
                        Icons.Default.Favorite, "في المفضلة", tint = Color(0xFFE0574F),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(20.dp)
                    )
                }
                if (!book.available) {
                    Box(
                        Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                            .background(Color(0xCC000000)).padding(6.dp)
                    ) {
                        Text("غير متاح", color = Color(0xFFFFD9A0), fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                } else {
                    Surface(
                        color = if (isOfflineReady) Color(0xD90E5A3D) else Color(0xD93E2D0F),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isOfflineReady) Icons.Default.OfflinePin else Icons.Default.Wifi,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when {
                                    book.bundled -> "مدمج أوفلاين"
                                    downloaded -> "محمّل أوفلاين"
                                    else -> "يحتاج إنترنت"
                                },
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(book.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, lineHeight = 18.sp)
                Text(book.author, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(book.category.title, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    IconButton(onClick = onFavorite, modifier = Modifier.size(48.dp).testTag("lib_fav_${book.slug}")) {
                        Icon(
                            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            "إضافة للمفضلة", tint = Color(0xFFE0574F), modifier = Modifier.size(20.dp)
                        )
                    }
                }
                when {
                    !book.available -> Unit
                    book.needsDownload && !downloaded -> Button(
                        onClick = onDownload,
                        enabled = !isDownloading,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("lib_dl_${book.slug}"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("جارٍ التحميل...", fontSize = 11.sp)
                        } else {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تحميل (${(book.gzBytes / 1024 / 1024).coerceAtLeast(1)} م.ب)", fontSize = 11.sp)
                        }
                    }
                    else -> Text(
                        if (lastPage > 0) "استكمال من صفحة ${lastPage + 1}" else "اقرأ الآن",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** تحميل كتاب كبير: من نفس المستودع اللي بينزل منه الـAPK، وبنفك الضغط ونحفظ النص. */
private suspend fun downloadBook(ctx: android.content.Context, book: IslamicBook): Boolean = withContext(Dispatchers.IO) {
    try {
        val url = URL(LIB_BASE + book.slug + ".txt.gz")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 20000
        conn.readTimeout = 60000
        val text = GZIPInputStream(conn.inputStream).bufferedReader().use { it.readText() }
        if (text.length < 1000) return@withContext false
        LibPrefs.saveDownloaded(ctx, book, text)
        true
    } catch (_: Throwable) {
        false
    }
}

/**
 * قارئ الكتاب: بيستخدم القارئ المشترك (نفس مكوّن قصص الأنبياء) —
 * تكبير خط، وضع ليلي، آخر صفحة، مفضلة، بحث، وفهرس.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicBookReader(book: IslamicBook, onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    var pages by remember(book.slug) { mutableStateOf<List<ReaderPage>>(emptyList()) }
    var loading by remember(book.slug) { mutableStateOf(true) }
    LaunchedEffect(book.slug) {
        loading = true
        pages = withContext(Dispatchers.IO) {
            ReaderPage.fromPlain(IslamicReader.pages(ctx, book))
        }
        loading = false
    }
    BookReaderScaffold(
        title = book.name,
        slug = book.slug,
        pages = pages,
        onBack = onBack,
        loading = loading,
        emptyMessage = "النص مش متاح — نزّل الكتاب الأول",
        footer = "المصدر: ${book.source}\n${book.license}",
        infoTitle = book.name,
        infoLines = listOf(
            "المؤلف: ${book.author}",
            if (book.edition.isNotBlank()) "النسخة: ${book.edition}" else "",
            "المصدر: ${book.source}",
            "أساس الترخيص: ${book.license}"
        )
    )
}
