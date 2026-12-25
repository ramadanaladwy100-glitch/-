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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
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
    var favorites by remember { mutableStateOf(LibPrefs.favorites(ctx)) }
    var open by remember { mutableStateOf<IslamicBook?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val shown = books.filter { b ->
        (category == null || b.category == category) &&
            (!favOnly || favorites.contains(b.slug)) &&
            (query.isBlank() || b.name.contains(query.trim(), true) || b.author.contains(query.trim(), true))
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
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع") }
                }
            )
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).testTag("islamic_library")) {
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
                    if (favOnly) "المفضلة ✓" else "المفضلة",
                    favOnly
                ) { favOnly = !favOnly }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(12.dp, 4.dp, 12.dp, 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).testTag("lib_grid")
            ) {
                items(shown, key = { it.slug }) { b ->
                    BookCard(
                        book = b,
                        favorite = favorites.contains(b.slug),
                        downloaded = LibPrefs.downloaded(ctx, b),
                        lastPage = LibPrefs.lastPage(ctx, b.slug),
                        onOpen = {
                            if (!b.available) {
                                message = "«${b.name}» غير متاح: حقوقه محفوظة ومفيش نسخة نصية مسموح بإعادة نشرها."
                                scope.launch { snack.showSnackbar(message!!) }
                            } else open = b
                        },
                        onFavorite = {
                            LibPrefs.toggleFavorite(ctx, b.slug)
                            favorites = LibPrefs.favorites(ctx)
                        },
                        onDownload = {
                            scope.launch {
                                val ok = downloadBook(ctx, b)
                                message = if (ok) "اتحمّل «${b.name}»" else "فشل تحميل «${b.name}» — اتأكد من الإنترنت"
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
    lastPage: Int,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onDownload: () -> Unit
) {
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
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(book.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, lineHeight = 18.sp)
                Text(book.author, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(book.category.title, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onFavorite, modifier = Modifier.size(28.dp).testTag("lib_fav_${book.slug}")) {
                        Icon(
                            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            "مفضلة", tint = Color(0xFFE0574F), modifier = Modifier.size(18.dp)
                        )
                    }
                }
                when {
                    !book.available -> Unit
                    book.needsDownload && !downloaded -> Button(
                        onClick = onDownload,
                        modifier = Modifier.fillMaxWidth().height(34.dp).testTag("lib_dl_${book.slug}"),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحميل (${(book.gzBytes / 1024 / 1024).coerceAtLeast(1)} م.ب)", fontSize = 12.sp)
                    }
                    else -> Text(
                        if (lastPage > 0) "كمّل من صفحة ${lastPage + 1}" else "اقرأ",
                        fontSize = 11.sp,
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

/** قارئ الكتاب: صفحات، تكبير الخط، وضع ليلي، آخر صفحة، وبحث جوه الكتاب. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicBookReader(book: IslamicBook, onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    var pages by remember(book.slug) { mutableStateOf<List<LibPage>>(emptyList()) }
    var loading by remember(book.slug) { mutableStateOf(true) }
    LaunchedEffect(book.slug) {
        loading = true
        pages = withContext(Dispatchers.IO) { IslamicReader.pages(ctx, book) }
        loading = false
    }
    var page by remember { mutableStateOf(LibPrefs.lastPage(ctx, book.slug).coerceIn(0, (pages.size - 1).coerceAtLeast(0))) }
    var fontScale by remember { mutableStateOf(LibPrefs.fontScale(ctx)) }
    var night by remember { mutableStateOf(LibPrefs.night(ctx)) }
    var favorite by remember { mutableStateOf(LibPrefs.favorites(ctx).contains(book.slug)) }
    var showSearch by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    // نسترجع آخر صفحة بعد ما الصفحات تتحمّل، وبعدها بس نبدأ نحفظ
    LaunchedEffect(pages.size) {
        if (pages.isNotEmpty()) {
            page = LibPrefs.lastPage(ctx, book.slug).coerceIn(0, pages.size - 1)
        }
    }
    LaunchedEffect(page, pages.size) {
        if (pages.isNotEmpty()) LibPrefs.setLastPage(ctx, book.slug, page)
        scroll.scrollTo(0)
    }

    val bg = if (night) Color(0xFF12171F) else MaterialTheme.colorScheme.background
    val fg = if (night) Color(0xFFE8E2D4) else MaterialTheme.colorScheme.onBackground

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                title = { Text(book.name, fontSize = 16.sp, maxLines = 1) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = {
                        LibPrefs.toggleFavorite(ctx, book.slug)
                        favorite = LibPrefs.favorites(ctx).contains(book.slug)
                    }, modifier = Modifier.testTag("reader_fav")) {
                        Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "مفضلة", tint = Color(0xFFE0574F))
                    }
                    IconButton(onClick = { showSearch = true }, modifier = Modifier.testTag("reader_search")) {
                        Icon(Icons.Default.Search, "بحث جوه الكتاب")
                    }
                    IconButton(onClick = {
                        night = !night
                        LibPrefs.setNight(ctx, night)
                    }, modifier = Modifier.testTag("reader_night")) {
                        Icon(if (night) Icons.Default.LightMode else Icons.Default.DarkMode, "وضع ليلي")
                    }
                    IconButton(onClick = { showInfo = true }) { Icon(Icons.Default.Info, "مصدر الكتاب") }
                }
            )
        },
        bottomBar = {
            Surface(color = bg) {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { fontScale = (fontScale - 0.1f).also { LibPrefs.setFontScale(ctx, it) } }) { Text("أ−", fontSize = 15.sp) }
                        Slider(
                            value = page.toFloat(),
                            onValueChange = { page = it.toInt().coerceIn(0, (pages.size - 1).coerceAtLeast(0)) },
                            valueRange = 0f..(pages.size - 1).coerceAtLeast(1).toFloat(),
                            modifier = Modifier.weight(1f).testTag("reader_slider")
                        )
                        TextButton(onClick = { fontScale = (fontScale + 0.1f).also { LibPrefs.setFontScale(ctx, it) } }) { Text("أ+", fontSize = 19.sp) }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { page = (page - 1).coerceAtLeast(0) },
                            enabled = page > 0,
                            modifier = Modifier.testTag("reader_prev")
                        ) { Text("السابق") }
                        Text("صفحة ${page + 1} من ${pages.size}", fontSize = 12.sp, color = fg.copy(alpha = 0.7f))
                        TextButton(
                            onClick = { page = (page + 1).coerceAtMost((pages.size - 1).coerceAtLeast(0)) },
                            enabled = page < pages.size - 1,
                            modifier = Modifier.testTag("reader_next")
                        ) { Text("التالي") }
                    }
                }
            }
        }
    ) { inner ->
        if (loading) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        if (pages.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text("النص مش متاح — نزّل الكتاب الأول", color = fg)
            }
            return@Scaffold
        }
        val p = pages[page.coerceIn(0, pages.size - 1)]
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(scroll)
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .testTag("reader_body")
        ) {
            p.title?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = (14 * fontScale).sp)
                Spacer(Modifier.height(6.dp))
            }
            Text(
                text = p.body,
                color = fg,
                fontSize = (17 * fontScale).sp,
                lineHeight = (30 * fontScale).sp,
                textAlign = TextAlign.Justify,
                modifier = Modifier.testTag("reader_text")
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "المصدر: ${book.source}\n${book.license}",
                color = fg.copy(alpha = 0.55f),
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSearch) {
        InBookSearch(pages = pages, onClose = { showSearch = false }, onPick = { showSearch = false; page = it })
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("تمام") } },
            title = { Text(book.name) },
            text = {
                Column {
                    Text("المؤلف: ${book.author}", fontSize = 13.sp)
                    if (book.edition.isNotBlank()) Text("النسخة: ${book.edition}", fontSize = 13.sp)
                    Text("المصدر: ${book.source}", fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("أساس الترخيص: ${book.license}", fontSize = 12.sp)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InBookSearch(pages: List<LibPage>, onClose: () -> Unit, onPick: (Int) -> Unit) {
    var q by remember { mutableStateOf("") }
    val hits = remember(q) { IslamicReader.search(pages, q) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("إغلاق") } },
        title = { Text("بحث جوه الكتاب") },
        text = {
            Column(Modifier.heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    singleLine = true,
                    placeholder = { Text("اكتب كلمة") },
                    modifier = Modifier.fillMaxWidth().testTag("reader_search_field")
                )
                Spacer(Modifier.height(8.dp))
                if (q.length >= 2 && hits.isEmpty()) Text("مفيش نتائج", fontSize = 13.sp)
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(hits) { h ->
                        Column(
                            Modifier.fillMaxWidth().clickable { onPick(h.page) }.padding(vertical = 6.dp)
                        ) {
                            Text("صفحة ${h.page + 1}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            Text(h.snippet, fontSize = 13.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    )
}
