package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel

private val Emerald: Color get() = com.example.ui.theme.Brand.primary
private val Gold: Color get() = com.example.ui.theme.GoldAccent

internal data class Feature(val title: String, val icon: ImageVector, val glyph: String? = null, val action: () -> Unit)

internal data class FeatureSection(val title: String, val features: List<Feature>)

@Composable
fun FeatureGrid(
    viewModel: TarteeliViewModel,
    onOpen: (MoreSub) -> Unit,
    showAssistant: Boolean = false,
    onOpenAssistant: () -> Unit = {},
    wallpaperScreen: com.example.data.theme.WallpaperScreen? = null
) {
    val context = LocalContext.current
    // لو فيه خلفية ورا الشبكة، لون اسم الأيقونة بيتحسب من سطوع الخلفية نفسها + ضل خفيف،
    // عشان الاسم ما يختفيش على خلفية فاتحة أو غامقة. من غير خلفية: نفس ألوان الثيم زي الأول.
    val onWallpaper = wallpaperScreen != null &&
        com.example.data.theme.WallpaperStore.selectedId(context, wallpaperScreen) != com.example.data.theme.WallpaperStore.DEFAULT_ID
    // السطوع الفعلي = سطوع صورة الخلفية بعد طبقة التعتيم اللي الشاشة بتحطها فوقها،
    // عشان اللون يتحسب من اللي العين شايفاه مش من الصورة الخام.
    val darkTheme = androidx.compose.foundation.isSystemInDarkTheme()
    val lightWallpaper = androidx.compose.runtime.remember(onWallpaper, wallpaperScreen, darkTheme) {
        if (!onWallpaper) false else {
            val lum = com.example.data.theme.WallpaperStore.luminance(context, wallpaperScreen!!)
            val scrim = com.example.data.theme.WallpaperStore.scrimFor(darkTheme)
            lum * (1.0 - scrim) > 0.42
        }
    }
    val labelColor = when {
        !onWallpaper -> MaterialTheme.colorScheme.onSurface
        lightWallpaper -> Color(0xFF0B231B)
        else -> Color.White
    }
    val labelShadow = if (onWallpaper) {
        androidx.compose.ui.graphics.Shadow(
            color = if (lightWallpaper) Color(0xCCFFFFFF) else Color(0xDD000000),
            offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
            blurRadius = 7f
        )
    } else null
    val sectionColor = if (onWallpaper) labelColor else Emerald
    val sections = listOf(
        FeatureSection(
            "القرآن", listOf(
                Feature("المصحف", Icons.Default.MenuBook) { viewModel.setTab(AppNavTab.QURAN) },
                Feature("القراء والتلاوات", Icons.Default.Headphones) { viewModel.setTab(AppNavTab.AUDIO) },
                Feature("المكتبة الإسلامية", Icons.Default.AutoStories) { onOpen(MoreSub.ISLAMIC_LIBRARY) },
                Feature("كل القراء", Icons.Default.Search) { onOpen(MoreSub.RECITERS) },
                Feature("التنزيلات", Icons.Default.Download) { onOpen(MoreSub.DOWNLOADS) },
                Feature("حفظ القرآن", Icons.Default.School) { onOpen(MoreSub.HIFZ) },
                Feature("الورد والختمة", Icons.Default.Bookmark) { onOpen(MoreSub.WIRD) },
                Feature("تدبرات قرآنية", Icons.Default.Lightbulb) { onOpen(MoreSub.TADABBUR) },
                Feature("الإذاعات", Icons.Default.Radio) { onOpen(MoreSub.RADIO) }
            )
        ),
        FeatureSection(
            "الصلاة", listOf(
                Feature("رمضان", Icons.Default.NightsStay) { onOpen(MoreSub.RAMADAN) },
                Feature("مواقيت الصلاة", Icons.Default.Schedule) { viewModel.setTab(AppNavTab.ADHAN) },
                Feature("الأذان", Icons.Default.Campaign) { viewModel.setTab(AppNavTab.ADHAN) },
                Feature("القبلة", Icons.Default.Explore) { viewModel.openQibla() },
                Feature("مساجد قريبة", Icons.Default.LocationOn) { com.example.data.more.NearbyMosques.open(context) },
                Feature("متابعة الصلاة", Icons.Default.CheckCircle) { onOpen(MoreSub.PRAYER_TRACKER) },
                Feature("الويدجت", Icons.Default.Widgets) { onOpen(MoreSub.WIDGET) },
                Feature("ساعة الصلاة", Icons.Default.Schedule) { onOpen(MoreSub.CLOCK) },
                Feature("إعدادات المواقيت", Icons.Default.Tune) { viewModel.openPrayerSettings() }
            )
        ),
        FeatureSection(
            "الأذكار والدعاء", listOf(
                Feature("الأذكار", Icons.Default.Favorite) { viewModel.setTab(AppNavTab.AZKAR) },
                Feature("الرقية الشرعية", Icons.Default.Spa) { onOpen(MoreSub.RUQYAH) },
                Feature("السبحة", Icons.Default.RadioButtonChecked) { onOpen(MoreSub.TASBEEH) },
                Feature("الأدعية", Icons.Default.FavoriteBorder) { onOpen(MoreSub.DUAS) },
                Feature("الصلاة على النبي", Icons.Default.AutoAwesome, glyph = "\uFDFA") { onOpen(MoreSub.SALAWAT) },
                Feature("أسماء الله الحسنى", Icons.Default.Star) { viewModel.openAsma() },
                Feature("الصيام", Icons.Default.NightsStay) { onOpen(MoreSub.FASTING) },
                Feature("قيام الليل", Icons.Default.Bedtime) { onOpen(MoreSub.QIYAM) },
                Feature("قضاء الفوائت", Icons.Default.Checklist) { onOpen(MoreSub.QADA) }
            )
        ),
        FeatureSection(
            "العلم والمعرفة", listOf(
                Feature("الحديث والسيرة", Icons.Default.AutoStories) { viewModel.setTab(AppNavTab.HADITH) },
                Feature("قصص الأنبياء والصحابة", Icons.Default.AutoStories) { onOpen(MoreSub.QISAS) },
                Feature("التابعون والعلماء", Icons.Default.HistoryEdu) { onOpen(MoreSub.SCHOLARS) },
                Feature("الأخلاق والآداب", Icons.Default.VolunteerActivism) { onOpen(MoreSub.AKHLAQ) },
                Feature("المناسبات الإسلامية", Icons.Default.EventAvailable) { onOpen(MoreSub.OCCASIONS) },
                Feature("زاد المسلم", Icons.Default.AutoAwesome) { onOpen(MoreSub.ZAD_AL_MUSLIM) },
                Feature("دليل الحج والعمرة", Icons.Default.Mosque) { onOpen(MoreSub.HAJJ) },
                Feature("الفقه الميسر", Icons.Default.Gavel) { onOpen(MoreSub.FIQH) },
                Feature("مشاركة الأجر", Icons.Default.Share) { onOpen(MoreSub.REWARD) },
                Feature("كتب الحديث PDF", Icons.Default.PictureAsPdf) { onOpen(MoreSub.HADITH_PDF) },
                Feature("المكتبة", Icons.Default.LocalLibrary) { onOpen(MoreSub.LIBRARY) },
                Feature("محاضرات وخطب", Icons.Default.Headphones) { onOpen(MoreSub.LECTURES) },
                Feature("الإحصائيات", Icons.Default.BarChart) { viewModel.setTab(AppNavTab.STATS) },
                Feature("التقويم الهجري", Icons.Default.CalendarMonth) { onOpen(MoreSub.CALENDAR) }
            )
        ),
        FeatureSection(
            if (showAssistant) "أدوات ومساعد ذكي" else "أدوات",
            (if (showAssistant) assistantGridEntries(onOpenAssistant) else emptyList()) + listOf(
                Feature("الخلفيات والمظهر", Icons.Default.Wallpaper) { onOpen(MoreSub.WALLPAPERS) },
                Feature("مسجل الصوت", Icons.Default.Mic) { onOpen(MoreSub.RECORDER) },
                Feature("أدوات القارئ", Icons.Default.SettingsBackupRestore) { onOpen(MoreSub.TOOLS) },
                Feature("تشخيص التنبيهات", Icons.Default.BugReport) { onOpen(MoreSub.DIAG) },
                Feature("تطبيقاتنا", Icons.Default.Apps) { onOpen(MoreSub.OUR_APPS) }
            )
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
        sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(Gold, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        section.title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            shadow = if (onWallpaper) androidx.compose.ui.graphics.Shadow(
                                color = if (lightWallpaper) Color(0xEEFFFFFF) else Color(0xEE000000),
                                offset = androidx.compose.ui.geometry.Offset(0f, 2f),
                                blurRadius = 9f
                            ) else labelShadow,
                            color = sectionColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f).height(1.dp).background(Gold.copy(alpha = 0.30f)))
                }
                section.features.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { f ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { f.action() }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier
                                        .size(66.dp)
                                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                                        .border(1.6.dp, Gold.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (f.glyph != null) Text(
                                        f.glyph,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold
                                    ) else Icon(f.icon, null, tint = Emerald, modifier = Modifier.size(30.dp))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    f.title,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        shadow = labelShadow,
                                        color = labelColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 15.sp
                                    ),
                                    maxLines = 2
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        SadaqaJariyaCard()
    }
}

private const val SHARE_PAGE = "https://github.com/ramadanaladwy100-glitch/tarteeli-downloads"
private const val SHARE_TEXT = "تطبيق ترتيلي: قرآن وأذان وأذكار ومواقيت الصلاة، مجاني. شاركه ليكون صدقة جارية لك ولنا.\n"

@Composable
fun SadaqaJariyaCard() {
    val context = LocalContext.current
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, Gold.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("sadaqa_card")
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("صدقة جارية", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Emerald)
            Text(
                "\"إذا مات الإنسان انقطع عنه عمله إلا من ثلاثة: إلا من صدقة جارية، أو علم يُنتفع به، أو ولد صالح يدعو له\" (رواه مسلم). " +
                    "لو التطبيق نفعك، شاركه مع أهلك وأصحابك، وكل من انتفع به يكون لك أجره بإذن الله.",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Button(
                onClick = {
                    try {
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, SHARE_TEXT + SHARE_PAGE)
                        }
                        context.startActivity(android.content.Intent.createChooser(send, "شارك ترتيلي"))
                    } catch (_: Exception) {
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                modifier = Modifier.fillMaxWidth().testTag("sadaqa_share_btn")
            ) {
                Icon(Icons.Default.Share, null)
                Spacer(Modifier.width(8.dp))
                Text("شارك التطبيق")
            }
        }
    }
}

