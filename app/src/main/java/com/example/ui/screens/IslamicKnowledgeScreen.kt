package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.knowledge.IslamicKnowledgeData
import com.example.data.knowledge.KnowledgeItem
import com.example.data.knowledge.KnowledgeKind
import com.example.data.knowledge.KnowledgePrefs
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.SectionEmptyState
import com.example.ui.components.SectionIdentityHero
import com.example.ui.components.SectionMetaBadge
import com.example.ui.components.rsp
import com.example.ui.theme.GoldAccent

private data class KnowledgeVisual(
    val icon: ImageVector,
    val start: Color,
    val end: Color,
    val accent: Color
)

private fun visualFor(kind: KnowledgeKind): KnowledgeVisual = when (kind) {
    KnowledgeKind.TADABBUR -> KnowledgeVisual(Icons.Default.Lightbulb, Color(0xFF0C4A47), Color(0xFF08282A), GoldAccent)
    KnowledgeKind.AKHLAQ -> KnowledgeVisual(Icons.Default.VolunteerActivism, Color(0xFF4F2337), Color(0xFF28101C), Color(0xFFF3C884))
    KnowledgeKind.SCHOLARS -> KnowledgeVisual(Icons.Default.HistoryEdu, Color(0xFF1F324D), Color(0xFF0E1828), Color(0xFFE9C76F))
    KnowledgeKind.OCCASIONS -> KnowledgeVisual(Icons.Default.EventAvailable, Color(0xFF164A32), Color(0xFF082419), Color(0xFFF4D06F))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicKnowledgeScreen(kind: KnowledgeKind, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val visual = remember(kind) { visualFor(kind) }
    val allItems = remember(kind) { IslamicKnowledgeData.itemsFor(kind) }
    val categories = remember(allItems) { listOf("الكل") + allItems.map { it.category }.distinct() }

    var selectedCategory by remember(kind) { mutableStateOf("الكل") }
    var search by remember(kind) { mutableStateOf("") }
    var favsOnly by remember(kind) { mutableStateOf(false) }
    var favs by remember(kind) { mutableStateOf(KnowledgePrefs.favorites(ctx, kind)) }
    var lastReadId by remember(kind) { mutableStateOf(KnowledgePrefs.lastReadId(ctx, kind)) }
    var lastReadTitle by remember(kind) { mutableStateOf(KnowledgePrefs.lastReadTitle(ctx, kind)) }
    var openItem by remember(kind) { mutableStateOf<KnowledgeItem?>(null) }

    openItem?.let { item ->
        BackHandler { openItem = null }
        KnowledgeDetailScreen(
            kind = kind,
            item = item,
            isFav = favs.contains(item.id),
            accent = visual.accent,
            onToggleFav = { favs = KnowledgePrefs.toggleFavorite(ctx, kind, item.id) },
            onCopy = {
                clipboard.setText(AnnotatedString("${item.title}\n${item.reference}\n\n${item.body}\n\nتطبيق عملي: ${item.actionTip}\nالمصدر: ${item.source}"))
            },
            onShare = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.reference}\n\n${item.body}\n\nتطبيق عملي: ${item.actionTip}\nالمصدر: ${item.source}")
                }
                ctx.startActivity(Intent.createChooser(send, "مشاركة"))
            },
            onBack = { openItem = null }
        )
        return
    }

    val filtered = remember(allItems, selectedCategory, search, favsOnly, favs) {
        val q = search.trim()
        allItems.filter { it ->
            val okCat = selectedCategory == "الكل" || it.category == selectedCategory
            val okFav = !favsOnly || favs.contains(it.id)
            val okQ = q.isEmpty() || it.title.contains(q) || it.summary.contains(q) ||
                it.body.contains(q) || it.category.contains(q) || it.reference.contains(q)
            okCat && okFav && okQ
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(kind.title, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("knowledge_back_${kind.id}")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { favsOnly = !favsOnly },
                        modifier = Modifier.testTag("knowledge_fav_filter_${kind.id}")
                    ) {
                        Icon(
                            imageVector = if (favsOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "عرض المفضلة",
                            tint = if (favsOnly) GoldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        modifier = Modifier.testTag("knowledge_screen_${kind.id}")
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionIdentityHero(
                    title = kind.title,
                    subtitle = kind.subtitle,
                    icon = visual.icon,
                    gradientStart = visual.start,
                    gradientEnd = visual.end,
                    accent = visual.accent,
                    badge = kind.badge
                )
            }

            // Saved reading position banner
            val resumeItem = allItems.firstOrNull { it.id == lastReadId }
            if (resumeItem != null && !lastReadTitle.isNullOrBlank()) {
                item {
                    Surface(
                        onClick = { openItem = resumeItem },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    "أكمل القراءة: $lastReadTitle",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    placeholder = { Text("ابحث في العناوين والمحتوى والمصدر...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("knowledge_search_${kind.id}")
                )
            }

            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    SectionEmptyState(
                        icon = visual.icon,
                        title = "لا توجد عناصر مطابقة",
                        subtitle = "جرّب تغيير التصنيف أو كلمة البحث أو عرض الكل."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val isFav = favs.contains(item.id)
                    Surface(
                        onClick = {
                            KnowledgePrefs.saveLastRead(ctx, kind, item)
                            lastReadId = item.id
                            lastReadTitle = item.title
                            openItem = item
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth().testTag("knowledge_item_${item.id}")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                SectionMetaBadge(item.category)
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = { favs = KnowledgePrefs.toggleFavorite(ctx, kind, item.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "مفضلة",
                                        tint = if (isFav) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(item.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(item.summary, fontSize = 13.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.reference, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "محتوى محفوظ محليًا داخل ترتيلي ويعمل بالكامل بدون إنترنت مع ذكر مصادره الموثوقة.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KnowledgeDetailScreen(
    kind: KnowledgeKind,
    item: KnowledgeItem,
    isFav: Boolean,
    accent: Color,
    onToggleFav: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit
) {
    var copied by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(kind.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFav, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "مفضلة",
                            tint = if (isFav) GoldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة")
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionMetaBadge(item.category)
            Text(item.title, fontSize = rsp(21f), fontWeight = FontWeight.ExtraBold, lineHeight = rsp(30f))
            Text(item.reference, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            ReadingSizeBar(label = "حجم الخط")
            HorizontalDivider()
            Text(
                item.body,
                fontSize = rsp(17f),
                lineHeight = rsp(30f),
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("تطبيق عملي مقترح", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    Text(item.actionTip, fontSize = rsp(14f), lineHeight = rsp(23f))
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("المصدر الموثوق", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(item.source, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onCopy()
                        copied = true
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(if (copied) Icons.Default.Check else Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (copied) "تم النسخ ✓" else "نسخ النص")
                }
                Button(
                    onClick = onShare,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة الفائدة")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
