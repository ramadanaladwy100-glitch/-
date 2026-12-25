package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.islamiclib.IslamicReader
import com.example.data.islamiclib.LibPage
import com.example.data.islamiclib.LibPrefs

/**
 * القارئ المشترك: نفس المكوّن بيستخدمه الكتاب من المكتبة وقصة النبي.
 * بيغطي تكبير الخط، الوضع الليلي، حفظ آخر موضع، المفضلة، البحث، وفهرس الفصول.
 */
sealed interface ReaderBlock {
    data class Para(val text: String) : ReaderBlock
    data class Verse(
        val text: String,
        val surahName: String,
        val ayah: Int,
        /** تمهيد زي «قال تعالى» بيتكتب فوق نص الآية جوه الإطار. */
        val label: String = ""
    ) : ReaderBlock
    data class Hadith(val text: String, val book: String, val number: Int, val grade: String) : ReaderBlock
}

/** صفحة في القارئ: عنوان + بلوكات (فقرة / آية في إطار / حديث بإسناده). */
data class ReaderPage(
    val index: Int,
    val title: String?,
    val plain: String,
    val blocks: List<ReaderBlock>
) {
    companion object {
        /** تحويل صفحات الكتب العادية (نص) لصفحات القارئ. */
        fun fromPlain(pages: List<LibPage>): List<ReaderPage> = pages.map {
            ReaderPage(it.index, it.title, it.body, listOf(ReaderBlock.Para(it.body)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookReaderScaffold(
    title: String,
    slug: String,
    pages: List<ReaderPage>,
    onBack: () -> Unit,
    loading: Boolean = false,
    emptyMessage: String = "النص مش متاح",
    footer: String? = null,
    infoTitle: String? = null,
    infoLines: List<String> = emptyList(),
    tagPrefix: String = "reader"
) {
    val ctx = LocalContext.current.applicationContext
    var page by remember(slug) { mutableStateOf(LibPrefs.lastPage(ctx, slug)) }
    var fontScale by remember { mutableStateOf(LibPrefs.fontScale(ctx)) }
    var night by remember { mutableStateOf(LibPrefs.night(ctx)) }
    var favorite by remember { mutableStateOf(LibPrefs.favorites(ctx).contains(slug)) }
    var showSearch by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showIndex by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(pages.size) {
        if (pages.isNotEmpty()) page = LibPrefs.lastPage(ctx, slug).coerceIn(0, pages.size - 1)
    }
    LaunchedEffect(page, pages.size) {
        if (pages.isNotEmpty()) LibPrefs.setLastPage(ctx, slug, page)
        scroll.scrollTo(0)
    }

    val bg = if (night) Color(0xFF12171F) else MaterialTheme.colorScheme.background
    val fg = if (night) Color(0xFFE8E2D4) else MaterialTheme.colorScheme.onBackground
    val gold = com.example.ui.theme.GoldAccent
    val titles = pages.mapNotNull { it.title }

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                title = { Text(title, fontSize = 16.sp, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع") }
                },
                actions = {
                    IconButton(onClick = {
                        LibPrefs.toggleFavorite(ctx, slug)
                        favorite = LibPrefs.favorites(ctx).contains(slug)
                    }, modifier = Modifier.testTag("reader_fav")) {
                        Icon(
                            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            "مفضلة",
                            tint = Color(0xFFE0574F)
                        )
                    }
                    IconButton(onClick = { showSearch = true }, modifier = Modifier.testTag("reader_search")) {
                        Icon(Icons.Default.Search, "بحث")
                    }
                    if (titles.size > 1) {
                        IconButton(onClick = { showIndex = true }, modifier = Modifier.testTag("reader_index")) {
                            Icon(Icons.Default.FormatListNumbered, "الفهرس")
                        }
                    }
                    IconButton(onClick = {
                        night = !night
                        LibPrefs.setNight(ctx, night)
                    }, modifier = Modifier.testTag("reader_night")) {
                        Icon(if (night) Icons.Default.LightMode else Icons.Default.DarkMode, "وضع ليلي")
                    }
                    if (infoTitle != null || infoLines.isNotEmpty()) {
                        IconButton(onClick = { showInfo = true }) { Icon(Icons.Default.Info, "المصدر") }
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = bg) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = fg.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("reader_bar_divider")
                    )
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            fontScale = (fontScale - 0.1f).also { LibPrefs.setFontScale(ctx, it) }
                        }) { Text("أ−", fontSize = 15.sp) }
                        Slider(
                            value = page.toFloat(),
                            onValueChange = { page = it.toInt().coerceIn(0, (pages.size - 1).coerceAtLeast(0)) },
                            valueRange = 0f..(pages.size - 1).coerceAtLeast(1).toFloat(),
                            modifier = Modifier.weight(1f).testTag("reader_slider")
                        )
                        TextButton(onClick = {
                            fontScale = (fontScale + 0.1f).also { LibPrefs.setFontScale(ctx, it) }
                        }) { Text("أ+", fontSize = 19.sp) }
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
                Text(emptyMessage, color = fg)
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
                Text(
                    it,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = (15 * fontScale).sp
                )
                Spacer(Modifier.height(8.dp))
            }
            Column(Modifier.fillMaxWidth().testTag("reader_text")) {
                p.blocks.forEach { block ->
                    when (block) {
                        is ReaderBlock.Para -> Text(
                            text = block.text,
                            color = fg,
                            fontSize = (17 * fontScale).sp,
                            lineHeight = (30 * fontScale).sp,
                            textAlign = TextAlign.Justify
                        )
                        is ReaderBlock.Verse -> VerseFrame(block, fontScale, night)
                        is ReaderBlock.Hadith -> HadithFrame(block, fontScale, night)
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            footer?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    it,
                    color = fg.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
            // محجوز تحت بمقدار شريط التحكم عشان آخر إطار ما يتخبّاش وراه
            Spacer(Modifier.height(56.dp))
        }
    }

    if (showSearch) {
        InBookSearch(pages = pages, onClose = { showSearch = false }, onPick = { showSearch = false; page = it })
    }
    if (showIndex) {
        ChapterIndex(pages = pages, current = page, onClose = { showIndex = false }, onPick = {
            showIndex = false
            page = it
        })
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("تمام") } },
            title = { Text(infoTitle ?: title) },
            text = {
                Column {
                    infoLines.filter { it.isNotBlank() }.forEach { Text(it, fontSize = 13.sp) }
                }
            }
        )
    }
}

/** آية في إطار مميز: النص في النص، وتحته اسم السورة ورقم الآية. */
@Composable
private fun VerseFrame(v: ReaderBlock.Verse, fontScale: Float, night: Boolean) {
    val gold = com.example.ui.theme.GoldAccent
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = gold.copy(alpha = if (night) 0.14f else 0.10f),
        modifier = Modifier.fillMaxWidth().border(1.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            if (v.label.isNotBlank()) {
                Text(
                    v.label,
                    color = gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                "﴿${v.text}﴾",
                color = if (night) Color(0xFFF3E7C8) else MaterialTheme.colorScheme.onSurface,
                fontSize = (18 * fontScale).sp,
                lineHeight = (34 * fontScale).sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (v.ayah > 0 && v.surahName.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                "${v.surahName}: ${v.ayah}",
                color = gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            }
        }
    }
}

/** حديث بمصدره ودرجته. */
@Composable
private fun HadithFrame(h: ReaderBlock.Hadith, fontScale: Float, night: Boolean) {
    val green = com.example.ui.theme.Brand.primary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = green.copy(alpha = if (night) 0.20f else 0.08f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                "«${h.text}»",
                color = if (night) Color(0xFFEDE6D6) else MaterialTheme.colorScheme.onSurface,
                fontSize = (16 * fontScale).sp,
                lineHeight = (29 * fontScale).sp,
                textAlign = TextAlign.Justify
            )
            Spacer(Modifier.height(6.dp))
            val src = buildString {
                append(h.book)
                if (h.number > 0) append(" · ${h.number}")
                if (h.grade.isNotBlank()) append(" · ${h.grade}")
            }
            if (src.isNotBlank()) {
                Text(src, color = green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** فهرس الفصول: اضغط على الفصل ينقلك له. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterIndex(pages: List<ReaderPage>, current: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("إغلاق") } },
        title = { Text("فهرس الفصول") },
        text = {
            LazyColumn(Modifier.heightIn(max = 460.dp).testTag("reader_index_list")) {
                items(pages) { p ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                if (p.index == current) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent
                            )
                            .clickable { onPick(p.index) }
                            .padding(vertical = 9.dp, horizontal = 4.dp)
                            .testTag("reader_index_${p.index}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${p.index + 1}.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(28.dp)
                        )
                        Text(p.title ?: "صفحة ${p.index + 1}", fontSize = 13.sp)
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InBookSearch(pages: List<ReaderPage>, onClose: () -> Unit, onPick: (Int) -> Unit) {
    var q by remember { mutableStateOf("") }
    val plain = remember(pages) { pages.map { LibPage(it.index, it.title, it.plain) } }
    val hits = remember(q, pages) { IslamicReader.search(plain, q) }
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
                            Text(
                                pages.getOrNull(h.page)?.title ?: "صفحة ${h.page + 1}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(h.snippet, fontSize = 13.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    )
}
