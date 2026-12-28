package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.MoreStore
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.TarteeliViewModel

/**
 * مركز الإشعارات الموحّد: التحكم الكامل في تنبيهات الأذان والإقامة، الأذكار، الورد اليومي،
 * قيام الليل، الصيام، الصلاة على النبي، وتشخيص التنبيهات.
 */
@Composable
fun NotificationsCenterScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.prayerSettings.collectAsState()
    val azkarOn by viewModel.azkarRemindersEnabled.collectAsState()
    val primary = MaterialTheme.colorScheme.primary

    val wirdOn = remember { mutableStateOf(MoreStore.remEnabled(context, MoreStore.K_WIRD)) }
    val morningOn = remember { mutableStateOf(MoreStore.remEnabled(context, MoreStore.K_MORNING)) }
    val eveningOn = remember { mutableStateOf(MoreStore.remEnabled(context, MoreStore.K_EVENING)) }
    val sleepOn = remember { mutableStateOf(MoreStore.remEnabled(context, MoreStore.K_SLEEP)) }
    val fastingOn = remember { mutableStateOf(MoreStore.remEnabled(context, MoreStore.K_FASTING)) }

    SubScaffold("مركز الإشعارات", onBack) {
        // بطاقة ملخص سريعة
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = primary.copy(alpha = 0.1f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = primary)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "التنبيهات المحلية الذكية",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "تعمل محليًا على جهازك دون إنترنت وبأقل استهلاك للبطارية.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // تنبيهات الصلاة والأذان
        Text("الصلاة والأذان والإقامة", fontWeight = FontWeight.Bold, color = GoldAccent, fontSize = 14.sp)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("تفعيل تنبيهات الأذان", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("الأذان والإقامة والتذكير قبل الصلاة", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { viewModel.togglePrayerNotifications(it) },
                        modifier = Modifier.testTag("notif_master_adhan_switch")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = GoldAccent)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("تذكير أذكار بعد الصلاة", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("تنبيه لطيف بأذكار الصباح والمساء", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = azkarOn,
                        onCheckedChange = { viewModel.setAzkarRemindersEnabled(it) },
                        modifier = Modifier.testTag("notif_azkar_switch")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TextButton(
                    onClick = { viewModel.openPrayerSettings() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("notif_open_prayer_settings")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إعدادات الأذان والمؤذن والإقامة والموقع", fontWeight = FontWeight.Bold)
                }
            }
        }

        // قسم اختبار الأذان الحقيقي داخل الإعدادات
        com.example.ui.components.AdhanTestSection()

        // مواعيد التذكيرات اليومية القابلة للتعديل
        Text("التذكيرات اليومية والأسبوعية", fontWeight = FontWeight.Bold, color = GoldAccent, fontSize = 14.sp)
        ReminderRow("تذكير الورد اليومي والختمة", MoreStore.K_WIRD, wirdOn)
        ReminderRow("أذكار الصباح", MoreStore.K_MORNING, morningOn)
        ReminderRow("أذكار المساء", MoreStore.K_EVENING, eveningOn)
        ReminderRow("أذكار النوم", MoreStore.K_SLEEP, sleepOn)
        ReminderRow("تذكير الصيام (الاثنين/الخميس/الأيام البيض)", MoreStore.K_FASTING, fastingOn)

        // روابط التنبيهات الخاصة والتشخيص
        Text("تنبيهات إضافية وفحص الموثوقية", fontWeight = FontWeight.Bold, color = GoldAccent, fontSize = 14.sp)
        NotifNavCard(
            title = "منبه قيام الليل",
            subtitle = "ضبط منبه في الثلث الأخير من الليل",
            icon = Icons.Default.Bedtime,
            tag = "notif_open_qiyam",
            onClick = { viewModel.openMore(MoreSub.QIYAM.name) }
        )
        NotifNavCard(
            title = "الصلاة على النبي ﷺ",
            subtitle = "تذكير دوري بتسجيلات صوتية مختارة",
            icon = Icons.Default.Favorite,
            tag = "notif_open_salawat",
            onClick = { viewModel.openMore(MoreSub.SALAWAT.name) }
        )
        NotifNavCard(
            title = "تشخيص التنبيهات والأذان",
            subtitle = "تحقق من أذونات المنبه الدقيق وإعدادات البطارية",
            icon = Icons.Default.HealthAndSafety,
            tag = "notif_open_diag",
            onClick = { viewModel.openMore(MoreSub.DIAG.name) }
        )
    }
}

@Composable
private fun NotifNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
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
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
