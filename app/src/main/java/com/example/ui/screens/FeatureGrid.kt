package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel

private data class Feature(val title: String, val icon: ImageVector, val action: () -> Unit)

private data class FeatureSection(val title: String, val color: Color, val features: List<Feature>)

@Composable
fun FeatureGrid(viewModel: TarteeliViewModel, onOpen: (MoreSub) -> Unit) {
    val sections = listOf(
        FeatureSection(
            "القرآن", Color(0xFF0C4E3B), listOf(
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
            "الصلاة", Color(0xFF286BE0), listOf(
                Feature("مواقيت الصلاة", Icons.Default.Schedule) { viewModel.setTab(AppNavTab.ADHAN) },
                Feature("الأذان", Icons.Default.Campaign) { viewModel.setTab(AppNavTab.ADHAN) },
                Feature("القبلة", Icons.Default.Explore) { viewModel.openQibla() },
                Feature("متابعة الصلاة", Icons.Default.CheckCircle) { onOpen(MoreSub.PRAYER_TRACKER) },
                Feature("ويدجت الصلاة", Icons.Default.Widgets) { onOpen(MoreSub.WIDGET) },
                Feature("إعدادات المواقيت", Icons.Default.Tune) { viewModel.openPrayerSettings() }
            )
        ),
        FeatureSection(
            "الأذكار والدعاء", Color(0xFF8F3CCB), listOf(
                Feature("الأذكار", Icons.Default.Favorite) { viewModel.setTab(AppNavTab.AZKAR) },
                Feature("السبحة", Icons.Default.RadioButtonChecked) { onOpen(MoreSub.TASBEEH) },
                Feature("الأدعية", Icons.Default.FavoriteBorder) { onOpen(MoreSub.DUAS) },
                Feature("الصلاة على النبي", Icons.Default.AutoAwesome) { onOpen(MoreSub.SALAWAT) },
                Feature("أسماء الله الحسنى", Icons.Default.Star) { viewModel.openAsma() },
                Feature("الصيام", Icons.Default.NightsStay) { onOpen(MoreSub.FASTING) }
            )
        ),
        FeatureSection(
            "العلم والمعرفة", Color(0xFFC96A00), listOf(
                Feature("الحديث والسيرة", Icons.Default.AutoStories) { viewModel.setTab(AppNavTab.HADITH) },
                Feature("كتب الحديث PDF", Icons.Default.PictureAsPdf) { onOpen(MoreSub.HADITH_PDF) },
                Feature("المساعد", Icons.Default.Forum) { onOpen(MoreSub.ASSISTANT) },
                Feature("الأسئلة الدينية", Icons.Default.QuestionAnswer) { viewModel.setTab(AppNavTab.COMMUNITY) },
                Feature("الإحصائيات", Icons.Default.BarChart) { viewModel.setTab(AppNavTab.STATS) },
                Feature("التقويم الهجري", Icons.Default.CalendarMonth) { onOpen(MoreSub.CALENDAR) }
            )
        ),
        FeatureSection(
            "أدوات", Color(0xFF008BA8), listOf(
                Feature("مسجل الصوت", Icons.Default.Mic) { onOpen(MoreSub.RECORDER) },
                Feature("أدوات القارئ", Icons.Default.SettingsBackupRestore) { onOpen(MoreSub.TOOLS) }
            )
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(8.dp)
                            .background(section.color, RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        section.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = section.color
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.weight(1f).height(1.dp)
                            .background(section.color.copy(alpha = 0.22f))
                    )
                }
                section.features.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { f ->
                            Card(
                                onClick = f.action,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f).height(102.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxSize().padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        Modifier.size(42.dp)
                                            .background(section.color.copy(alpha = 0.12f), RoundedCornerShape(13.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(f.icon, null, tint = section.color, modifier = Modifier.size(24.dp))
                                    }
                                    Spacer(Modifier.height(7.dp))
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
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
