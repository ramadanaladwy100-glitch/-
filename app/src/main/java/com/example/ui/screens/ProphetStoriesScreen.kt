package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.qisas.ProphetStories
import com.example.data.qisas.ProphetStory
import com.example.ui.theme.Brand
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * «قصص الأنبياء»: فهرس الـ٢٥ نبي بالترتيب الزمني، وكل نبي بيُفتح في القارئ المشترك
 * (فهرس فصول، آيات في إطار، أحاديث بمصدرها، ودروس في الآخر). المادة جوه التطبيق.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProphetStoriesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    var stories by remember { mutableStateOf<List<ProphetStory>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<ProphetStory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        stories = withContext(Dispatchers.IO) { ProphetStories.all(ctx) }
        loading = false
    }

    val filteredStories = remember(stories, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) stories
        else stories.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.summaryLine.contains(q, ignoreCase = true) ||
                it.factsLine.contains(q, ignoreCase = true)
        }
    }

    val current = selected
    if (current != null) {
        androidx.activity.compose.BackHandler { selected = null }
        ProphetStoryReader(story = current, onBack = { selected = null })
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("قصص الأنبياء", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = Modifier.testTag("prophet_screen")
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad).testTag("prophet_list"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionHeaderBanner(
                    title = "قصص الأنبياء",
                    subtitle = "٢٥ نبيًا بالترتيب الزمني — آياتها وأحاديثها ودروسها",
                    image = R.drawable.header_prophets,
                    testTag = "prophet_header"
                )
            }
            item {
                com.example.ui.components.SectionIdentityHero(
                    title = "سلسلة الوحي والنبوة",
                    subtitle = "رحلة إيمانية مرتّبة زمنياً مع قصص الأنبياء ودروسها العملية",
                    icon = androidx.compose.material.icons.Icons.Default.AutoStories,
                    gradientStart = androidx.compose.ui.graphics.Color(0xFF4A2E14),
                    gradientEnd = androidx.compose.ui.graphics.Color(0xFF28190C),
                    accent = androidx.compose.ui.graphics.Color(0xFFF0C674),
                    badge = "${stories.size} نبياً",
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن نبي أو قصة أو درس...") },
                    leadingIcon = {
                        Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(androidx.compose.material.icons.Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .testTag("prophet_search_input")
                )
            }
            if (loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filteredStories.isEmpty()) {
                item {
                    com.example.ui.components.SectionEmptyState(
                        icon = androidx.compose.material.icons.Icons.Default.SearchOff,
                        title = "لا توجد نتائج مطابقة",
                        subtitle = "جرّب البحث باسم نبي آخر مثل: يوسف أو موسى أو إبراهيم"
                    )
                }
            }
            items(filteredStories, key = { it.id }) { s ->
                ProphetCard(story = s, onClick = { selected = s })
            }
            if (!loading) {
                item {
                    Text(
                        "المادة محفوظة جوه التطبيق (مفيش إنترنت)، ومصادرها: القرآن الكريم والصحيحان والكتب المسندة. الصياغة بصياغة التطبيق.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("prophet_sources_note")
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProphetCard(story: ProphetStory, onClick: () -> Unit) {
    val warmGold = androidx.compose.ui.graphics.Color(0xFFC59B43)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clickable { onClick() }
            .testTag("prophet_card_${story.id}"),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, warmGold.copy(alpha = 0.28f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(warmGold.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${story.order}",
                    color = warmGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(story.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                    if (story.limitedMaterial) {
                        com.example.ui.components.SectionMetaBadge(
                            text = "مادة مختصرة",
                            accent = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    story.summaryLine,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                if (story.factsLine.isNotBlank()) {
                    Text(
                        story.factsLine,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = warmGold
                    )
                }
            }
            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = warmGold)
        }
    }
}

/** قارئ القصة — نفس مكوّن قارئ المكتبة (فهرس، تكبير، ليلي، آخر موضع، مفضلة). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProphetStoryReader(story: ProphetStory, onBack: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val pages = remember(story.id) { buildProphetPages(story) }
    BookReaderScaffold(
        title = story.name,
        slug = prophetSlug(story.id),
        pages = pages,
        onBack = onBack,
        footer = story.sources.takeIf { it.isNotBlank() },
        infoTitle = story.name,
        infoLines = listOf(
            story.summaryLine,
            if (story.notes.isNotBlank()) "ملاحظة: ${story.notes}" else "",
            if (story.sources.isNotBlank()) "المصادر: ${story.sources}" else "",
            "المادة محفوظة جوه التطبيق ومفيش تحميل."
        )
    )
}

fun prophetSlug(id: String): String = "prophet_$id"

/** يحوّل القصة لصفحات القارئ: مقدمة، فصل لكل عنوان، والدروس في الآخر. */
fun buildProphetPages(story: ProphetStory): List<ReaderPage> {
    val pages = ArrayList<ReaderPage>()

    val intro = ArrayList<ReaderBlock>()
    if (story.summaryLine.isNotBlank()) intro.add(ReaderBlock.Para(story.summaryLine))
    if (story.intro.isNotBlank()) intro.add(ReaderBlock.Para(story.intro))
    if (story.limitedMaterial) {
        intro.add(
            ReaderBlock.Para(
                "المادة الثابتة في قصة ${story.name} قليلة، فمش هنزوّد عليها: اللي جه في القرآن والسنة الصحيحة بس."
            )
        )
    }
    pages.add(ReaderPage(0, "المقدمة", plainOf(intro), intro))

    story.chapters.forEach { ch ->
        val blocks = ArrayList<ReaderBlock>()
        ch.paragraphs.forEach { blocks.addAll(inlineBlocks(it)) }
        // أي حديث في الحزمة مش مذكور جوه الفقرات بيتحط في آخر الفصل بمصدره
        ch.hadiths.forEach { h ->
            val already = blocks.filterIsInstance<ReaderBlock.Hadith>()
                .any { it.text.take(18).trim() == h.text.take(18).trim() }
            if (!already) blocks.add(ReaderBlock.Hadith(h.text, h.book, h.number, h.grade))
        }
        if (blocks.isEmpty()) blocks.add(ReaderBlock.Para("—"))
        pages.add(ReaderPage(pages.size, ch.title.ifBlank { "الفصل ${ch.number}" }, plainOf(blocks), blocks))
    }

    val lessons = ArrayList<ReaderBlock>()
    story.lessons.forEachIndexed { i, l -> lessons.add(ReaderBlock.Para("${i + 1}. $l")) }
    if (story.notes.isNotBlank()) lessons.add(ReaderBlock.Para("ملاحظة: ${story.notes}"))
    if (lessons.isNotEmpty()) {
        pages.add(ReaderPage(pages.size, "الدروس المستفادة", plainOf(lessons), lessons))
    }
    return pages
}

private const val VERSE_OPEN = '\uFD3F'
private const val VERSE_CLOSE = '\uFD3E'
private const val QUOTE_OPEN = '\u00AB'
private const val QUOTE_CLOSE = '\u00BB'

private val LEAD_TAIL = Regex("""(و?قال\s+تعالى:?)\s*$""")

private val VERSE_REF = Regex("""^\s*\(\s*([^()0-9]{1,25}?)\s*:\s*([0-9]{1,3})\s*\)""")
private val HADITH_REF = Regex("""^\s*\[\s*([^\[\]:]{2,40})\s*:\s*([0-9]{1,5})\s*(?:[\u2014\-\u2013]\s*([^\[\]]{1,20}))?\s*\]""")

/**
 * بيفصل الفقرة لبلوكات: النثر عادي، والآية ﴿…﴾ في إطار باسم السورة ورقمها،
 * والحديث اللي بعده مصدره [الكتاب: الرقم — الدرجة] في إطار بمصدره.
 * أي «…» من غير مصدر بتفضل نص عادي (زي «هذا من عمل الشيطان»).
 */
fun inlineBlocks(text: String): List<ReaderBlock> {
    val out = ArrayList<ReaderBlock>()
    var i = 0
    val n = text.length
    fun prose(raw: String) {
        // «قال تعالى:» تفضل كلمة واحدة متصلة — مسافة غير قابلة للكسر
        val t = raw.trim()
        // مفيش فقرة فيها علامة ترقيم سايبة لوحدها (زي النقطة بعد مرجع الآية)
        if (t.isNotEmpty() && t.any { it.isLetterOrDigit() }) out.add(ReaderBlock.Para(t))
    }
    while (i < n) {
        val v = text.indexOf(VERSE_OPEN, i)
        val q = text.indexOf(QUOTE_OPEN, i)
        val next = when {
            v < 0 && q < 0 -> -1
            v < 0 -> q
            q < 0 -> v
            else -> minOf(v, q)
        }
        if (next < 0) {
            prose(text.substring(i))
            break
        }
        prose(text.substring(i, next))
        val isVerse = text[next] == VERSE_OPEN
        val close = if (isVerse) VERSE_CLOSE else QUOTE_CLOSE
        val end = text.indexOf(close, next + 1)
        if (end < 0) {
            prose(text.substring(next))
            break
        }
        val inner = text.substring(next + 1, end).trim()
        var after = end + 1
        if (isVerse) {
            var surahName = ""
            var ayah = 0
            val m = VERSE_REF.find(text.substring(after, minOf(after + 40, n)))
            if (m != null && m.range.first == 0) {
                surahName = m.groupValues[1].trim()
                ayah = m.groupValues[2].toIntOrNull() ?: 0
                after += m.range.last + 1
            }
            if (inner.isNotEmpty()) {
                // «قال تعالى:» بتتنقل من النص لفوق إطار الآية — مش بتفضل سطر مقطوع
                var label = ""
                val last = out.lastOrNull()
                if (last is ReaderBlock.Para) {
                    val m = LEAD_TAIL.find(last.text)
                    if (m != null) {
                        label = m.groupValues[1].trim()
                        val rest = last.text.substring(0, m.range.first).trimEnd()
                        out.removeAt(out.size - 1)
                        if (rest.isNotEmpty() && rest.any { it.isLetterOrDigit() }) {
                            out.add(ReaderBlock.Para(rest))
                        }
                    }
                }
                out.add(ReaderBlock.Verse(inner, surahName, ayah, label))
            }
        } else {
            val m = HADITH_REF.find(text.substring(after, minOf(after + 90, n)))
            val hasRef = m != null && m.range.first <= 2
            if (inner.isNotEmpty()) {
                if (hasRef) {
                    out.add(
                        ReaderBlock.Hadith(
                            text = inner,
                            book = m!!.groupValues[1].trim(),
                            number = m.groupValues[2].toIntOrNull() ?: 0,
                            grade = m.groupValues[3].trim()
                        )
                    )
                    after += m.range.last + 1
                } else {
                    // مش حديث: قول عادي بين علامتي تنصيص
                    prose("«$inner»")
                }
            }
        }
        i = after
    }
    return out
}

private fun plainOf(blocks: List<ReaderBlock>): String = blocks.joinToString("\n\n") { b ->
    when (b) {
        is ReaderBlock.Para -> b.text
        is ReaderBlock.Verse -> buildString {
            if (b.label.isNotBlank()) append(b.label).append(": ")
            append("﴿${b.text}﴾")
            if (b.ayah > 0) append(" (${b.surahName}: ${b.ayah})")
        }
        is ReaderBlock.Hadith -> if (b.number > 0) "${b.text} [${b.book}: ${b.number} — ${b.grade}]" else b.text
    }
}
