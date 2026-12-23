package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.library.BookLibrary
import com.example.data.library.LibraryBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val dir = remember { File(ctx.filesDir, "books").apply { mkdirs() } }
    var downloaded by remember {
        mutableStateOf(BookLibrary.BOOKS.filter { BookLibrary.fileFor(dir, it).exists() }.map { it.id }.toSet())
    }
    var progress by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var reading by remember { mutableStateOf<LibraryBook?>(null) }

    fun download(book: LibraryBook) {
        if (progress.containsKey(book.id)) return
        progress = progress + (book.id to 0f)
        scope.launch {
            val target = BookLibrary.fileFor(dir, book)
            val tmp = File(dir, book.id + ".part")
            try {
                withContext(Dispatchers.IO) {
                    val conn = (URL(book.pdfUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20000
                        readTimeout = 30000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Tarteeli/2.0 (Android)")
                    }
                    conn.connect()
                    val total = conn.contentLength.toLong()
                    conn.inputStream.use { input ->
                        tmp.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            var read = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                                read += n
                                if (total > 0) {
                                    progress = progress + (book.id to (read.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                    if (tmp.length() < 1000) throw IllegalStateException("empty download")
                    if (target.exists()) target.delete()
                    tmp.renameTo(target)
                }
                downloaded = downloaded + book.id
            } catch (e: Exception) {
                error = "تعذر تنزيل «${book.title}». اتأكد من الاتصال وحاول تاني."
                try { tmp.delete() } catch (_: Exception) {}
            } finally {
                progress = progress - book.id
            }
        }
    }

    val current = reading
    if (current != null) {
        androidx.activity.compose.BackHandler { reading = null }
        HadithPdfReader(BookLibrary.fileFor(dir, current), current.title) { reading = null }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("المكتبة", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = Modifier.testTag("library_screen")
    ) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp)
        ) {
            item {
                Text(
                    "كتب مجانية بمصادر موثّقة: إما في الملكية العامة أو متاحة مجانًا بموافقة حقوقها. تُنزَّل على تليفونك وقت ما تفتحها، ومفيش كتب جوّه التطبيق نفسه.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val err = error
            if (err != null) {
                item {
                    Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
            items(BookLibrary.BOOKS, key = { it.id }) { book ->
                val isDone = book.id in downloaded
                val prog = progress[book.id]
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("library_book_" + book.id)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(book.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(book.author, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(book.description, fontSize = 13.sp)
                        Text(
                            text = (book.sizeMb?.let { "الحجم ≈ $it ميجا • " } ?: "") + book.license,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                try {
                                    ctx.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(book.sourceUrl))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } catch (_: Exception) {}
                            }) { Text("المصدر", fontSize = 12.sp) }
                            Spacer(Modifier.weight(1f))
                            if (prog != null) {
                                Text("${(prog * 100).toInt()}٪", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                LinearProgressIndicator(progress = { prog }, modifier = Modifier.width(90.dp))
                            } else if (isDone) {
                                IconButton(onClick = {
                                    try { BookLibrary.fileFor(dir, book).delete() } catch (_: Exception) {}
                                    downloaded = downloaded - book.id
                                }) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Button(
                                    onClick = { reading = book },
                                    modifier = Modifier.testTag("library_read_" + book.id)
                                ) {
                                    Icon(Icons.Default.MenuBook, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("اقرأ")
                                }
                            } else {
                                Button(
                                    onClick = { download(book) },
                                    modifier = Modifier.testTag("library_download_" + book.id)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(book.sizeMb?.let { "تنزيل ($it ميجا)" } ?: "تنزيل")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
