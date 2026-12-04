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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel

private val Emerald = Color(0xFF0C4E3B)
private val Gold = Color(0xFFC9972C)

private data class Feature(val title: String, val icon: ImageVector, val action: () -> Unit)

private data class FeatureSection(val title: String, val features: List<Feature>)

@Composable
fun FeatureGrid(viewModel: TarteeliViewModel, onOpen: (MoreSub) -> Unit) {
    val context = LocalContext.current
    val sections = listOf(
        FeatureSection(
            "القرآن", listOf(
                Feature("المصحف", Icons.Default.MenuBook) { viewModel.setTab(AppNavTab.QURAN) },
                Feature("القراء والتلاوات", Icons.Default.Headphones) { viewModel.setTab(AppNavTab.AUDIO) },
                Feature("كل القراء", Icons.Default.Search) { onOpen(MoreSub.RECITERS) },
                Feature("التنزيلات", Icons.Default.Download) { onOpen(MoreSub.DOWNLOADS) },
                Feature("حفظ القرآن", Icons.Default.School) { onOpen(MoreSub.HIFZ) },
                Feature("الورد والختمة", Icons.Default.Bookmark) { onOpen(MoreSub.WIRD) },
                Feature("الإذاعات", Icons.Default.Radio) { onOpen(MoreSub.RADIO) }
            )
        ),
        FeatureSection(
            "الصلاة", listOf(
                Feature("مواقيت الصلاة", Icons.Default.Schedule) { viewModel.setTab(AppNavTab.ADHAN) },
                Feature("الأذان", Icons.Default.Campaign) { viewModel.setTab(AppNavTab.ADHAN) },
                Feature("القبلة", Icons.Default.Explore) { viewModel.openQibla() },
                Feature("مساجد قريبة", Icons.Default.LocationOn) { com.example.data.more.NearbyMosques.open(context) },
                Feature("متابعة الصلاة", Icons.Default.CheckCircle) { onOpen(MoreSub.PRAYER_TRACKER) },
                Feature("ويدجت الصلاة", Icons.Default.Widgets) { onOpen(MoreSub.WIDGET) },
                Feature("إعدادات المواقيت", Icons.Default.Tune) { viewModel.openPrayerSettings() }
            )
        ),
        FeatureSection(
            "الأذكار والدعاء", listOf(
                Feature("الأذكار", Icons.Default.Favorite) { viewModel.setTab(AppNavTab.AZKAR) },
                Feature("السبحة", Icons.Default.RadioButtonChecked) { onOpen(MoreSub.TASBEEH) },
                Feature("الأدعية", Icons.Default.FavoriteBorder) { onOpen(MoreSub.DUAS) },
                Feature("الصلاة على النبي", Icons.Default.AutoAwesome) { onOpen(MoreSub.SALAWAT) },
                Feature("أسماء الله الحسنى", Icons.Default.Star) { viewModel.openAsma() },
                Feature("الصيام", Icons.Default.NightsStay) { onOpen(MoreSub.FASTING) }
            )
        ),
        FeatureSection(
            "العلم والمعرفة", listOf(
                Feature("الحديث والسيرة", Icons.Default.AutoStories) { viewModel.setTab(AppNavTab.HADITH) },
                Feature("كتب الحديث PDF", Icons.Default.PictureAsPdf) { onOpen(MoreSub.HADITH_PDF) },
                Feature("المساعد", Icons.Default.Forum) { onOpen(MoreSub.ASSISTANT) },
                Feature("الأسئلة الدينية", Icons.Default.QuestionAnswer) { viewModel.setTab(AppNavTab.COMMUNITY) },
                Feature("الإحصائيات", Icons.Default.BarChart) { viewModel.setTab(AppNavTab.STATS) },
                Feature("التقويم الهجري", Icons.Default.CalendarMonth) { onOpen(MoreSub.CALENDAR) }
            )
        ),
        FeatureSection(
            "أدوات", listOf(
                Feature("مسجل الصوت", Icons.Default.Mic) { onOpen(MoreSub.RECORDER) },
                Feature("أدوات القارئ", Icons.Default.SettingsBackupRestore) { onOpen(MoreSub.TOOLS) }
            )
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
        sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(Gold, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    Text(section.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Emerald)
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
                                    Icon(f.icon, null, tint = Emerald, modifier = Modifier.size(30.dp))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    f.title,
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 15.sp,
                                    maxLines = 2
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
