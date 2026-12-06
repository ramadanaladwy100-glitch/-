package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.sahih.SahihLibrary
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.rsp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * شاشة تصفح الصحيحين (صحيح البخاري وصحيح مسلم) كاملين دون إنترنت:
 * فهرس الأبواب، أحاديث كل باب، وبحث في متن الأحاديث.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SahihBookScreen(
    bookId: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var book by remember { mutableStateOf<SahihLibrary.Book?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var selectedChapter by remember { mutableStateOf<SahihLibrary.Chapter?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SahihLibrary.Hadith>?>(null) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(bookId) {
        try {
            book = SahihLibrary.load(context.applicationContext, bookId)
        } catch (e: Exception) {
            loadError = e.message
        }
    }

    // بحث متأخر قليلاً حتى لا يثقل الكتابة
    LaunchedEffect(searchQuery, book) {
        val b = book ?: return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = null
            searching = false
            return@LaunchedEffect
        }
        searching = true
        kotlinx.coroutines.delay(350)
        searchResults = SahihLibrary.search(context.applicationContext, b, q)
        searching = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = {
                            when {
                                searchResults != null || searchQuery.isNotBlank() -> {
                                    searchQuery = ""
                                    searchResults = null
                                }
                                selectedChapter != null -> selectedChapter = null
                                else -> onDismiss()
                            }
                        }) {
                            Icon(
                                imageVector = if (selectedChapter == null && searchResults == null) Icons.Default.Close else Icons.Default.ArrowBack,
                                contentDescription = "رجوع"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = book?.title ?: if (bookId == SahihLibrary.BOOK_BUKHARI) "صحيح البخاري" else "صحيح مسلم",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            book?.let {
                                Text(
                                    text = "${it.hadiths.size} حديثاً • ${it.chapters.size} باباً • يعمل دون إنترنت",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("sahih_book_screen")
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // حقل البحث
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث في ${book?.title ?: "الكتاب"}...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("sahih_search_field"),
                    shape = RoundedCornerShape(14.dp)
                )

                ReadingSizeBar(modifier = Modifier.padding(horizontal = 14.dp))

                when {
                    book == null && loadError == null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("جارٍ فتح الكتاب لأول مرة...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    loadError != null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("تعذر فتح الكتاب: $loadError", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    searchResults != null -> {
                        val results = searchResults!!
                        if (searching && results.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else if (results.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("لا نتائج مطابقة", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                item {
                                    Text(
                                        "نتائج البحث (${results.size}${if (results.size >= 200) "+" else ""})",
                                        style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    )
                                }
                                items(results, key = { it.number }) { hadith ->
                                    SahihHadithCard(book = book!!, hadith = hadith)
                                }
                            }
                        }
                    }
                    selectedChapter == null -> {
                        // فهرس الأبواب
                        val b = book!!
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(b.chapters, key = { it.number }) { chapter ->
                                val count = b.hadithsByChapter[chapter.number]?.size ?: 0
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedChapter = chapter },
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(34.dp).clip(CircleShape).background(GoldAccent.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                chapter.nameAr,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                        Text(
                                          "$count حديث",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        // أحاديث الباب المختار
                        val b = book!!
                        val chapter = selectedChapter!!
                        val hadiths = b.hadithsByChapter[chapter.number] ?: emptyList()
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            item {
                                Text(
                                    chapter.nameAr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                            items(hadiths, key = { it.number }) { hadith ->
                                SahihHadithCard(book = b, hadith = hadith)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SahihHadithCard(
    book: SahihLibrary.Book,
    hadith: SahihLibrary.Hadith
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(EmeraldPrimary.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "حديث ${hadith.number}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )
                }
                Text(
                    book.chapterByNumber[hadith.chapter]?.nameAr ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                hadith.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = rsp(16f), lineHeight = rsp(28f)),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
