package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel

/**
 * مركز قسم القرآن الكريم:
 * يعرض ٩ بطاقات مستقلة تفتح كل خدمة في صفحتها الخاصة بدون تمرير طويل أو تكدس.
 */
@Composable
fun QuranHubScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit,
    onOpenSub: (MoreSub) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = androidx.compose.material3.MaterialTheme.colorScheme.background.red < 0.25f
    val emerald = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val gold = androidx.compose.material3.MaterialTheme.colorScheme.secondary
    val teal = if (isDark) Color(0xFF72CFC0) else Color(0xFF146F68)

    val items = listOf(
        TarteelyHubItem(
            title = "المصحف الشريف",
            subtitle = "تصفح الصفحات والآيات مع العلامات والخط العثماني",
            icon = Icons.Default.MenuBook,
            badge = "٦٠٤ ص",
            accent = emerald,
            testTag = "quran_hub_mushaf",
            onClick = { viewModel.setTab(AppNavTab.QURAN) }
        ),
        TarteelyHubItem(
            title = "التفسير",
            subtitle = "تفسير الآيات الميسّر ومصادره المعتمدة",
            icon = Icons.Default.AutoStories,
            accent = teal,
            testTag = "quran_hub_tafsir",
            onClick = { onOpenSub(MoreSub.QURAN_TAFSIR) }
        ),
        TarteelyHubItem(
            title = "أسباب النزول",
            subtitle = "الروايات الصحيحة والمعتبرة مع توثيق المصادر",
            icon = Icons.Default.HistoryEdu,
            accent = gold,
            testTag = "quran_hub_asbab",
            onClick = { onOpenSub(MoreSub.QURAN_ASBAB) }
        ),
        TarteelyHubItem(
            title = "إعراب القرآن",
            subtitle = "إعراب مبسط وواضح مرتبط بكل آية",
            icon = Icons.Default.School,
            accent = emerald,
            testTag = "quran_hub_irab",
            onClick = { onOpenSub(MoreSub.QURAN_IRAB) }
        ),
        TarteelyHubItem(
            title = "معاني الكلمات",
            subtitle = "تفسير المفردات وغريب القرآن بأسلوب ميسّر",
            icon = Icons.Default.Translate,
            accent = teal,
            testTag = "quran_hub_meanings",
            onClick = { onOpenSub(MoreSub.QURAN_MEANINGS) }
        ),
        TarteelyHubItem(
            title = "الاستماع",
            subtitle = "تلاوات قرآنية خاشعة بأصوات كبار القراء",
            icon = Icons.Default.Headphones,
            accent = gold,
            testTag = "quran_hub_audio",
            onClick = { onOpenSub(MoreSub.QURAN_AUDIO_HUB) }
        ),
        TarteelyHubItem(
            title = "إذاعات القرآن",
            subtitle = "بث مباشر لإذاعات القرآن الكريم على مدار الساعة",
            icon = Icons.Default.Radio,
            badge = "مباشر",
            accent = emerald,
            testTag = "quran_hub_radio",
            onClick = { onOpenSub(MoreSub.RADIO) }
        ),
        TarteelyHubItem(
            title = "الختمات",
            subtitle = "وردك اليومي ومتابعة تقدمك في الختمة",
            icon = Icons.Default.Checklist,
            accent = teal,
            testTag = "quran_hub_khatma",
            onClick = { onOpenSub(MoreSub.WIRD) }
        ),
        TarteelyHubItem(
            title = "التحفيظ",
            subtitle = "تكرار الآيات وخطة مراجعة وحفظ منظمة",
            icon = Icons.Default.Psychology,
            accent = gold,
            testTag = "quran_hub_hifz",
            onClick = { onOpenSub(MoreSub.HIFZ) }
        )
    )

    Column(modifier = modifier.fillMaxSize()) {
        TarteelyTopHeader(
            title = "القرآن الكريم",
            subtitle = "اقرأ، تدبّر، استمع، واحفظ في أقسام منظّمة",
            onBack = onBack,
            onSearch = { onOpenSub(MoreSub.SEARCH) },
            onFavorites = { onOpenSub(MoreSub.FAVORITES) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = "بوابة كتاب الله",
                    subtitle = "اختر الخدمة المطلوبة للانتقال إليها مباشرةً في صفحة مستقلة هادئة",
                    badge = "٩ أقسام",
                    icon = Icons.Default.MenuBook
                )
            }
            item { TarteelyHubGrid(items = items) }
            item {
                TarteelyListCard(
                    title = "استوديو تسجيل التلاوة (مسجل الصوت)",
                    subtitle = "سجّل تلاوتك بجودة احترافية مع إزالة الضوضاء والصدى والمقارنة A/B",
                    icon = Icons.Default.Mic,
                    accent = gold,
                    testTag = "quran_hub_recorder",
                    onClick = { onOpenSub(MoreSub.RECORDER) }
                )
            }
            item {
                TarteelyHubGrid(
                    items = listOf(
                        TarteelyHubItem(
                            title = "كل القراء",
                            subtitle = "بحث واستماع لجميع القرّاء",
                            icon = Icons.Default.PersonSearch,
                            accent = emerald,
                            testTag = "quran_hub_reciters",
                            onClick = { onOpenSub(MoreSub.RECITERS) }
                        ),
                        TarteelyHubItem(
                            title = "التنزيلات",
                            subtitle = "السور المحمّلة بدون إنترنت",
                            icon = Icons.Default.Download,
                            accent = teal,
                            testTag = "quran_hub_downloads",
                            onClick = { onOpenSub(MoreSub.DOWNLOADS) }
                        )
                    ),
                    compact = true
                )
            }
            item {
                TarteelyListCard(
                    title = "فوائد وتدبرات قرآنية",
                    subtitle = "وقفات إيمانية وتطبيقات عملية مع آيات الكتاب",
                    icon = Icons.Default.Lightbulb,
                    accent = gold,
                    testTag = "quran_hub_tadabbur",
                    onClick = { onOpenSub(MoreSub.TADABBUR) }
                )
            }
        }
    }
}
