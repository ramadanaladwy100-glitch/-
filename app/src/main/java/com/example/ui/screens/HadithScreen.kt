package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.HadithItem
import com.example.data.model.SeerahEra
import com.example.data.model.SeerahItem
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.rsp
import com.example.ui.theme.*
import com.example.ui.viewmodel.TarteeliViewModel

enum class HadithMainSection(val title: String, val icon: String) {
    BOOKS("كتب الحديث", "menu_book"),
    SEERAH("السيرة النبوية", "history_edu"),
    DAILY("حديث اليوم", "auto_awesome"),
    FAVORITES("المفضلة", "favorite")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentSection by remember { mutableStateOf(HadithMainSection.BOOKS) }

    val selectedBookId by viewModel.selectedHadithBookId.collectAsState()
    val hadithSearchQuery by viewModel.hadithSearchQuery.collectAsState()
    val selectedSeerahEra by viewModel.selectedSeerahEra.collectAsState()
    val seerahSearchQuery by viewModel.seerahSearchQuery.collectAsState()
    val favoriteHadiths by viewModel.favoriteHadiths.collectAsState()

    var showSearchBar by remember { mutableStateOf(false) }
    var selectedSeerahForDetail by remember { mutableStateOf<SeerahItem?>(null) }
    var openSahihBookId by remember { mutableStateOf<String?>(null) }

    val muslimuna = isMuslimunaTheme()
    Scaffold(
        containerColor = if (muslimuna) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            if (muslimuna) {
                MuslimunaInternalTopBar(
                    title = "السنة النبوية والسيرة العطرة",
                    subtitle = "صحيح البخاري ومسلم ودواوين السنة النبوية",
                    actions = {
                        IconButton(
                            onClick = { showSearchBar = !showSearchBar },
                            modifier = Modifier.testTag("hadith_search_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "بحث",
                                tint = Color(0xFFFFFDF7)
                            )
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "السنة النبوية والسيرة العطرة",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "صحيح البخاري ومسلم ودواوين السنة النبوية",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showSearchBar = !showSearchBar },
                            modifier = Modifier.testTag("hadith_search_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "بحث"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            }
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("hadith_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar if toggled
            AnimatedVisibility(
                visible = showSearchBar,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = if (currentSection == HadithMainSection.SEERAH) seerahSearchQuery else hadithSearchQuery,
                        onValueChange = {
                            if (currentSection == HadithMainSection.SEERAH) {
                                viewModel.setSeerahSearchQuery(it)
                            } else {
                                viewModel.setHadithSearchQuery(it)
                            }
                        },
                        placeholder = {
                            Text(
                                if (currentSection == HadithMainSection.SEERAH)
                                    "ابحث في أحداث ومواقف السيرة النبوية..."
                                else
                                    "ابحث بالراوي، نص الحديث، أو الشرح..."
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            val q = if (currentSection == HadithMainSection.SEERAH) seerahSearchQuery else hadithSearchQuery
                            if (q.isNotEmpty()) {
                                IconButton(onClick = {
                                    if (currentSection == HadithMainSection.SEERAH) viewModel.setSeerahSearchQuery("")
                                    else viewModel.setHadithSearchQuery("")
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = "مسح")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("hadith_search_input"),
                        singleLine = true
                    )
                }
            }

            // Tab Bar for Main Sections
            SecondaryTabRow(
                selectedTabIndex = currentSection.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = EmeraldPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                HadithMainSection.entries.forEach { section ->
                    Tab(
                        selected = currentSection == section,
                        onClick = { currentSection = section },
                        text = {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (currentSection == section) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            )
                        },
                        selectedContentColor = EmeraldPrimary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section Content
            when (currentSection) {
                HadithMainSection.BOOKS -> {
                    HadithBooksView(
                        viewModel = viewModel,
                        selectedBookId = selectedBookId,
                        searchQuery = hadithSearchQuery,
                        favoriteHadithsIds = favoriteHadiths.map { it.hadithId }.toSet(),
                        onOpenSahih = { openSahihBookId = it }
                    )
                }
                HadithMainSection.SEERAH -> {
                    SeerahTimelineView(
                        viewModel = viewModel,
                        selectedEra = selectedSeerahEra,
                        searchQuery = seerahSearchQuery,
                        onOpenDetail = { selectedSeerahForDetail = it }
                    )
                }
                HadithMainSection.DAILY -> {
                    DailyHadithView(
                        viewModel = viewModel,
                        hadith = viewModel.hadithOfTheDay,
                        isFav = favoriteHadiths.any { it.hadithId == viewModel.hadithOfTheDay.id }
                    )
                }
                HadithMainSection.FAVORITES -> {
                    FavoriteHadithsView(
                        viewModel = viewModel,
                        favorites = favoriteHadiths
                    )
                }
            }
        }
    }

    // Seerah Detail Dialog
    selectedSeerahForDetail?.let { seerah ->
        SeerahDetailDialog(
            seerah = seerah,
            onDismiss = { selectedSeerahForDetail = null }
        )
    }

    // شاشة الصحيحين الكاملة (تعمل دون إنترنت)
    openSahihBookId?.let { bookId ->
        SahihBookScreen(
            bookId = bookId,
            onDismiss = { openSahihBookId = null }
        )
    }
}

// -------------------------------------------------------------------------
// 1. HADITH BOOKS & HADITHS VIEW
// -------------------------------------------------------------------------
@Composable
private fun HadithBooksView(
    viewModel: TarteeliViewModel,
    selectedBookId: String?,
    searchQuery: String,
    favoriteHadithsIds: Set<String>,
    onOpenSahih: (String) -> Unit
) {
    val allBooks = viewModel.hadithBooks
    val allHadiths = viewModel.allHadiths

    val filteredHadiths = remember(selectedBookId, searchQuery) {
        var list = if (selectedBookId == null) allHadiths else allHadiths.filter { it.bookId == selectedBookId }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter {
                it.matn.contains(q, ignoreCase = true) ||
                it.narrator.contains(q, ignoreCase = true) ||
                it.explanation.contains(q, ignoreCase = true) ||
                it.bookName.contains(q, ignoreCase = true) ||
                it.chapterName.contains(q, ignoreCase = true)
            }
        }
        list
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            com.example.ui.components.SectionIdentityHero(
                title = "ديوان السنة النبوية الشريفة",
                subtitle = "صحيح البخاري وصحيح مسلم ومختارات من دواوين السنة الموثقة دون إنترنت",
                icon = Icons.Default.MenuBook,
                gradientStart = Color(0xFF0A3224),
                gradientEnd = Color(0xFF071E17),
                accent = Color(0xFFE7C878),
                badge = "${allHadiths.size} حديثاً"
            )
        }
        item { ReadingSizeBar() }
        // الصحيحان كاملان (دون إنترنت)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الصحيحان كاملان (دون إنترنت)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SahihEntryCard(
                        title = "صحيح البخاري",
                        subtitle = "7580 حديثاً • 97 باباً",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSahih("bukhari") }
                    )
                    SahihEntryCard(
                        title = "صحيح مسلم",
                        subtitle = "7360 حديثاً • 57 باباً",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSahih("muslim") }
                    )
                }
            }
        }

        // Book Filter Chips Row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedBookId == null,
                        onClick = { viewModel.selectHadithBook(null) },
                        label = { Text("جميع الكتب (${allHadiths.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(allBooks) { book ->
                    FilterChip(
                        selected = selectedBookId == book.id,
                        onClick = {
                            if (selectedBookId == book.id) viewModel.selectHadithBook(null)
                            else viewModel.selectHadithBook(book.id)
                        },
                        label = { Text("${book.iconEmoji} ${book.title}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Active Book Header Info (if selected)
        if (selectedBookId != null) {
            val currentBook = allBooks.find { it.id == selectedBookId }
            if (currentBook != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = currentBook.iconEmoji, fontSize = 32.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentBook.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = currentBook.author,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = currentBook.description,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hadith Cards List
        if (filteredHadiths.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد أحاديث مطابقة للبحث",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredHadiths, key = { it.id }) { hadith ->
                HadithCardItem(
                    hadith = hadith,
                    isFavorite = favoriteHadithsIds.contains(hadith.id),
                    onToggleFavorite = { viewModel.toggleHadithFavorite(hadith) }
                )
            }
        }
    }
}

// -------------------------------------------------------------------------
// 2. HADITH CARD ITEM COMPONENT
// -------------------------------------------------------------------------
@Composable
fun HadithCardItem(
    hadith: HadithItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, GoldAccent.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
            .testTag("hadith_card_${hadith.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Book & Chapter Badge + Grade Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${hadith.bookName} • ${hadith.chapterName}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = GoldAccent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = hadith.grade,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Narrator Line
            Text(
                text = hadith.narrator,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                lineHeight = 18.sp
            )

            // Hadith Matn (Text)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(14.dp)
            ) {
                Text(
                    text = hadith.matn,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = rsp(18f),
                        lineHeight = rsp(30f),
                        textAlign = TextAlign.Start
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Reference info
            Text(
                text = "📌 ${hadith.reference}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Expandable Explanation & Benefits Section
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = "📖 شرح الحديث ومعانيه:",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = hadith.explanation,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (hadith.benefits.isNotEmpty()) {
                        Text(
                            text = "✨ الفوائد والعِبر المستفادة:",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                        )
                        hadith.benefits.forEachIndexed { idx, benefit ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = benefit,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Actions Bar (Toggle Explanation, Copy, Share, Favorite)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isExpanded) "إخفاء الشرح" else "الشرح والفوائد",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Copy
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText(
                                "حديث شريف",
                                "${hadith.narrator}\n${hadith.matn}\n(${hadith.reference})\n\nتم النسخ من تطبيق ترتيلي"
                            )
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "تم نسخ الحديث الشريف 📋", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "نسخ الحديث",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Share
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "قال رسول الله ﷺ:\n\n${hadith.matn}\n\n${hadith.narrator}\n📌 ${hadith.reference}\n\nتطبيق ترتيلي للقرآن والسنة"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة الحديث الشريف"))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "مشاركة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Favorite
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "المفضلة",
                            tint = if (isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// 3. SEERAH TIMELINE VIEW (السيرة النبوية)
// -------------------------------------------------------------------------
@Composable
private fun SeerahTimelineView(
    viewModel: TarteeliViewModel,
    selectedEra: SeerahEra?,
    searchQuery: String,
    onOpenDetail: (SeerahItem) -> Unit
) {
    val allSeerah = viewModel.seerahList

    val filteredSeerah = remember(selectedEra, searchQuery) {
        var list = if (selectedEra == null) allSeerah else allSeerah.filter { it.era == selectedEra }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter {
                it.title.contains(q, ignoreCase = true) ||
                it.summary.contains(q, ignoreCase = true) ||
                it.storyContent.contains(q, ignoreCase = true) ||
                it.period.contains(q, ignoreCase = true)
            }
        }
        list
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ReadingSizeBar() }
        // Era Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedEra == null,
                        onClick = { viewModel.selectSeerahEra(null) },
                        label = { Text("جميع المحطات (${allSeerah.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                SeerahEra.entries.forEach { era ->
                    item {
                        FilterChip(
                            selected = selectedEra == era,
                            onClick = {
                                if (selectedEra == era) viewModel.selectSeerahEra(null)
                                else viewModel.selectSeerahEra(era)
                            },
                            label = { Text(era.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Seerah Items Timeline
        items(filteredSeerah, key = { it.id }) { seerahItem ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldAccent.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenDetail(seerahItem) }
                    .testTag("seerah_card_${seerahItem.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = when (seerahItem.era) {
                                SeerahEra.MAKKAH -> EmeraldPrimary.copy(alpha = 0.15f)
                                SeerahEra.MADINAH -> Color(0xFF00796B).copy(alpha = 0.15f)
                                SeerahEra.SHAMAIL -> GoldAccent.copy(alpha = 0.15f)
                                SeerahEra.LESSONS -> Color(0xFFD97706).copy(alpha = 0.15f)
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = seerahItem.era.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = when (seerahItem.era) {
                                        SeerahEra.MAKKAH -> EmeraldPrimary
                                        SeerahEra.MADINAH -> Color(0xFF00796B)
                                        SeerahEra.SHAMAIL -> GoldAccent
                                        SeerahEra.LESSONS -> Color(0xFFD97706)
                                    }
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = seerahItem.period,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    Text(
                        text = seerahItem.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    Text(
                        text = seerahItem.summary,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💡 ${seerahItem.lessonsLearned.size} دروس مستفادة",
                            style = MaterialTheme.typography.labelSmall.copy(color = GoldAccent)
                        )

                        TextButton(
                            onClick = { onOpenDetail(seerahItem) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("قراءة القصة كاملة 🌿", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// 4. SEERAH DETAIL DIALOG
// -------------------------------------------------------------------------
@Composable
private fun SeerahDetailDialog(
    seerah: SeerahItem,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .testTag("seerah_detail_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header with close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = seerah.period,
                        style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                Text(
                    text = seerah.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))
                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Story Content
                    item {
                        Text(
                            text = seerah.storyContent,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = rsp(28f),
                                fontSize = rsp(16f)
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Key Milestones
                    if (seerah.keyEvents.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "📍 أبرز المحطات والأحداث:",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    )
                                    seerah.keyEvents.forEach { ev ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            Text(text = ev, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Authentic Hadith / Quranic Reference
                    if (seerah.authenticHadithRef.isNotBlank()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = GoldAccent.copy(alpha = 0.1f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "📜 الشاهد من القرآن والسنة:",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = GoldAccent)
                                    )
                                    Text(
                                        text = seerah.authenticHadithRef,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, lineHeight = 20.sp)
                                    )
                                }
                            }
                        }
                    }

                    // Lessons Learned
                    if (seerah.lessonsLearned.isNotEmpty()) {
                        item {
                            Text(
                                text = "🌱 دروس وعِبر لحياتنا المعاصرة:",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            )
                            seerah.lessonsLearned.forEach { lesson ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(text = lesson, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تم القراءة والاستيعاب 🌿", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// 5. DAILY HADITH VIEW (حديث اليوم)
// -------------------------------------------------------------------------
@Composable
private fun DailyHadithView(
    viewModel: TarteeliViewModel,
    hadith: HadithItem,
    isFav: Boolean
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Daily Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(EmeraldDark, EmeraldPrimary, EmeraldLight)
                            )
                        )
                        .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "✨ حديث اليوم المبارك ✨",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                        )
                        Text(
                            text = "تأمل في جوامع كلم المصطفى ﷺ واعمل بما فيه لتنال الأجر والبركة",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.9f)),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Full Hadith Card
        item {
            HadithCardItem(
                hadith = hadith,
                isFavorite = isFav,
                onToggleFavorite = { viewModel.toggleHadithFavorite(hadith) }
            )
        }
    }
}

// -------------------------------------------------------------------------
// 6. FAVORITE HADITHS VIEW (الأحاديث المحفوظة)
// -------------------------------------------------------------------------
@Composable
private fun FavoriteHadithsView(
    viewModel: TarteeliViewModel,
    favorites: List<com.example.data.local.FavoriteHadithEntity>
) {
    val allHadiths = viewModel.allHadiths
    val favoriteHadithItems = remember(favorites) {
        val favIds = favorites.map { it.hadithId }.toSet()
        allHadiths.filter { favIds.contains(it.id) }
    }

    if (favoriteHadithItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(54.dp)
                )
                Text(
                    text = "لم تقم بحفظ أي أحاديث في المفضلة بعد",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "انقر على رمز القلب بجوار أي حديث للرجوع إليه في أي وقت",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "الأحاديث النبوية المحفوظة (${favoriteHadithItems.size}):",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }

            items(favoriteHadithItems, key = { it.id }) { hadith ->
                HadithCardItem(
                    hadith = hadith,
                    isFavorite = true,
                    onToggleFavorite = { viewModel.toggleHadithFavorite(hadith) }
                )
            }
        }
    }
}

@Composable
private fun SahihEntryCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.10f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("📕", fontSize = 26.sp)
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "تصفح كامل دون إنترنت",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
