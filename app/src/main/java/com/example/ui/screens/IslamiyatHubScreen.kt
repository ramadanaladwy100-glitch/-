package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.TarteelySerifFont
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel

/**
 * مركز قسم الإسلاميات:
 * أسماء الله الحسنى، رمضان، التقويم الهجري، المناسبات الإسلامية، مواسم الطاعات
 * + مدخل نظيف لجميع الأدوات الإسلامية الأخرى دون تكديس.
 */
@Composable
fun IslamiyatHubScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit,
    onOpenSub: (MoreSub) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val teal = if (isDark) Color(0xFF7AD6C5) else Color(0xFF146F68)

    val mainItems = listOf(
        TarteelyHubItem(
            title = "أسماء الله الحسنى",
            subtitle = "الأسماء الحسنى ومعانيها الروحانية",
            icon = Icons.Default.AutoAwesome,
            badge = "٩٩",
            accent = gold,
            testTag = "islamiyat_asma",
            onClick = { viewModel.openAsma() }
        ),
        TarteelyHubItem(
            title = "رمضان",
            subtitle = "الإمساكية وعداد الأيام وورد الختمة",
            icon = Icons.Default.NightsStay,
            accent = primary,
            testTag = "islamiyat_ramadan",
            onClick = { onOpenSub(MoreSub.RAMADAN) }
        ),
        TarteelyHubItem(
            title = "التقويم الهجري",
            subtitle = "الأشهر والأيام الهجرية والميلادية",
            icon = Icons.Default.CalendarMonth,
            accent = teal,
            testTag = "islamiyat_calendar",
            onClick = { onOpenSub(MoreSub.CALENDAR) }
        ),
        TarteelyHubItem(
            title = "المناسبات الإسلامية",
            subtitle = "الأيام الفاضلة والمناسبات الموثقة",
            icon = Icons.Default.EventAvailable,
            accent = gold,
            testTag = "islamiyat_occasions",
            onClick = { onOpenSub(MoreSub.OCCASIONS) }
        ),
        TarteelyHubItem(
            title = "مواسم الطاعات",
            subtitle = "دليل مواسم الخير والأعمال المستحبة",
            icon = Icons.Default.EventNote,
            accent = primary,
            testTag = "islamiyat_seasons",
            onClick = { onOpenSub(MoreSub.SEASONS_OBEDIENCE) }
        ),
        TarteelyHubItem(
            title = "الدعاء الجامع",
            subtitle = "أدعية قرآنية ونبوية بمصادرها",
            icon = Icons.Default.Favorite,
            accent = teal,
            testTag = "islamiyat_duas",
            onClick = { onOpenSub(MoreSub.DUAS) }
        )
    )

    val libraryItems = listOf(
        TarteelyHubItem("المكتبة الإسلامية", "١٥ كتاباً للقراءة الداخلية", Icons.Default.LibraryBooks, accent = primary, testTag = "isl_lib", onClick = { onOpenSub(MoreSub.ISLAMIC_LIBRARY) }),
        TarteelyHubItem("الفقه الميسر", "أبواب الفقه بشرح مبسّط", Icons.Default.Gavel, accent = teal, testTag = "isl_fiqh", onClick = { onOpenSub(MoreSub.FIQH) }),
        TarteelyHubItem("دليل الحج والعمرة", "خطوات المناسك ومتابعتها", Icons.Default.Mosque, accent = gold, testTag = "isl_hajj", onClick = { onOpenSub(MoreSub.HAJJ) }),
        TarteelyHubItem("زاد المسلم", "خطة العبادة اليومية وفتاوى موثقة", Icons.Default.MenuBook, accent = primary, testTag = "isl_zad", onClick = { onOpenSub(MoreSub.ZAD_AL_MUSLIM) }),
        TarteelyHubItem("الأخلاق والآداب", "السمت الإسلامي من الكتاب والسنة", Icons.Default.VolunteerActivism, accent = teal, testTag = "isl_akhlaq", onClick = { onOpenSub(MoreSub.AKHLAQ) }),
        TarteelyHubItem("التابعون والعلماء", "سير الأئمة الأعلام ودروسهم", Icons.Default.HistoryEdu, accent = gold, testTag = "isl_scholars", onClick = { onOpenSub(MoreSub.SCHOLARS) })
    )

    val worshipTools = listOf(
        TarteelyHubItem("تذكير الصيام", "الاثنين والخميس والأيام البيض", Icons.Default.Brightness3, accent = teal, testTag = "isl_fasting", onClick = { onOpenSub(MoreSub.FASTING) }),
        TarteelyHubItem("قيام الليل", "منبه الثلث الأخير من الليل", Icons.Default.Bedtime, accent = primary, testTag = "isl_qiyam", onClick = { onOpenSub(MoreSub.QIYAM) }),
        TarteelyHubItem("قضاء الفوائت", "متابعة الصيام والصلوات الفائتة", Icons.Default.Checklist, accent = gold, testTag = "isl_qada", onClick = { onOpenSub(MoreSub.QADA) }),
        TarteelyHubItem("الإحصائيات", "تقدمك في القراءة والأذكار والصلاة", Icons.Default.Analytics, accent = primary, testTag = "isl_stats", onClick = { viewModel.setTab(AppNavTab.STATS) }),
        TarteelyHubItem("الصلاة على النبي", "تذكير دوري بالصلاة على النبي ﷺ", Icons.Default.FavoriteBorder, accent = gold, testTag = "isl_salawat", onClick = { onOpenSub(MoreSub.SALAWAT) }),
        TarteelyHubItem("الإعدادات والتخصيص", "المظهر، الخطوط، الخلفيات، الويدجت", Icons.Default.Tune, accent = teal, testTag = "isl_customize", onClick = { onOpenSub(MoreSub.CUSTOMIZE) })
    )

    Column(modifier = modifier.fillMaxSize().testTag("islamiyat_hub_screen")) {
        TarteelyTopHeader(
            title = "الإسلاميات",
            subtitle = "معرفة، مواسم طاعة، وأدوات عبادة يومية",
            onBack = onBack,
            onSearch = { onOpenSub(MoreSub.SEARCH) },
            onFavorites = { onOpenSub(MoreSub.FAVORITES) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = "بستان المعرفة والإيمان",
                    subtitle = "كل قسم مستقل يوصلك لمحتواه مباشرة في واجهة هادئة ومنظمة",
                    badge = "متكامل",
                    icon = Icons.Default.Star
                )
            }
            item { TarteelySectionLabel("الأقسام الأساسية") }
            item { TarteelyHubGrid(items = mainItems) }
            item { TarteelySectionLabel("المكتبة والفقه والأخلاق") }
            item { TarteelyHubGrid(items = libraryItems, compact = true) }
            item { TarteelySectionLabel("العبادات والأدوات") }
            item { TarteelyHubGrid(items = worshipTools, compact = true) }
            item { TarteelySectionLabel("المكتبة والمظهر والدليل") }
            item {
                TarteelyHubGrid(
                    items = listOf(
                        TarteelyHubItem("المكتبة العامة", "كتب إسلامية مجانية بمصادرها", Icons.Default.MenuBook, accent = primary, testTag = "isl_library_pdf", onClick = { onOpenSub(MoreSub.LIBRARY) }),
                        TarteelyHubItem("محاضرات وخطب", "روابط رسمية للمشايخ والعلماء", Icons.Default.Headphones, accent = gold, testTag = "isl_lectures", onClick = { onOpenSub(MoreSub.LECTURES) }),
                        TarteelyHubItem("مشاركة الأجر", "نصوص قصيرة موثقة للمشاركة", Icons.Default.Share, accent = teal, testTag = "isl_reward", onClick = { onOpenSub(MoreSub.REWARD) }),
                        TarteelyHubItem("الخطوط", "خط التطبيق وخط نص المصحف", Icons.Default.TextFields, accent = primary, testTag = "isl_fonts", onClick = { onOpenSub(MoreSub.FONTS) }),
                        TarteelyHubItem("الخلفيات والمظهر", "خلفيات جاهزة أو من جهازك", Icons.Default.Wallpaper, accent = gold, testTag = "isl_wallpapers", onClick = { onOpenSub(MoreSub.WALLPAPERS) }),
                        TarteelyHubItem("دليل الاستخدام", "شرح مبسّط لكل قسم بالتطبيق", Icons.Default.HelpOutline, accent = teal, testTag = "isl_guide", onClick = { onOpenSub(MoreSub.GUIDE) }),
                        TarteelyHubItem("تطبيقاتنا", "تطبيقات أخرى من نفس المطوّر", Icons.Default.Apps, accent = primary, testTag = "isl_our_apps", onClick = { onOpenSub(MoreSub.OUR_APPS) })
                    ),
                    compact = true
                )
            }
            item {
                TarteelyListCard(
                    title = "أدوات القارئ والنسخ الاحتياطي",
                    subtitle = "المؤقت، النسخ الاحتياطي، حجم الخط، وإعدادات القراءة",
                    icon = Icons.Default.SettingsBackupRestore,
                    testTag = "isl_more_legacy",
                    onClick = { onOpenSub(MoreSub.TOOLS) }
                )
            }
        }
    }
}

private data class ObedienceSeason(
    val title: String,
    val period: String,
    val deeds: String,
    val reference: String,
    val targetSub: MoreSub?
)

/**
 * شاشة مستقلة لمواسم الطاعات والأيام الفاضلة على مدار العام الهجري.
 */
@Composable
fun SeasonsOfObedienceScreen(
    onBack: () -> Unit,
    onOpenSub: (MoreSub) -> Unit
) {
    val seasons = listOf(
        ObedienceSeason(
            title = "شهر رمضان المبارك",
            period = "١ – ٣٠ رمضان",
            deeds = "الصيام، قيام الليل، ختم القرآن، الصدقة، وتحرّي ليلة القدر في العشر الأواخر.",
            reference = "سورة البقرة: ١٨٣–١٨٥ • متفق عليه",
            targetSub = MoreSub.RAMADAN
        ),
        ObedienceSeason(
            title = "عشر ذي الحجة",
            period = "١ – ١٠ ذي الحجة",
            deeds = "أحب أيام العمل الصالح إلى الله: التكبير والتهليل والتحميد وصيام يوم عرفة لغير الحاج.",
            reference = "صحيح البخاري (٩٦٩) وصحيح مسلم (١١٦٢)",
            targetSub = MoreSub.HAJJ
        ),
        ObedienceSeason(
            title = "يوم عاشوراء وشهر الله المحرم",
            period = "شهر محرم (خصوصًا التاسع والعاشر)",
            deeds = "أفضل الصيام بعد رمضان شهر الله المحرم، وصيام عاشوراء يكفّر السنة الماضية.",
            reference = "صحيح مسلم (١١٦٢ – ١١٦٣)",
            targetSub = MoreSub.FASTING
        ),
        ObedienceSeason(
            title = "ست من شوال",
            period = "شهر شوال",
            deeds = "من صام رمضان ثم أتبعه ستًا من شوال كان كصيام الدهر.",
            reference = "صحيح مسلم (١١٦٤)",
            targetSub = MoreSub.FASTING
        ),
        ObedienceSeason(
            title = "الاثنين والخميس والأيام البيض",
            period = "أسبوعياً وشهرياً (١٣، ١٤، ١٥)",
            deeds = "تُعرض الأعمال يومي الاثنين والخميس، وصيام ثلاثة أيام من كل شهر كصيام الدهر.",
            reference = "صحيح البخاري (١٩٨١) • سنن الترمذي (٧٤٧)",
            targetSub = MoreSub.FASTING
        ),
        ObedienceSeason(
            title = "الثلث الأخير من الليل",
            period = "كل ليلة",
            deeds = "وقت النزول الإلهي وإجابة الدعاء والاستغفار وصلاة الوتر.",
            reference = "صحيح البخاري (١١٤٥) وصحيح مسلم (٧٥٨)",
            targetSub = MoreSub.QIYAM
        ),
        ObedienceSeason(
            title = "يوم الجمعة وساعة الاستجابة",
            period = "أسبوعياً",
            deeds = "قراءة سورة الكهف، الإكثار من الصلاة على النبي ﷺ، التبكير للجمعة، وتحرّي ساعة الدعاء.",
            reference = "صحيح البخاري (٨٨١) وصحيح مسلم (٨٥٢)",
            targetSub = MoreSub.SALAWAT
        )
    )

    Column(Modifier.fillMaxSize()) {
        TarteelyTopHeader(title = "مواسم الطاعات", subtitle = "نفحات الخير والأيام الفاضلة", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(seasons) { s ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(s.title, fontFamily = TarteelySerifFont, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)) {
                                Text(s.period, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Text(s.deeds, fontSize = 13.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("المصدر: ${s.reference}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (s.targetSub != null) {
                            TextButton(
                                onClick = { onOpenSub(s.targetSub) },
                                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                            ) {
                                Text("افتح القسم", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
