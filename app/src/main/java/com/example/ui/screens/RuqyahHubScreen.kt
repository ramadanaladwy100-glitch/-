package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.data.ruqyah.RuqyahData
import com.example.data.ruqyah.RuqyahDua
import com.example.data.ruqyah.RuqyahPrefs
import com.example.data.ruqyah.RuqyahVersePart
import com.example.ui.components.*
import com.example.ui.theme.KfgqpcHafsFont
import com.example.ui.theme.TarteelySerifFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class RuqyahPageMode { FULL, VERSES, DUAS, FORTIFY }

/**
 * مركز الرقية الشرعية:
 * ٤ بطاقات مستقلة (الرقية الكاملة، آيات الرقية، أدعية الرقية، أذكار التحصين) + الصوتيات والضوابط.
 */
@Composable
fun RuqyahHubScreen(
    onBack: () -> Unit,
    onOpenSub: (MoreSub) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val teal = if (isDark) Color(0xFF7AD6C5) else Color(0xFF146F68)

    val items = listOf(
        TarteelyHubItem(
            title = "الرقية الكاملة",
            subtitle = "الآيات والأدعية النبوية مرتّبة في صفحة واحدة",
            icon = Icons.Default.VerifiedUser,
            badge = "شاملة",
            accent = primary,
            testTag = "ruqyah_hub_full",
            onClick = { onOpenSub(MoreSub.RUQYAH_FULL) }
        ),
        TarteelyHubItem(
            title = "آيات الرقية",
            subtitle = "آيات القرآن بالتشكيل الكامل مع عدّاد القراءة",
            icon = Icons.Default.MenuBook,
            badge = "${RuqyahData.verseParts.size} مقطع",
            accent = teal,
            testTag = "ruqyah_hub_verses",
            onClick = { onOpenSub(MoreSub.RUQYAH_VERSES) }
        ),
        TarteelyHubItem(
            title = "أدعية الرقية",
            subtitle = "الأدعية النبوية الصحيحة موثّقة بمصادرها",
            icon = Icons.Default.Favorite,
            accent = gold,
            testTag = "ruqyah_hub_duas",
            onClick = { onOpenSub(MoreSub.RUQYAH_DUAS) }
        ),
        TarteelyHubItem(
            title = "أذكار التحصين",
            subtitle = "الاستعاذات وأذكار الوقاية اليومية الصحيحة",
            icon = Icons.Default.Shield,
            accent = primary,
            testTag = "ruqyah_hub_fortify",
            onClick = { onOpenSub(MoreSub.RUQYAH_FORTIFY) }
        )
    )

    Column(modifier = modifier.fillMaxSize().testTag("ruqyah_hub_screen")) {
        TarteelyTopHeader(
            title = "الرقية الشرعية",
            subtitle = "آيات وأدعية نبوية صحيحة موثّقة",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = "الرقية من الكتاب والسنة",
                    subtitle = "عبادة ودعاء وتوسل إلى الله تعالى — وليست بديلاً عن العلاج الطبي المختص",
                    badge = "٤ أقسام",
                    icon = Icons.Default.Shield
                )
            }
            item { TarteelyHubGrid(items = items) }
            item {
                TarteelyListCard(
                    title = "الصوتيات والتحميل والضوابط الشرعية",
                    subtitle = "تلاوات موثقة للرقية تعمل بدون إنترنت بعد التحميل + ضوابط شرعية",
                    icon = Icons.Default.Headphones,
                    accent = gold,
                    testTag = "ruqyah_hub_audio",
                    onClick = { onOpenSub(MoreSub.RUQYAH_AUDIO) }
                )
            }
        }
    }
}

/**
 * شاشة قراءة مستقلة لكل فرع من فروع الرقية الشرعية.
 */
@Composable
fun RuqyahStandaloneScreen(
    mode: RuqyahPageMode,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val title = when (mode) {
        RuqyahPageMode.FULL -> "الرقية الشرعية الكاملة"
        RuqyahPageMode.VERSES -> "آيات الرقية"
        RuqyahPageMode.DUAS -> "أدعية الرقية"
        RuqyahPageMode.FORTIFY -> "أذكار التحصين"
    }
    val subtitle = when (mode) {
        RuqyahPageMode.FULL -> "آيات الشفاء والتحصين + الأدعية النبوية"
        RuqyahPageMode.VERSES -> "بالتشكيل العثماني من المصحف المحلي"
        RuqyahPageMode.DUAS -> "موثقة بالمصدر ودرجة الصحة"
        RuqyahPageMode.FORTIFY -> "أذكار الحفظ والوقاية اليومية"
    }

    val verseParts = remember(mode) {
        when (mode) {
            RuqyahPageMode.FULL, RuqyahPageMode.VERSES -> RuqyahData.verseParts
            RuqyahPageMode.FORTIFY -> RuqyahData.verseParts.filter {
                it.category.contains("التحصين") || it.category.contains("المعوذات")
            }
            RuqyahPageMode.DUAS -> emptyList()
        }
    }
    val duas = remember(mode) {
        when (mode) {
            RuqyahPageMode.FULL -> RuqyahData.propheticDuas
            RuqyahPageMode.DUAS -> RuqyahData.propheticDuas.filter { it.category != "التحصين" }
            RuqyahPageMode.FORTIFY -> RuqyahData.propheticDuas.filter { it.category == "التحصين" }
            RuqyahPageMode.VERSES -> emptyList()
        }
    }

    var verseTexts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    LaunchedEffect(verseParts) {
        if (verseParts.isNotEmpty()) {
            verseTexts = withContext(Dispatchers.IO) {
                verseParts.associate { it.id to RuqyahData.loadVerseText(it) }
            }
        }
    }
    var favs by remember { mutableStateOf(RuqyahPrefs.favorites(ctx)) }
    val counters = remember { mutableStateMapOf<String, Int>() }

    Column(modifier = modifier.fillMaxSize().testTag("ruqyah_page_${mode.name.lowercase()}")) {
        TarteelyTopHeader(title = title, subtitle = subtitle, onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "الرقية الشرعية عبادة ودعاء وتوسّل إلى الله تعالى، وليست بديلاً عن استشارة الطبيب المختص.",
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            item { ReadingSizeBar(label = "حجم خط القراءة") }

            if (verseParts.isNotEmpty()) {
                if (mode == RuqyahPageMode.FULL) item { TarteelySectionLabel("آيات الرقية الشرعية") }
                items(verseParts, key = { "v_${it.id}" }) { part ->
                    RuqyahVerseCard(
                        part = part,
                        text = verseTexts[part.id].orEmpty(),
                        count = counters["v_${part.id}"] ?: 0,
                        isFav = favs.contains("v_${part.id}"),
                        onCount = { counters["v_${part.id}"] = (counters["v_${part.id}"] ?: 0) + 1 },
                        onToggleFav = { favs = RuqyahPrefs.toggleFavorite(ctx, "v_${part.id}") },
                        onShare = {
                            val t = verseTexts[part.id].orEmpty()
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${part.title}\n\n$t\n\n${part.note}")
                            }
                            ctx.startActivity(Intent.createChooser(send, "مشاركة"))
                        }
                    )
                }
            }
            if (duas.isNotEmpty()) {
                if (mode == RuqyahPageMode.FULL) item { TarteelySectionLabel("أدعية الرقية والتحصين") }
                items(duas, key = { "d_${it.id}" }) { dua ->
                    RuqyahDuaCard(
                        dua = dua,
                        count = counters["d_${dua.id}"] ?: 0,
                        isFav = favs.contains("d_${dua.id}"),
                        onCount = { counters["d_${dua.id}"] = (counters["d_${dua.id}"] ?: 0) + 1 },
                        onToggleFav = { favs = RuqyahPrefs.toggleFavorite(ctx, "d_${dua.id}") },
                        onShare = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${dua.title}\n\n${dua.text}\n\nالمصدر: ${dua.source} (${dua.grade})")
                            }
                            ctx.startActivity(Intent.createChooser(send, "مشاركة"))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RuqyahVerseCard(
    part: RuqyahVersePart,
    text: String,
    count: Int,
    isFav: Boolean,
    onCount: () -> Unit,
    onToggleFav: () -> Unit,
    onShare: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val done = count >= part.recommendedRepeat
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (done) 1.4.dp else 0.9.dp, if (done) primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(part.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = primary)
                    Text(part.category, fontSize = 11.sp, color = gold, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onToggleFav) {
                    Icon(if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, "مفضلة", tint = if (isFav) gold else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, "مشاركة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                text = text.ifBlank { "جارٍ تحميل الآيات..." },
                fontFamily = KfgqpcHafsFont,
                fontSize = rsp(22f),
                lineHeight = rsp(40f),
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(part.note, fontSize = 12.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onCount,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (done) primary.copy(alpha = 0.2f) else primary,
                    contentColor = if (done) primary else Color.White
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (done) "اكتمل ✓ ($count/${part.recommendedRepeat})" else "قرأت ($count / ${part.recommendedRepeat})", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RuqyahDuaCard(
    dua: RuqyahDua,
    count: Int,
    isFav: Boolean,
    onCount: () -> Unit,
    onToggleFav: () -> Unit,
    onShare: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val done = count >= dua.repeatCount
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (done) 1.4.dp else 0.9.dp, if (done) primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(dua.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = primary)
                    Text("${dua.source} • ${dua.grade}", fontSize = 11.sp, color = gold, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onToggleFav) {
                    Icon(if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, "مفضلة", tint = if (isFav) gold else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, "مشاركة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                text = dua.text,
                fontFamily = TarteelySerifFont,
                fontSize = rsp(19f),
                lineHeight = rsp(34f),
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(
                onClick = onCount,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (done) primary.copy(alpha = 0.2f) else primary,
                    contentColor = if (done) primary else Color.White
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (done) "اكتمل ✓ ($count/${dua.repeatCount})" else "قرأت ($count / ${dua.repeatCount})", fontWeight = FontWeight.Bold)
            }
        }
    }
}
