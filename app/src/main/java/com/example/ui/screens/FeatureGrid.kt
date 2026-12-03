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

private data class Feature(val title: String, val icon: ImageVector, val publicOk: Boolean = true, val action: () -> Unit)
@Composable
fun FeatureGrid(viewModel: TarteeliViewModel, onOpen: (MoreSub) -> Unit) {
    val features = listOf(
        Feature("المصحف", Icons.Default.MenuBook) { viewModel.setTab(AppNavTab.QURAN) },
        Feature("مواقيت الصلاة", Icons.Default.Schedule) { viewModel.setTab(AppNavTab.ADHAN) },
        Feature("الأذان", Icons.Default.Campaign) { viewModel.setTab(AppNavTab.ADHAN) },
        Feature("التنزيلات", Icons.Default.Download) { onOpen(MoreSub.DOWNLOADS) },
        Feature("الإذاعات", Icons.Default.Radio) { onOpen(MoreSub.RADIO) },
        Feature("القراء والتلاوات", Icons.Default.Headphones) { viewModel.setTab(AppNavTab.AUDIO) },
        Feature("كل القراء", Icons.Default.Search) { onOpen(MoreSub.RECITERS) },
        Feature("الأذكار", Icons.Default.Favorite) { viewModel.setTab(AppNavTab.AZKAR) },
        Feature("السبحة", Icons.Default.RadioButtonChecked) { onOpen(MoreSub.TASBEEH) },
        Feature("متابعة الصلاة", Icons.Default.CheckCircle) { onOpen(MoreSub.PRAYER_TRACKER) },
        Feature("الورد والختمة", Icons.Default.Bookmark) { onOpen(MoreSub.WIRD) },
        Feature("الصيام", Icons.Default.NightsStay) { onOpen(MoreSub.FASTING) },
        Feature("الأدعية", Icons.Default.FavoriteBorder) { onOpen(MoreSub.DUAS) },
        Feature("حفظ القرآن", Icons.Default.School) { onOpen(MoreSub.HIFZ) },
        Feature("الحديث والسيرة", Icons.Default.AutoStories) { viewModel.setTab(AppNavTab.HADITH) },
        Feature("الصلاة على النبي ﷺ", Icons.Default.Favorite) { onOpen(MoreSub.SALAWAT) },
        Feature("المساعد", Icons.Default.AutoAwesome) { onOpen(MoreSub.ASSISTANT) },
        Feature("كتب الحديث PDF", Icons.Default.PictureAsPdf, publicOk = false) { onOpen(MoreSub.HADITH_PDF) },
        Feature("القبلة", Icons.Default.Explore) { viewModel.openQibla() },
        Feature("أسماء الله الحسنى", Icons.Default.AutoAwesome) { viewModel.openAsma() },
        Feature("التقويم الهجري", Icons.Default.CalendarMonth) { onOpen(MoreSub.CALENDAR) },
        Feature("ويدجت الصلاة", Icons.Default.Widgets) { onOpen(MoreSub.WIDGET) },
        Feature("أدوات القارئ", Icons.Default.SettingsBackupRestore) { onOpen(MoreSub.TOOLS) },
        Feature("الإحصائيات", Icons.Default.BarChart) { viewModel.setTab(AppNavTab.STATS) },
        Feature("الأسئلة الدينية", Icons.Default.QuestionAnswer) { viewModel.setTab(AppNavTab.COMMUNITY) },
        Feature("إعدادات المواقيت", Icons.Default.Tune) { viewModel.openPrayerSettings() }
    ).filter { it.publicOk || !com.example.BuildConfig.PUBLIC_BUILD }
    val colors = listOf(Color(0xFF008A67), Color(0xFF286BE0), Color(0xFFC96A00), Color(0xFF8F3CCB), Color(0xFFD43276), Color(0xFF008BA8))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        features.chunked(3).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEachIndexed { col, f ->
                    val color = colors[(rowIndex * 3 + col) % colors.size]
                    Card(onClick = f.action, shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f).height(112.dp),
                        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.lerp(Color.White, color, 0.18f))) {
                        Column(Modifier.fillMaxSize().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(Modifier.size(44.dp).background(color.copy(alpha = 0.20f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                                Icon(f.icon, null, tint = color, modifier = Modifier.size(27.dp))
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(f.title, textAlign = TextAlign.Center, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
