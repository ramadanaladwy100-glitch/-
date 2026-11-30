package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.data.notifications.AdhanNotificationScheduler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.adhan.AdhanItem
import com.example.data.adhan.AdhanProvider
import com.example.data.model.PlayerState
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.viewmodel.TarteeliViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val playbackState by viewModel.playbackState.collectAsState()
    val prayerSettings by viewModel.prayerSettings.collectAsState()
    val azkarReminders by viewModel.azkarRemindersEnabled.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("adhan_screen")
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "الأذان",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
        ) {
            // Egyptian Adhan Hero Section
            item {
                Text(
                    text = "الأذان المصري 🇪🇬",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                )
            }

            items(AdhanProvider.egyptianAdhan) { adhan ->
                EgyptianAdhanCard(
                    adhan = adhan,
                    isPlayingThis = playbackState.audioUrl == adhan.audioUrl && playbackState.state == PlayerState.PLAYING,
                    onPlay = { viewModel.playAdhan(adhan) },
                    onToggle = { viewModel.togglePlayPause() }
                )
            }

            // World Adhan Section
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "الأذان من أنحاء العالم الإسلامي",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                )
            }

            items(AdhanProvider.worldAdhan) { adhan ->
                WorldAdhanRow(
                    adhan = adhan,
                    isPlayingThis = playbackState.audioUrl == adhan.audioUrl && playbackState.state == PlayerState.PLAYING,
                    onPlay = { viewModel.playAdhan(adhan) },
                    onToggle = { viewModel.togglePlayPause() }
                )
            }

            // Qibla Entry
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { viewModel.openQibla() }
                        .testTag("qibla_entry_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.10f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Explore, contentDescription = null, tint = GoldAccent)
                            Column {
                                Text("اتجاه القبلة", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "بوصلة تحدد اتجاه الكعبة من موقعك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = null, tint = EmeraldPrimary)
                    }
                }
            }

            // Notification Settings
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "التنبيهات",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تنبيهات الأذان", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "إشعار عند دخول وقت كل صلاة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prayerSettings.notificationsEnabled,
                                onCheckedChange = { viewModel.togglePrayerNotifications(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تذكير أذكار الصباح والمساء", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "تنبيه يومي بعد الفجر وبعد العصر",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = azkarReminders,
                                onCheckedChange = { viewModel.setAzkarRemindersEnabled(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                            )
                        }
                    }
                }
            }

            item {
                val context = LocalContext.current
                var revision by remember { mutableStateOf(0) }
                revision.let { }
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("اختار الصلوات اللي يشتغل لها الأذان", fontWeight = FontWeight.Bold)
                    listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").forEachIndexed { index, name ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name)
                            Switch(checked = com.example.data.notifications.NotificationPrefs.prayerEnabled(context, index), onCheckedChange = {
                                com.example.data.notifications.NotificationPrefs.setPrayerEnabled(context, index, it)
                                revision++
                                com.example.data.notifications.AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders)
                            })
                        }
                    }
                    Text("صوت الأذان (موجود داخل التطبيق)", fontWeight = FontWeight.Bold)
                    listOf("egypt" to "الأذان المصري", "tobar" to "نصر الدين طوبار").forEach { (id, title) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = com.example.data.notifications.NotificationPrefs.voice(context) == id, onClick = {
                                com.example.data.notifications.NotificationPrefs.setVoice(context, id); revision++
                                com.example.data.notifications.AdhanNotificationScheduler.ensureChannels(context)
                            })
                            Text(title)
                        }
                    }
                    Text("رفع صوت الإشعارات والسماح بالتنبيهات ضروري. بعض الأجهزة قد تقصر مدة صوت الإشعار.", style = MaterialTheme.typography.bodySmall)
                }
            }
            item { com.example.ui.components.SalawatSettingsCard() }

            // اختبار الأذان + استثناء البطارية
            item {
                val context = LocalContext.current
                val powerManager = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                var batteryIgnored by remember {
                    mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Button(
                            onClick = {
                                AdhanNotificationScheduler.scheduleTestAlarm(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("adhan_test_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("اختبار الأذان (يشتغل بعد 15 ثانية)", color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!batteryIgnored) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                                android.net.Uri.parse("package:${context.packageName}")
                                            )
                                        )
                                        batteryIgnored = true
                                    } catch (_: Exception) {
                                        try {
                                            context.startActivity(
                                                android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                            )
                                        } catch (_: Exception) {
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("battery_exemption_btn")
                            ) {
                                Text("السماح للتطبيق بالعمل في الخلفية (مهم لاشتغال الأذان)", color = EmeraldPrimary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "بعض الأجهزة توقف التنبيهات لتوفير البطارية. اضغط الزر واختر «السماح» حتى يصلك الأذان في وقته.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                "✓ التطبيق مستثنى من توفير البطارية، سيصلك الأذان في وقته إن شاء الله.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "تسجيلات الأذان من أرشيف الإنترنت (archive.org) بترخيص مجاني CC BY-NC-ND 4.0 وتُشغَّل عبر الإنترنت.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun EgyptianAdhanCard(
    adhan: AdhanItem,
    isPlayingThis: Boolean,
    onPlay: () -> Unit,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { if (isPlayingThis) onToggle() else onPlay() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldPrimary, EmeraldLight)))
                .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = adhan.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = adhan.muezzin,
                        style = MaterialTheme.typography.bodyMedium.copy(color = GoldLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { if (isPlayingThis) onToggle() else onPlay() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(GoldAccent, CircleShape)
                ) {
                    Icon(
                        imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlayingThis) "إيقاف" else "تشغيل",
                        tint = Color(0xFF2B1D00)
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldAdhanRow(
    adhan: AdhanItem,
    isPlayingThis: Boolean,
    onPlay: () -> Unit,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { if (isPlayingThis) onToggle() else onPlay() },
        color = if (isPlayingThis) EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GoldAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Campaign, contentDescription = null, tint = GoldAccent)
                }
                Column {
                    Text(
                        text = adhan.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${adhan.muezzin} • ${adhan.place}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = { if (isPlayingThis) onToggle() else onPlay() },
                modifier = Modifier
                    .size(38.dp)
                    .background(if (isPlayingThis) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant, CircleShape)
            ) {
                Icon(
                    imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "تشغيل",
                    tint = if (isPlayingThis) Color.White else EmeraldPrimary
                )
            }
        }
    }
}
