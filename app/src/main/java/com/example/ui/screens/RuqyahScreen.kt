package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ruqyah.*
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.SectionEmptyState
import com.example.ui.components.SectionIdentityHero
import com.example.ui.components.SectionMetaBadge
import com.example.ui.components.rsp
import com.example.ui.theme.GoldAccent
import java.util.Locale

private val RuqyahEmeraldDark = Color(0xFF0A4D45)
private val RuqyahIndigoDeep = Color(0xFF152C44)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuqyahScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var activeTab by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf("") }
    var favsOnly by remember { mutableStateOf(false) }
    var favs by remember { mutableStateOf(RuqyahPrefs.favorites(ctx)) }
    var lastReadTitle by remember { mutableStateOf(RuqyahPrefs.lastReadTitle(ctx)) }
    var repeatTarget by remember { mutableStateOf(RuqyahPrefs.repeatTarget(ctx)) }
    val verseCounters = remember { mutableStateMapOf<String, Int>() }

    val playerState by RuqyahAudioManager.state.collectAsStateWithLifecycle()
    val dlStates by RuqyahAudioManager.downloads.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        RuqyahAudioManager.syncDownloaded(ctx)
        RuqyahAudioManager.setRepeatMode(repeatTarget)
    }

    val verseTexts = remember {
        RuqyahData.verseParts.associate { it.id to RuqyahData.loadVerseText(it) }
    }

    val tabs = listOf("آيات الرقية", "أدعية نبوية", "الصوتيات والتحميل", "ضوابط شرعية")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الرقية الشرعية", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ruqyah_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { favsOnly = !favsOnly },
                        modifier = Modifier.testTag("ruqyah_fav_filter")
                    ) {
                        Icon(
                            imageVector = if (favsOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "المفضلة",
                            tint = if (favsOnly) GoldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (playerState.trackId != null) {
                RuqyahPlayerBar(
                    state = playerState,
                    onToggle = { RuqyahAudioManager.togglePlayPause() },
                    onSeek = { RuqyahAudioManager.seekTo(it) },
                    onStop = { RuqyahAudioManager.stop() }
                )
            }
        },
        modifier = Modifier.testTag("ruqyah_screen")
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionIdentityHero(
                    title = "الرقية الشرعية المأثورة",
                    subtitle = "آيات من القرآن الكريم بالتشكيل وأدعية نبوية صحيحة بمصادرها وتلاوات موثقة",
                    icon = Icons.Default.Spa,
                    gradientStart = RuqyahEmeraldDark,
                    gradientEnd = RuqyahIndigoDeep,
                    accent = GoldAccent,
                    badge = "خالٍ من الخرافات"
                )
            }

            // Clear Worship vs Medical Disclaimer Notice
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(
                            "تنبيه شرعي وطبي: الرقية الشرعية عبادة ودعاء وتوسل إلى الله تعالى، وليست بديلًا عن التشخيص أو العلاج الطبي المختص.",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ruqyah_tab_$idx")
                        )
                    }
                }
            }

            // Search + Reading size bar for reading tabs
            if (activeTab == 0 || activeTab == 1) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            placeholder = { Text("ابحث في الآيات أو الأدعية أو المصدر...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (search.isNotEmpty()) {
                                    IconButton(onClick = { search = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ruqyah_search")
                        )
                        if (!lastReadTitle.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text("آخر موضع قراءة: $lastReadTitle", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        ReadingSizeBar(label = "حجم خط القراءة")
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    val q = search.trim()
                    val list = RuqyahData.verseParts.filter { part ->
                        val text = verseTexts[part.id].orEmpty()
                        val matchesQ = q.isEmpty() || part.title.contains(q) || part.category.contains(q) || part.note.contains(q) || text.contains(q)
                        val matchesFav = !favsOnly || favs.contains("v_${part.id}")
                        matchesQ && matchesFav
                    }
                    if (list.isEmpty()) {
                        item {
                            SectionEmptyState(Icons.Default.MenuBook, "لا توجد نتائج", "جرّب كلمة بحث أخرى أو ألغِ فلتر المفضلة.")
                        }
                    } else {
                        items(list, key = { it.id }) { part ->
                            val fullText = verseTexts[part.id].orEmpty()
                            val favKey = "v_${part.id}"
                            val isFav = favs.contains(favKey)
                            val count = verseCounters[part.id] ?: 0
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (count >= part.recommendedRepeat) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(part.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                            SectionMetaBadge(part.category)
                                        }
                                        IconButton(
                                            onClick = { favs = RuqyahPrefs.toggleFavorite(ctx, favKey) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "مفضلة",
                                                tint = if (isFav) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "${part.title}\n\n$fullText\n\n${part.note}")
                                                }
                                                ctx.startActivity(Intent.createChooser(send, "مشاركة"))
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "مشاركة")
                                        }
                                    }

                                    Text(
                                        text = fullText.ifBlank { "يتم تحميل النص من المصحف المحلي..." },
                                        fontSize = rsp(20f),
                                        lineHeight = rsp(34f),
                                        textAlign = TextAlign.Justify,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Text(
                                        text = part.note,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                RuqyahPrefs.saveLastRead(ctx, part.id, part.title)
                                                lastReadTitle = part.title
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("حفظ موضع القراءة", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = {
                                                verseCounters[part.id] = count + 1
                                                RuqyahPrefs.saveLastRead(ctx, part.id, part.title)
                                                lastReadTitle = part.title
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                if (count >= part.recommendedRepeat) "تم ✓ ($count/${part.recommendedRepeat})"
                                                else "قرأت ($count/${part.recommendedRepeat})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val q = search.trim()
                    val list = RuqyahData.propheticDuas.filter { dua ->
                        val matchesQ = q.isEmpty() || dua.title.contains(q) || dua.text.contains(q) || dua.source.contains(q) || dua.category.contains(q)
                        val matchesFav = !favsOnly || favs.contains("d_${dua.id}")
                        matchesQ && matchesFav
                    }
                    if (list.isEmpty()) {
                        item {
                            SectionEmptyState(Icons.Default.FavoriteBorder, "لا توجد أدعية مطابقة", "جرّب كلمة بحث أخرى أو ألغِ فلتر المفضلة.")
                        }
                    } else {
                        items(list, key = { it.id }) { dua ->
                            val favKey = "d_${dua.id}"
                            val isFav = favs.contains(favKey)
                            val count = verseCounters[favKey] ?: 0
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (count >= dua.repeatCount) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(dua.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                SectionMetaBadge(dua.category)
                                                SectionMetaBadge(dua.grade, accent = Color(0xFF15803D))
                                            }
                                        }
                                        IconButton(
                                            onClick = { favs = RuqyahPrefs.toggleFavorite(ctx, favKey) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "مفضلة",
                                                tint = if (isFav) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(
                                        text = dua.text,
                                        fontSize = rsp(18f),
                                        lineHeight = rsp(30f),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "المصدر: ${dua.source}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Button(
                                            onClick = {
                                                verseCounters[favKey] = count + 1
                                                RuqyahPrefs.saveLastRead(ctx, favKey, dua.title)
                                                lastReadTitle = dua.title
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                if (count >= dua.repeatCount) "تم ✓ ($count/${dua.repeatCount})"
                                                else "كرّرت ($count/${dua.repeatCount})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إعدادات التكرار والتشغيل المتواصل", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(1 to "مرة واحدة", 3 to "٣ مرات", 7 to "٧ مرات", -1 to "تكرار متواصل").forEach { (m, label) ->
                                        FilterChip(
                                            selected = repeatTarget == m,
                                            onClick = {
                                                repeatTarget = m
                                                RuqyahPrefs.saveRepeatTarget(ctx, m)
                                                RuqyahAudioManager.setRepeatMode(m)
                                            },
                                            label = { Text(label, fontSize = 11.sp) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("تشغيل القارئ التالي تلقائيًا", fontSize = 12.sp)
                                    Switch(
                                        checked = playerState.continuousNext,
                                        onCheckedChange = { RuqyahAudioManager.setContinuousNext(it) }
                                    )
                                }
                            }
                        }
                    }

                    items(RuqyahData.audioTracks, key = { it.id }) { track ->
                        val dl = dlStates[track.id] ?: if (RuqyahAudioManager.isDownloaded(ctx, track.id)) RuqyahDlState.Ready else RuqyahDlState.Idle
                        val isCurrent = playerState.trackId == track.id
                        val isPlayingThis = isCurrent && playerState.isPlaying
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = { RuqyahAudioManager.play(ctx, track) },
                                    modifier = Modifier.size(48.dp).testTag("ruqyah_play_${track.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (isPlayingThis) MaterialTheme.colorScheme.primary else GoldAccent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCurrent && playerState.isBuffering) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlayingThis) "إيقاف مؤقت" else "تشغيل",
                                                tint = if (isPlayingThis) Color.White else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(track.reciter, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (dl is RuqyahDlState.Ready) "${track.title} • محفوظ بدون إنترنت ✓"
                                        else track.title,
                                        fontSize = 11.sp,
                                        color = if (dl is RuqyahDlState.Ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                when (dl) {
                                    is RuqyahDlState.Ready -> {
                                        IconButton(
                                            onClick = { RuqyahAudioManager.deleteDownload(ctx, track.id) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف النسخة المحمّلة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    is RuqyahDlState.Downloading -> {
                                        Text("${(dl.progress * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    else -> {
                                        IconButton(
                                            onClick = { RuqyahAudioManager.download(ctx, track) },
                                            modifier = Modifier.size(48.dp).testTag("ruqyah_dl_${track.id}")
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = "تحميل للاستماع بدون إنترنت", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "المصدر الصوتي: أرشيف الإنترنت المفتوح (archive.org/details/al-ruqyah). يمكنك تحميل أي تلاوة للعمل بالكامل بدون إنترنت.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    items(RuqyahData.guidelines, key = { it.id }) { g ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(g.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                                Text(g.body, fontSize = 13.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuqyahPlayerBar(
    state: RuqyahPlayerState,
    onToggle: () -> Unit,
    onSeek: (Int) -> Unit,
    onStop: () -> Unit
) {
    Surface(
        tonalElevation = 6.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onToggle, modifier = Modifier.size(48.dp)) {
                    Icon(if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (state.isPlaying) "إيقاف" else "تشغيل")
                }
                Column(Modifier.weight(1f)) {
                    Text(state.reciter, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        state.error ?: if (state.isBuffering) "جارٍ التحضير..." else "${fmtMs(state.positionMs)} / ${fmtMs(state.durationMs)}",
                        fontSize = 11.sp,
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                IconButton(onClick = onStop, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق المشغل")
                }
            }
            if (state.durationMs > 0) {
                Slider(
                    value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.toFloat()),
                    onValueChange = { onSeek(it.toInt()) },
                    valueRange = 0f..state.durationMs.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun fmtMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.ROOT, "%02d:%02d", m, s)
}
