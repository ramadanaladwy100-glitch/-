package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.hadithpdf.HadithPdfBuilder
import com.example.data.sahih.SahihLibrary
import com.example.data.more.ReadingPrefs
import com.example.ui.components.ReadingSizeBar
import com.example.ui.theme.EmeraldPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private val BOOKS = listOf(SahihLibrary.BOOK_BUKHARI, SahihLibrary.BOOK_MUSLIM, HadithPdfBuilder.BOOK_NAWAWI)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithPdfScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var building by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var open by remember { mutableStateOf<File?>(null) }
    var openTitle by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        counts = withContext(Dispatchers.IO) { BOOKS.associateWith { HadithPdfBuilder.entries(ctx, it).size } }
    }

    if (open != null) {
        androidx.activity.compose.BackHandler { open = null }
        HadithPdfReader(open!!, openTitle) { open = null }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("كتب الحديث (PDF)", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") } }
            )
        },
        modifier = Modifier.testTag("hadith_pdf_screen")
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Text(
                    "كتب PDF مولّدة داخل التطبيق من نصوص مجانية (مشروع hadith-api، مجال عام). تُنشأ على موبايلك مرة واحدة ثم تُقرأ دون إنترنت. لا تحتوي نسخًا من طبعات مطبوعة.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BOOKS.forEach { bookId ->
                val total = counts[bookId]
                item { Text(HadithPdfBuilder.bookTitle(bookId), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp)) }
                if (total == null) item { Text("...", fontSize = 12.sp) } else {
                    items(HadithPdfBuilder.parts(bookId, total), key = { it.fileName }) { part ->
                        val ready = remember(refresh, part) { HadithPdfBuilder.isReady(ctx, part) }
                        val label = if (bookId == HadithPdfBuilder.BOOK_NAWAWI) "الأربعون النووية (٤٢ حديثًا)" else "الجزء ${part.index + 1}: الأحاديث ${part.from + 1} - ${part.to}"
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("hadith_pdf_${part.fileName}")) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(label, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    if (building == part.fileName) {
                                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                                    }
                                }
                                if (building == part.fileName) {
                                    Text("${(progress * 100).toInt()}%", fontSize = 12.sp)
                                } else if (ready) {
                                    Button(onClick = { open = HadithPdfBuilder.file(ctx, part); openTitle = "${HadithPdfBuilder.bookTitle(bookId)} - $label" }) { Text("افتح") }
                                } else {
                                    OutlinedButton(enabled = building == null, onClick = {
                                        building = part.fileName; progress = 0f; error = null
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    val list = HadithPdfBuilder.entries(ctx, bookId)
                                                    HadithPdfBuilder.build(ctx, list, part) { progress = it }
                                                }
                                            } catch (e: Throwable) { error = "تعذر إنشاء الملف: ${e.message}" }
                                            building = null; refresh++
                                        }
                                    }) { Text("إنشاء") }
                                }
                            }
                        }
                    }
                }
            }
            if (error != null) item { Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithPdfReader(file: File, title: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { ReadingPrefs.load(ctx) }
    val zoom = ReadingPrefs.scale
    val mutex = remember { Mutex() }
    val holder = remember(file) {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        PdfRenderer(pfd) to pfd
    }
    DisposableEffect(file) { onDispose { try { holder.first.close(); holder.second.close() } catch (_: Exception) {} } }
    val count = holder.first.pageCount
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val density = LocalDensity.current
    // عرض الصفحة بيتبع حجم القراءة المختار، والنص بيكبر معاه
    val pageWidthDp = (screenWidthDp * zoom).dp
    val renderPx = with(density) { pageWidthDp.toPx() }.toInt().coerceAtMost(2200)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontSize = com.example.ui.screens.creamTitleSize(14.sp), maxLines = 1) },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") } },
                actions = {
                    IconButton(onClick = { ReadingPrefs.smaller(ctx) }, enabled = ReadingPrefs.canSmaller, modifier = Modifier.testTag("reading_size_down")) { Text("أ−", fontSize = 13.sp) }
                    IconButton(onClick = { ReadingPrefs.bigger(ctx) }, enabled = ReadingPrefs.canBigger, modifier = Modifier.testTag("reading_size_up")) { Text("أ+", fontSize = 16.sp) }
                }
            )
        },
        modifier = Modifier.testTag("hadith_pdf_reader")
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize().background(Color(0xFFE9F2EA)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            items(count) { idx ->
                val bmp by produceState<Bitmap?>(null, idx, renderPx) {
                    value = withContext(Dispatchers.IO) {
                        mutex.withLock {
                            try {
                                val p = holder.first.openPage(idx)
                                val b = Bitmap.createBitmap(renderPx, (p.height.toFloat() / p.width * renderPx).toInt(), Bitmap.Config.ARGB_8888)
                                b.eraseColor(android.graphics.Color.WHITE)
                                p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                p.close(); b
                            } catch (e: Exception) { null }
                        }
                    }
                }
                val b = bmp
                if (b != null) {
                    Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        Image(
                            b.asImageBitmap(),
                            contentDescription = "صفحة ${idx + 1}",
                            modifier = Modifier.width(pageWidthDp),
                            contentScale = androidx.compose.ui.layout.ContentScale.FillWidth
                        )
                    }
                } else Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
    }
}
