package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HadithItem
import com.example.data.model.SeerahItem
import com.example.data.sahih.SahihLibrary
import com.example.ui.components.*
import com.example.ui.theme.TarteelySerifFont
import com.example.ui.viewmodel.TarteeliViewModel

/**
 * مركز قسم السنة النبوية:
 * كل كتاب حديث له بطاقة مستقلة تفتحه في صفحته الخاصة مع حفظ الإسناد ودرجة الحديث والمصادر.
 */
@Composable
fun SunnahHubScreen(
    onBack: () -> Unit,
    onOpenSub: (MoreSub) -> Unit,
    modifier: Modifier = Modifier
) {
    var openSahihId by remember { mutableStateOf<String?>(null) }

    openSahihId?.let { id ->
        BackHandler { openSahihId = null }
        SahihBookScreen(bookId = id, onDismiss = { openSahihId = null })
        return
    }

    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val teal = if (isDark) Color(0xFF7AD6C5) else Color(0xFF146F68)

    val books = listOf(
        TarteelyHubItem(
            title = "صحيح البخاري",
            subtitle = "الجامع الصحيح كاملاً • ٩٧ باباً بدون إنترنت",
            icon = Icons.Default.MenuBook,
            badge = "كامل",
            accent = primary,
            testTag = "sunnah_bukhari",
            onClick = { openSahihId = SahihLibrary.BOOK_BUKHARI }
        ),
        TarteelyHubItem(
            title = "صحيح مسلم",
            subtitle = "صحيح الإمام مسلم كاملاً • بدون إنترنت",
            icon = Icons.Default.AutoStories,
            badge = "كامل",
            accent = teal,
            testTag = "sunnah_muslim",
            onClick = { openSahihId = SahihLibrary.BOOK_MUSLIM }
        ),
        TarteelyHubItem(
            title = "سنن أبي داود",
            subtitle = "مختارات أحاديث الأحكام والآداب بمصادرها",
            icon = Icons.Default.Balance,
            accent = gold,
            testTag = "sunnah_abudawud",
            onClick = { onOpenSub(MoreSub.HADITH_BOOK_ABUDAWUD) }
        ),
        TarteelyHubItem(
            title = "جامع الترمذي",
            subtitle = "أحاديث موثقة مع بيان الدرجة والمصدر",
            icon = Icons.Default.AccountBalance,
            accent = primary,
            testTag = "sunnah_tirmidhi",
            onClick = { onOpenSub(MoreSub.HADITH_BOOK_TIRMIDHI) }
        ),
        TarteelyHubItem(
            title = "سنن النسائي",
            subtitle = "السنن الصغرى (المجتبى) بتوثيقها",
            icon = Icons.Default.LibraryBooks,
            accent = teal,
            testTag = "sunnah_nasai",
            onClick = { onOpenSub(MoreSub.HADITH_BOOK_NASAI) }
        ),
        TarteelyHubItem(
            title = "سنن ابن ماجه",
            subtitle = "سادس كتب السنن المعتمدة بمصادرها",
            icon = Icons.Default.Book,
            accent = gold,
            testTag = "sunnah_ibnmajah",
            onClick = { onOpenSub(MoreSub.HADITH_BOOK_IBNMAJAH) }
        ),
        TarteelyHubItem(
            title = "رياض الصالحين",
            subtitle = "أحاديث الأخلاق والرقائق والآداب",
            icon = Icons.Default.Eco,
            accent = primary,
            testTag = "sunnah_riyad",
            onClick = { onOpenSub(MoreSub.HADITH_BOOK_RIYAD) }
        ),
        TarteelyHubItem(
            title = "الأربعون النووية",
            subtitle = "جوامع الكلم وأصول الدين الموثقة",
            icon = Icons.Default.AutoAwesome,
            accent = gold,
            testTag = "sunnah_nawawi",
            onClick = { onOpenSub(MoreSub.HADITH_BOOK_NAWAWI) }
        )
    )

    Column(modifier = modifier.fillMaxSize().testTag("sunnah_hub_screen")) {
        TarteelyTopHeader(
            title = "السنة النبوية",
            subtitle = "ثمانية كتب حديث مستقلة مع التوثيق والدرجة",
            onBack = onBack,
            onSearch = { onOpenSub(MoreSub.SEARCH) },
            onFavorites = { onOpenSub(MoreSub.HADITH_FAVORITES) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = "دواوين السنة النبوية",
                    subtitle = "كل كتاب في صفحته المستقلة مع الراوي والمصدر ودرجة الحديث والشرح المبسط",
                    badge = "٨ كتب",
                    icon = Icons.Default.AutoStories
                )
            }
            item { TarteelyHubGrid(items = books) }
            item { TarteelySectionLabel(title = "مزيد من السنة والسيرة") }
            item {
                TarteelyListCard(
                    title = "السيرة النبوية",
                    subtitle = "أحداث ومواقف السيرة العطرة مرتبة حسب العهد",
                    icon = Icons.Default.HistoryEdu,
                    accent = gold,
                    testTag = "sunnah_seerah",
                    onClick = { onOpenSub(MoreSub.HADITH_SEERAH) }
                )
            }
            item {
                TarteelyListCard(
                    title = "حديث اليوم",
                    subtitle = "حديث موثق مع شرحه وتطبيقه العملي",
                    icon = Icons.Default.WbSunny,
                    accent = primary,
                    testTag = "sunnah_daily",
                    onClick = { onOpenSub(MoreSub.HADITH_DAILY) }
                )
            }
            item {
                TarteelyListCard(
                    title = "كتب الحديث PDF",
                    subtitle = "نسخ PDF إضافية للمطالعة والرجوع",
                    icon = Icons.Default.PictureAsPdf,
                    accent = teal,
                    testTag = "sunnah_pdf",
                    onClick = { onOpenSub(MoreSub.HADITH_PDF) }
                )
            }
        }
    }
}

/**
 * شاشة مستقلة لعرض كتاب حديث واحد فقط (مع البحث والمفضلة وتوثيق الدرجة والمصدر).
 */
@Composable
fun HadithBookDetailScreen(
    bookId: String,
    viewModel: TarteeliViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val book = remember(bookId) { viewModel.hadithBooks.firstOrNull { it.id == bookId } }
    val allBookHadiths = remember(bookId) { viewModel.hadithRepo.getHadithsByBook(bookId) }
    val favorites by viewModel.favoriteHadiths.collectAsState()
    val favIds = remember(favorites) { favorites.map { it.hadithId }.toSet() }
    var query by remember { mutableStateOf("") }

    val filtered = remember(allBookHadiths, query) {
        val q = query.trim()
        if (q.isEmpty()) allBookHadiths
        else allBookHadiths.filter {
            it.matn.contains(q, true) || it.narrator.contains(q, true) ||
                it.explanation.contains(q, true) || it.chapterName.contains(q, true)
        }
    }

    Column(modifier = modifier.fillMaxSize().testTag("hadith_book_$bookId")) {
        TarteelyTopHeader(
            title = book?.title ?: "كتاب الحديث",
            subtitle = book?.author ?: "مصادر السنة النبوية",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (book != null) {
                item {
                    TarteelyCompactBanner(
                        title = book.title,
                        subtitle = book.description,
                        badge = "${allBookHadiths.size} حديث",
                        icon = Icons.Default.MenuBook
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث في متن الحديث أو الراوي أو الشرح...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hadith_book_search")
                )
            }
            item { ReadingSizeBar(label = "حجم خط الحديث") }

            if (filtered.isEmpty()) {
                item {
                    SectionEmptyState(
                        icon = Icons.Default.SearchOff,
                        title = "لا توجد نتائج مطابقة",
                        subtitle = "جرّب كلمة بحث أخرى."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { h ->
                    TarteelyHadithReaderCard(
                        hadith = h,
                        isFav = h.id in favIds,
                        onToggleFav = { viewModel.toggleHadithFavorite(h) },
                        onCopy = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("حديث", "${h.matn}\n\nالراوي: ${h.narrator}\nالمصدر: ${h.bookName} — ${h.grade}"))
                            Toast.makeText(context, "تم نسخ الحديث", Toast.LENGTH_SHORT).show()
                        },
                        onShare = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${h.matn}\n\nالراوي: ${h.narrator}\nالمصدر: ${h.bookName} (${h.hadithNumber}) — الدرجة: ${h.grade}")
                            }
                            context.startActivity(Intent.createChooser(send, "مشاركة الحديث"))
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TarteelyHadithReaderCard(
    hadith: HadithItem,
    isFav: Boolean,
    onToggleFav: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, if (isDark) gold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(shape = RoundedCornerShape(50), color = primary.copy(alpha = 0.12f)) {
                        Text(
                            text = hadith.grade,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = gold.copy(alpha = if (isDark) 0.2f else 0.15f)) {
                        Text(
                            text = "رقم ${hadith.hadithNumber}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) gold else Color(0xFF7A5A12),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Row {
                    IconButton(onClick = onToggleFav) {
                        Icon(
                            if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "مفضلة",
                            tint = if (isFav) gold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (hadith.chapterName.isNotBlank()) {
                Text(
                    hadith.chapterName,
                    fontSize = 11.5.sp,
                    color = primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = hadith.matn,
                fontFamily = TarteelySerifFont,
                fontSize = rsp(19f),
                lineHeight = rsp(34f),
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Text(
                text = "الراوي: ${hadith.narrator} • المصدر: ${hadith.bookName}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (hadith.explanation.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = primary.copy(alpha = if (isDark) 0.14f else 0.06f)
                ) {
                    Text(
                        text = "الشرح: ${hadith.explanation}",
                        fontSize = rsp(13f),
                        lineHeight = rsp(22f),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * شاشة مستقلة للسيرة النبوية، حديث اليوم، أو المفضلة.
 */
@Composable
fun HadithSeerahPage(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val list = viewModel.hadithRepo.seerahList
    var detail by remember { mutableStateOf<SeerahItem?>(null) }
    detail?.let { item ->
        BackHandler { detail = null }
        Column(Modifier.fillMaxSize()) {
            TarteelyTopHeader(title = item.title, subtitle = item.period, onBack = { detail = null })
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { ReadingSizeBar() }
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(item.summary, fontWeight = FontWeight.Bold, fontSize = rsp(15f), color = MaterialTheme.colorScheme.primary)
                            HorizontalDivider()
                            Text(item.storyContent, fontFamily = TarteelySerifFont, fontSize = rsp(18f), lineHeight = rsp(32f))
                        }
                    }
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        TarteelyTopHeader(title = "السيرة النبوية", subtitle = "أحداث ومواقف السيرة العطرة", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(list, key = { it.id }) { s ->
                TarteelyListCard(
                    title = s.title,
                    subtitle = "${s.period} • ${s.summary}",
                    icon = Icons.Default.HistoryEdu,
                    testTag = "seerah_item_${s.id}",
                    onClick = { detail = s }
                )
            }
        }
    }
}

@Composable
fun HadithDailyPage(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val hadith = viewModel.hadithOfTheDay
    val favs by viewModel.favoriteHadiths.collectAsState()
    val isFav = favs.any { it.hadithId == hadith.id }
    Column(Modifier.fillMaxSize()) {
        TarteelyTopHeader(title = "حديث اليوم", subtitle = hadith.bookName, onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { ReadingSizeBar() }
            item {
                TarteelyHadithReaderCard(
                    hadith = hadith,
                    isFav = isFav,
                    onToggleFav = { viewModel.toggleHadithFavorite(hadith) },
                    onCopy = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("حديث", "${hadith.matn}\n\n${hadith.bookName} — ${hadith.grade}"))
                        Toast.makeText(context, "تم النسخ", Toast.LENGTH_SHORT).show()
                    },
                    onShare = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${hadith.matn}\n\nالمصدر: ${hadith.bookName} — ${hadith.grade}")
                        }
                        context.startActivity(Intent.createChooser(send, "مشاركة"))
                    }
                )
            }
        }
    }
}

@Composable
fun HadithFavoritesPage(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val favs by viewModel.favoriteHadiths.collectAsState()
    Column(Modifier.fillMaxSize()) {
        TarteelyTopHeader(title = "الأحاديث المفضلة", subtitle = "${favs.size} حديث محفوظ", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (favs.isEmpty()) {
                item {
                    SectionEmptyState(
                        icon = Icons.Default.FavoriteBorder,
                        title = "لا توجد أحاديث محفوظة بعد",
                        subtitle = "اضغط على أيقونة القلب بجانب أي حديث لحفظه هنا."
                    )
                }
            } else {
                items(favs, key = { it.hadithId }) { f ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${f.bookName} • ${f.grade}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(f.narrator, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(f.matn, fontFamily = TarteelySerifFont, fontSize = rsp(17f), lineHeight = rsp(30f))
                        }
                    }
                }
            }
        }
    }
}
