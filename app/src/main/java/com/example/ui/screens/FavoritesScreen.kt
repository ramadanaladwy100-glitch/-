@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.quran.QuranDataProvider
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.TarteeliViewModel

/**
 * صفحة المفضلة الموحدة: تجمع علامات المصحف، التلاوات المفضلة، الأحاديث المحفوظة، والتنزيلات دون إنترنت.
 */
@Composable
fun FavoritesScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val bookmarks by viewModel.bookmarks.collectAsState()
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val favoriteHadiths by viewModel.favoriteHadiths.collectAsState()
    var dlTick by remember { mutableIntStateOf(0) }
    val downloads = remember(dlTick) { viewModel.downloadedSurahs() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "علامات المصحف (${bookmarks.size})",
        "التلاوات (${favoriteTracks.size})",
        "الأحاديث (${favoriteHadiths.size})",
        "التنزيلات (${downloads.size})"
    )
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("favorites_screen")
    ) {
        TopAppBar(
            title = {
                Text(
                    "المفضلة والمحفوظات",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("favorites_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp,
            contentColor = primary
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            label,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("favorites_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (bookmarks.isEmpty()) {
                    FavoritesEmptyState(
                        icon = Icons.Default.BookmarkBorder,
                        title = "لا توجد علامات مرجعية بعد",
                        hint = "اضغط على أيقونة العلامة أثناء قراءة المصحف لحفظ موضعك والعودة إليه سريعًا."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(bookmarks, key = { it.id }) { bm ->
                            Card(
                                onClick = { viewModel.openMushafAtPage(bm.pageNumber) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(GoldAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Bookmark, contentDescription = null, tint = GoldAccent)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "سورة ${bm.surahName} • آية ${bm.ayahNumber}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = buildString {
                                                append("صفحة ${bm.pageNumber}")
                                                if (bm.note.isNotBlank()) append(" • ${bm.note}")
                                            },
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteBookmark(bm.id) },
                                        modifier = Modifier.testTag("delete_bookmark_${bm.id}")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف العلامة", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (favoriteTracks.isEmpty()) {
                    FavoritesEmptyState(
                        icon = Icons.Default.FavoriteBorder,
                        title = "لا توجد تلاوات في المفضلة",
                        hint = "اضغط على القلب بجانب أي سورة في قسم القراء والتلاوات لإضافتها هنا."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(favoriteTracks, key = { it.id }) { track ->
                            val reciter = viewModel.audioRepo.recitersList.firstOrNull { it.id == track.reciterId }
                            val surah = QuranDataProvider.surahList.firstOrNull { it.number == track.surahNumber }
                            Card(
                                onClick = {
                                    if (reciter != null && surah != null) {
                                        viewModel.playSurahRecitation(reciter, surah)
                                    } else {
                                        viewModel.audioManager.playStream(
                                            url = track.audioUrl,
                                            title = "سورة ${track.surahName}",
                                            subtitle = track.reciterName,
                                            isLiveRadio = false,
                                            reciterId = track.reciterId,
                                            surahNumber = track.surahNumber
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = primary)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("سورة ${track.surahName}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(track.reciterName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (reciter != null && surah != null) {
                                        IconButton(onClick = { viewModel.toggleFavoriteTrack(reciter, surah) }) {
                                            Icon(Icons.Default.Favorite, contentDescription = "إزالة من المفضلة", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (favoriteHadiths.isEmpty()) {
                    FavoritesEmptyState(
                        icon = Icons.Default.HistoryEdu,
                        title = "لا توجد أحاديث محفوظة",
                        hint = "يمكنك حفظ أي حديث من قسم الحديث والسيرة مع كتابه ودرجته للرجوع إليه لاحقًا."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(favoriteHadiths, key = { it.hadithId }) { h ->
                            val fullItem = viewModel.allHadiths.firstOrNull { it.id == h.hadithId }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = h.matn,
                                        fontSize = 15.sp,
                                        lineHeight = 25.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = buildString {
                                            append(h.bookName)
                                            if (h.narrator.isNotBlank()) append(" • ${h.narrator}")
                                            if (h.grade.isNotBlank()) append(" • ${h.grade}")
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = {
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cb.setPrimaryClip(
                                                    ClipData.newPlainText(
                                                        "حديث",
                                                        "${h.matn}\n\nالمصدر: ${h.bookName} — ${h.grade}"
                                                    )
                                                )
                                                Toast.makeText(context, "تم نسخ الحديث بمصدره", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("نسخ")
                                        }
                                        if (fullItem != null) {
                                            TextButton(
                                                onClick = { viewModel.toggleHadithFavorite(fullItem) }
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("إزالة", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (downloads.isEmpty()) {
                    FavoritesEmptyState(
                        icon = Icons.Default.CloudOff,
                        title = "لا توجد سور محمّلة دون إنترنت",
                        hint = "حمّل السور المفضلة لديك من قسم القراء لتستمع إليها في أي وقت دون اتصال بالإنترنت."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(downloads, key = { "${it.reciterId}_${it.surahNumber}" }) { d ->
                            val surahName = QuranDataProvider.surahList.firstOrNull { it.number == d.surahNumber }?.name ?: d.surahNumber.toString()
                            Card(
                                onClick = { viewModel.playDownloaded(d) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.OfflinePin, contentDescription = null, tint = primary)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("سورة $surahName", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(
                                            "${d.reciterName} • ${d.sizeBytes / (1024 * 1024).coerceAtLeast(1)} م.ب",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        viewModel.deleteSurahDownload(d.reciterId, d.surahNumber)
                                        dlTick++
                                    }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الملف", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesEmptyState(
    icon: ImageVector,
    title: String,
    hint: String
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(34.dp))
            }
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
            Text(
                hint,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
