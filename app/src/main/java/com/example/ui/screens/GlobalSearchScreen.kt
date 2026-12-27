@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.qisas.ProphetStories
import com.example.data.quran.QuranDataProvider
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class SearchScope(val label: String) {
    ALL("الكل"),
    SURAHS("السور"),
    AYAHS("الآيات"),
    HADITHS("الأحاديث"),
    AZKAR("الأذكار"),
    PROPHETS("الأنبياء"),
    RECITERS("القراء"),
    SECTIONS("الأقسام")
}

private data class SearchEntry(
    val id: String,
    val scope: SearchScope,
    val title: String,
    val subtitle: String,
    val badge: String? = null,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/**
 * صفحة بحث شاملة داخل تطبيق ترتيلي بالكامل (تعمل بدون إنترنت على كل المحتوى المحلي).
 */
@Composable
fun GlobalSearchScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SearchScope.ALL) }
    val azkarCategories by viewModel.azkarCategories.collectAsState()
    val prophets = remember(context) { ProphetStories.all(context) }

    val primary = MaterialTheme.colorScheme.primary
    val q = query.trim()

    // بحث الآيات في الخلفية فقط عند كتابة حرفين فأكثر ليبقى التطبيق سريعًا وخفيفًا
    val ayahResults by produceState(initialValue = emptyList<com.example.data.model.Ayah>(), q, scope) {
        value = if (q.length >= 2 && (scope == SearchScope.ALL || scope == SearchScope.AYAHS)) {
            withContext(Dispatchers.Default) {
                runCatching { viewModel.quranRepo.searchQuran(q).take(25) }.getOrDefault(emptyList())
            }
        } else emptyList()
    }

    val results by remember(q, scope, ayahResults, azkarCategories, prophets) {
        derivedStateOf {
            val list = ArrayList<SearchEntry>()
            val match: (String) -> Boolean = { text -> q.isEmpty() || text.contains(q, ignoreCase = true) }

            if (scope == SearchScope.ALL || scope == SearchScope.SURAHS) {
                val surahs = QuranDataProvider.surahList.filter {
                    if (q.isEmpty()) it.number in listOf(1, 2, 18, 36, 55, 67)
                    else match(it.name) || match(it.englishName) || it.number.toString() == q
                }.take(if (scope == SearchScope.SURAHS) 114 else 8)
                surahs.forEach { s ->
                    list.add(
                        SearchEntry(
                            id = "surah_${s.number}",
                            scope = SearchScope.SURAHS,
                            title = "سورة ${s.name}",
                            subtitle = "${s.revelationType} • ${s.versesCount} آية • صفحة ${s.startPage}",
                            badge = "${s.number}",
                            icon = Icons.Default.MenuBook,
                            onClick = { viewModel.openMushafAtPage(s.startPage) }
                        )
                    )
                }
            }

            if (scope == SearchScope.ALL || scope == SearchScope.SECTIONS) {
                val sections = listOf(
                    Triple("القبلة", "اتجاه الكعبة المشرفة بالبوصلة", Icons.Default.Explore),
                    Triple("مواقيت الصلاة والأذان", "الصلوات الخمس والعدّاد التنازلي", Icons.Default.Campaign),
                    Triple("أسماء الله الحسنى", "الأسماء مع الشرح", Icons.Default.AutoAwesome),
                    Triple("الإحصائيات", "تتبع الورد والتسبيح", Icons.Default.Analytics)
                )
                sections.forEachIndexed { idx, (t, s, ic) ->
                    if (match(t) || match(s)) {
                        list.add(
                            SearchEntry(
                                id = "primary_$idx",
                                scope = SearchScope.SECTIONS,
                                title = t,
                                subtitle = s,
                                icon = ic,
                                onClick = when (idx) {
                                    0 -> ({ viewModel.openQibla() })
                                    1 -> ({ viewModel.setTab(AppNavTab.ADHAN) })
                                    2 -> ({ viewModel.openAsma() })
                                    else -> ({ viewModel.setTab(AppNavTab.STATS) })
                                }
                            )
                        )
                    }
                }
                MoreSub.entries.filter {
                    it != MoreSub.SEARCH && (if (q.isEmpty()) it in listOf(
                        MoreSub.CUSTOMIZE, MoreSub.FAVORITES, MoreSub.NOTIFICATIONS, MoreSub.WIDGET, MoreSub.WIRD, MoreSub.HIFZ
                    ) else match(it.title) || match(it.subtitle))
                }.take(if (scope == SearchScope.SECTIONS) 40 else 8).forEach { sub ->
                    list.add(
                        SearchEntry(
                            id = "more_${sub.name}",
                            scope = SearchScope.SECTIONS,
                            title = sub.title,
                            subtitle = sub.subtitle,
                            icon = sub.icon,
                            onClick = { viewModel.openMore(sub.name) }
                        )
                    )
                }
            }

            if (scope == SearchScope.ALL || scope == SearchScope.AYAHS) {
                ayahResults.forEach { a ->
                    list.add(
                        SearchEntry(
                            id = "ayah_${a.globalNumber}",
                            scope = SearchScope.AYAHS,
                            title = a.text,
                            subtitle = "سورة ${a.surahName} • آية ${a.numberInSurah} • صفحة ${a.page}",
                            badge = "آية",
                            icon = Icons.Default.AutoStories,
                            onClick = { viewModel.openMushafAtPage(a.page) }
                        )
                    )
                }
            }

            if (scope == SearchScope.ALL || scope == SearchScope.HADITHS) {
                val matchedHadiths = if (q.isEmpty()) viewModel.allHadiths.take(3)
                else viewModel.allHadiths.filter {
                    match(it.matn) || match(it.bookName) || match(it.narrator) || match(it.chapterName)
                }.take(if (scope == SearchScope.HADITHS) 30 else 6)
                matchedHadiths.forEach { h ->
                    list.add(
                        SearchEntry(
                            id = "hadith_${h.id}",
                            scope = SearchScope.HADITHS,
                            title = h.matn,
                            subtitle = "${h.bookName} • ${h.reference} • ${h.grade}",
                            badge = "حديث",
                            icon = Icons.Default.HistoryEdu,
                            onClick = {
                                viewModel.selectHadithBook(h.bookId)
                                viewModel.setHadithSearchQuery(q)
                                viewModel.setTab(AppNavTab.HADITH)
                            }
                        )
                    )
                }
            }

            if (scope == SearchScope.ALL || scope == SearchScope.AZKAR) {
                azkarCategories.forEachIndexed { catIdx, cat ->
                    val hitCat = match(cat.title) || match(cat.subtitle)
                    val hitItem = if (q.isEmpty()) null else cat.items.firstOrNull { match(it.zikr) || match(it.reference) }
                    if ((q.isEmpty() && catIdx < 4) || hitCat || hitItem != null) {
                        list.add(
                            SearchEntry(
                                id = "azkar_${cat.id}",
                                scope = SearchScope.AZKAR,
                                title = cat.title,
                                subtitle = hitItem?.zikr?.take(90) ?: cat.subtitle,
                                badge = "أذكار",
                                icon = Icons.Default.Favorite,
                                onClick = {
                                    viewModel.setActiveAzkarCategoryIndex(catIdx)
                                    viewModel.setTab(AppNavTab.AZKAR)
                                }
                            )
                        )
                    }
                }
            }

            if (scope == SearchScope.ALL || scope == SearchScope.PROPHETS) {
                prophets.filter {
                    if (q.isEmpty()) it.order <= 3
                    else match(it.name) || match(it.summaryLine)
                }.take(if (scope == SearchScope.PROPHETS) 25 else 5).forEach { p ->
                    list.add(
                        SearchEntry(
                            id = "prophet_${p.id}",
                            scope = SearchScope.PROPHETS,
                            title = "قصة ${p.name}",
                            subtitle = "${p.summaryLine} (${p.factsLine})",
                            badge = "قصة",
                            icon = Icons.Default.AutoStories,
                            onClick = { viewModel.openMore(MoreSub.QISAS.name) }
                        )
                    )
                }
            }

            if (scope == SearchScope.ALL || scope == SearchScope.RECITERS) {
                viewModel.audioRepo.recitersList.filter {
                    if (q.isEmpty()) false
                    else match(it.name) || match(it.nationality) || match(it.riwayah)
                }.take(12).forEach { r ->
                    list.add(
                        SearchEntry(
                            id = "reciter_${r.id}",
                            scope = SearchScope.RECITERS,
                            title = r.name,
                            subtitle = "${r.nationality} • ${r.riwayah}",
                            badge = "قارئ",
                            icon = Icons.Default.Headphones,
                            onClick = {
                                viewModel.selectReciter(r)
                                viewModel.setTab(AppNavTab.AUDIO)
                            }
                        )
                    )
                }
            }

            list
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("global_search_screen")
    ) {
        TopAppBar(
            title = {
                Text(
                    "بحث شامل",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("search_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث في السور، الآيات، الأحاديث، الأذكار، القراء، الأقسام...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = primary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("search_clear_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchScope.entries.forEach { s ->
                    FilterChip(
                        selected = scope == s,
                        onClick = { scope = s },
                        label = { Text(s.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.16f),
                            selectedLabelColor = primary
                        ),
                        modifier = Modifier.testTag("search_scope_${s.name.lowercase()}")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        AnimatedVisibility(visible = q.isNotEmpty() && q.length < 2 && scope == SearchScope.AYAHS) {
            Text(
                text = "اكتب حرفين على الأقل للبحث داخل نصوص الآيات الكريمة.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SearchOff, contentDescription = null, tint = primary, modifier = Modifier.size(32.dp))
                    }
                    Text(
                        text = if (q.isEmpty()) "ابدأ بكتابة ما تبحث عنه" else "لا توجد نتائج مطابقة لـ «$q»",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "جرّب كلمات أقصر مثل: الكهف، الرحمة، الصباح، البخاري، الحصري.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = if (q.isEmpty()) "اقتراحات سريعة" else "النتائج (${results.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                items(results, key = { it.id }) { item ->
                    Card(
                        onClick = item.onClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_result_${item.id}")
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.subtitle,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            item.badge?.let { b ->
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = GoldAccent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = b,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
