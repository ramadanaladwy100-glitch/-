package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.viewmodel.TarteeliViewModel

/**
 * مركز قسم الصلاة:
 * ٧ بطاقات مستقلة لكل خدمة (مواقيت الصلاة، الأذان، المؤذنين، الإقامة، التنبيه قبل الصلاة، القبلة، إعدادات الصلاة)
 * مع الحفاظ الكامل على جميع إصلاحات الأذان والمنبهات v2.4 واختيار المؤذن الفوري v2.2.
 */
@Composable
fun PrayerHubScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit,
    onOpenSub: (MoreSub) -> Unit,
    modifier: Modifier = Modifier
) {
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val teal = if (isDark) Color(0xFF7AD6C5) else Color(0xFF146F68)

    val items = listOf(
        TarteelyHubItem(
            title = "مواقيت الصلاة",
            subtitle = "الجدول اليومي والعد التنازلي والتاريخ الهجري",
            icon = Icons.Default.Schedule,
            badge = prayerTimes.nextPrayerName,
            accent = primary,
            testTag = "prayer_hub_times",
            onClick = { onOpenSub(MoreSub.PRAYER_TIMES) }
        ),
        TarteelyHubItem(
            title = "الأذان",
            subtitle = "التشغيل لكل صلاة، الاختبار، والتشخيص",
            icon = Icons.Default.Campaign,
            accent = gold,
            testTag = "prayer_hub_adhan",
            onClick = { onOpenSub(MoreSub.ADHAN_CONTROL) }
        ),
        TarteelyHubItem(
            title = "المؤذنين",
            subtitle = "تعيين فوري، معاينة الصوت، واستيراد MP3",
            icon = Icons.Default.RecordVoiceOver,
            accent = teal,
            testTag = "prayer_hub_muezzins",
            onClick = { onOpenSub(MoreSub.MUEZZIN_PICKER) }
        ),
        TarteelyHubItem(
            title = "الإقامة",
            subtitle = "صوت الإقامة والمدة لكل صلاة وتجربتها",
            icon = Icons.Default.Alarm,
            accent = primary,
            testTag = "prayer_hub_iqama",
            onClick = { onOpenSub(MoreSub.IQAMA_CONTROL) }
        ),
        TarteelyHubItem(
            title = "التنبيه قبل الصلاة",
            subtitle = "تذكير ما قبل الأذان والدقائق لكل صلاة",
            icon = Icons.Default.NotificationsActive,
            accent = gold,
            testTag = "prayer_hub_pre",
            onClick = { onOpenSub(MoreSub.PRE_PRAYER_CONTROL) }
        ),
        TarteelyHubItem(
            title = "القبلة",
            subtitle = "بوصلة القبلة الدقيقة باتجاه الكعبة المشرفة",
            icon = Icons.Default.Explore,
            accent = teal,
            testTag = "prayer_hub_qibla",
            onClick = { viewModel.openQibla() }
        )
    )

    Column(modifier = modifier.fillMaxSize()) {
        TarteelyTopHeader(
            title = "الصلاة",
            subtitle = "${prayerTimes.nextPrayerName} • ${prayerTimes.timeRemainingFormatted}",
            onBack = onBack,
            onSearch = { onOpenSub(MoreSub.SEARCH) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = "الصلاة القادمة: ${prayerTimes.nextPrayerName}",
                    subtitle = "${prayerTimes.timeRemainingFormatted} • ${prayerTimes.locationName}",
                    badge = "٧ أقسام",
                    icon = Icons.Default.Mosque
                )
            }
            item { TarteelyHubGrid(items = items) }
            item {
                TarteelyListCard(
                    title = "إعدادات الصلاة وطريقة الحساب",
                    subtitle = "المدينة، المذهب، طريقة الحساب، والتصحيح الدقيق للدقائق",
                    icon = Icons.Default.Settings,
                    accent = gold,
                    testTag = "prayer_hub_settings",
                    onClick = { viewModel.openPrayerSettings() }
                )
            }
            item {
                TarteelyListCard(
                    title = "إعدادات أصوات الأذان المتقدمة",
                    subtitle = "مستويات صوت مستقلة، رفع مؤقت واستعادة، وتحسين أجهزة itel",
                    icon = Icons.Default.Tune,
                    accent = primary,
                    testTag = "prayer_hub_audio_settings",
                    onClick = { onOpenSub(MoreSub.ADHAN_AUDIO_SETTINGS) }
                )
            }
            item {
                TarteelyListCard(
                    title = "متابعة الصلوات اليومية",
                    subtitle = "سجّل صلواتك الخمس وتابع التزامك الأسبوعي والشهري",
                    icon = Icons.Default.CheckCircle,
                    accent = teal,
                    testTag = "prayer_hub_tracker",
                    onClick = { onOpenSub(MoreSub.PRAYER_TRACKER) }
                )
            }
            item { TarteelySectionLabel("أدوات الصلاة والتنبيهات") }
            item {
                TarteelyHubGrid(
                    items = listOf(
                        TarteelyHubItem(
                            title = "ساعة الصلاة",
                            subtitle = "ساعة عقارب والتاريخ والمواقيت",
                            icon = Icons.Default.Schedule,
                            accent = primary,
                            testTag = "prayer_hub_clock",
                            onClick = { onOpenSub(MoreSub.CLOCK) }
                        ),
                        TarteelyHubItem(
                            title = "ويدجت مواقيت الصلاة",
                            subtitle = "إضافة الويدجت للشاشة الرئيسية",
                            icon = Icons.Default.Widgets,
                            accent = gold,
                            testTag = "prayer_hub_widget",
                            onClick = { onOpenSub(MoreSub.WIDGET) }
                        ),
                        TarteelyHubItem(
                            title = "مركز الإشعارات",
                            subtitle = "إدارة الأذان والأذكار والمنبهات",
                            icon = Icons.Default.Notifications,
                            accent = teal,
                            testTag = "prayer_hub_notifications",
                            onClick = { onOpenSub(MoreSub.NOTIFICATIONS) }
                        ),
                        TarteelyHubItem(
                            title = "تشخيص التنبيهات",
                            subtitle = "فحص سبب تأخر أو فوات أي تنبيه",
                            icon = Icons.Default.BugReport,
                            accent = gold,
                            testTag = "prayer_hub_diag",
                            onClick = { onOpenSub(MoreSub.DIAG) }
                        )
                    ),
                    compact = true
                )
            }
        }
    }
}
