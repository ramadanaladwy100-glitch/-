package com.example.ui.screens

import android.content.Context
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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.fiqh.FiqhChapter
import com.example.data.fiqh.FiqhDataProvider
import com.example.data.fiqh.FiqhMasala
import com.example.ui.theme.Brand

private const val FIQH_PREFS = "tarteeli_fiqh_saved"
private val Gold: Color get() = com.example.ui.theme.GoldAccent

/** الفقه الميسر: أبواب «عمدة الفقه» بمتنها وشرحها، ومصطلحات، ومسائل محفوظة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiqhScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var openChapter by remember { mutableStateOf<FiqhChapter?>(null) }
    var saved by remember { mutableStateOf(loadSaved(ctx)) }

    val chapter = openChapter
    if (chapter != null) {
        androidx.activity.compose.BackHandler { openChapter = null }
        FiqhChapterDetail(
            chapter = chapter,
            saved = saved,
            onBack = { openChapter = null },
            onToggleSave = { id -> saved = toggleSaved(ctx, id, saved) }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الفقه الميسر", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.testTag("fiqh_screen")
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الأبواب") }, modifier = Modifier.testTag("fiqh_tab_chapters"))
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("مصطلحات") }, modifier = Modifier.testTag("fiqh_tab_terms"))
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("المحفوظة (${saved.size})") }, modifier = Modifier.testTag("fiqh_tab_saved"))
            }
            when (tab) {
                0 -> ChaptersList(onOpen = { openChapter = it })
                1 -> TermsList()
                else -> SavedList(
                    saved = saved,
                    onToggleSave = { id -> saved = toggleSaved(ctx, id, saved) }
                )
            }
        }
    }
}

@Composable
private fun ChaptersList(onOpen: (FiqhChapter) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = Gold.copy(alpha = 0.10f)) {
                Column(Modifier.padding(12.dp)) {
                    Text("المتن: عمدة الفقه لابن قدامة (ت ٦٢٠هـ)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Gold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "الكتاب تراثي ملك عام. النص المنقول هو متن ابن قدامة بألفاظه، والشرح والمسائل بصياغتنا ولا تغيّر الحكم.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(FiqhDataProvider.chapters, key = { it.id }) { ch ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(ch) }.testTag("fiqh_chapter_${ch.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(42.dp).background(Brand.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.MenuBook, contentDescription = null, tint = Brand.primary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ch.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(3.dp))
                        Text(ch.intro, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TermsList() {
    var query by remember { mutableStateOf("") }
    val terms = remember(query) { FiqhDataProvider.searchTerms(query) }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ابحث في المصطلحات...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(14.dp).testTag("fiqh_terms_search")
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(terms) { t ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("fiqh_term_${t.term}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f))
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(t.term, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Gold)
                        Spacer(Modifier.height(3.dp))
                        Text(t.meaning, fontSize = 13.sp, lineHeight = 22.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedList(saved: Set<String>, onToggleSave: (String) -> Unit) {
    val items = FiqhDataProvider.allMasaail().filter { saved.contains(it.id) }
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "لسه محفظتش مسائل. افتح أي باب واضغط النجمة جنب المسألة اللي عايز ترجع لها.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.id }) { m ->
            MasalaRow(masala = m, isSaved = true, onToggleSave = { onToggleSave(m.id) })
        }
    }
}

@Composable
private fun MasalaRow(masala: FiqhMasala, isSaved: Boolean, onToggleSave: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
        modifier = Modifier.fillMaxWidth().testTag("fiqh_masala_${masala.id}")
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Text("•", color = Gold, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Text(masala.text, fontSize = 13.sp, lineHeight = 22.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onToggleSave, modifier = Modifier.size(32.dp).testTag("fiqh_save_${masala.id}")) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "حفظ المسألة",
                    tint = if (isSaved) Gold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiqhChapterDetail(
    chapter: FiqhChapter,
    saved: Set<String>,
    onBack: () -> Unit,
    onToggleSave: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(chapter.title, fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize(15.sp)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = Modifier.testTag("fiqh_chapter_detail")
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            Text("المتن — عمدة الفقه", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Gold)
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Gold.copy(alpha = 0.08f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Gold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().testTag("fiqh_matn")
            ) {
                Text(chapter.matn, fontSize = 16.sp, lineHeight = 32.sp, modifier = Modifier.padding(14.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("الشرح بلغتنا", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Brand.primary)
            Spacer(Modifier.height(8.dp))
            chapter.explanation.forEach { line ->
                Row(Modifier.padding(bottom = 8.dp)) {
                    Text("◆", color = Brand.primary, fontSize = 11.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(line, fontSize = 14.sp, lineHeight = 24.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("مسائل الباب (اضغط النجمة تحفظها)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Brand.primary)
            Spacer(Modifier.height(8.dp))
            chapter.masaail.forEach { m ->
                MasalaRow(masala = m, isSaved = saved.contains(m.id), onToggleSave = { onToggleSave(m.id) })
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = Gold.copy(alpha = 0.10f)) {
                Text(
                    "المصدر: ${chapter.source}. والنص التراثي ملك عام.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp).testTag("fiqh_source")
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun loadSaved(ctx: Context): Set<String> {
    val prefs = ctx.getSharedPreferences(FIQH_PREFS, Context.MODE_PRIVATE)
    return prefs.getStringSet("ids", emptySet())?.toSet() ?: emptySet()
}

private fun toggleSaved(ctx: Context, id: String, current: Set<String>): Set<String> {
    val prefs = ctx.getSharedPreferences(FIQH_PREFS, Context.MODE_PRIVATE)
    val next = if (current.contains(id)) current - id else current + id
    prefs.edit().putStringSet("ids", next).apply()
    return next
}
