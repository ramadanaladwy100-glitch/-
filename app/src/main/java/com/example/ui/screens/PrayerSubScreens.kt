package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.adhan.AdhanDownloadStatus
import com.example.data.adhan.AdhanProvider
import com.example.data.model.PlayerState
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.IqamaAudio
import com.example.data.notifications.NotificationPrefs
import com.example.ui.components.*
import com.example.ui.theme.TarteelySerifFont
import com.example.ui.viewmodel.TarteeliViewModel

private val PrayerNames = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

/** ١) صفحة مواقيت الصلاة المستقلة */
@Composable
fun PrayerTimesDetailScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQibla: () -> Unit
) {
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Column(Modifier.fillMaxSize().testTag("prayer_times_detail_screen")) {
        TarteelyTopHeader(
            title = "مواقيت الصلاة",
            subtitle = prayerTimes.locationName,
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, "إعدادات الصلاة", tint = Color(0xFFFFFBF2))
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = prayerTimes.nextPrayerName,
                    subtitle = "${prayerTimes.timeRemainingFormatted} • ${prayerTimes.hijriDateFormatted} • ${prayerTimes.gregorianDateFormatted}",
                    badge = "القادمة",
                    icon = Icons.Default.Schedule
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        prayerTimes.allPrayers.forEachIndexed { idx, p ->
                            val isNext = p.isNext || p.nameArabic == prayerTimes.nextPrayerName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isNext) primary.copy(alpha = 0.10f) else Color.Transparent)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        imageVector = when (p.nameArabic) {
                                            "الفجر" -> Icons.Default.WbTwilight
                                            "الشروق" -> Icons.Default.WbSunny
                                            "الظهر" -> Icons.Default.LightMode
                                            "العصر" -> Icons.Default.WbCloudy
                                            "المغرب" -> Icons.Default.Nightlight
                                            else -> Icons.Default.NightsStay
                                        },
                                        contentDescription = null,
                                        tint = if (isNext) gold else primary
                                    )
                                    Text(
                                        p.nameArabic,
                                        fontFamily = TarteelySerifFont,
                                        fontSize = 18.sp,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isNext) primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    p.timeFormatted,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isNext) primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (idx < prayerTimes.allPrayers.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "طريقة الحساب: ${prayerTimes.calculationMethodName}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            item {
                TarteelyListCard(
                    title = "اتجاه القبلة",
                    subtitle = "افتح بوصلة القبلة الدقيقة لموقعك الحالي",
                    icon = Icons.Default.Explore,
                    accent = gold,
                    testTag = "prayer_times_open_qibla",
                    onClick = onOpenQibla
                )
            }
        }
    }
}

/** ٢) صفحة التحكم في الأذان والاختبار والتشخيص (تحافظ على جميع إصلاحات v2.4 بالكامل) */
@Composable
fun AdhanControlScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit,
    onOpenDiag: () -> Unit,
    onOpenAudioSettings: () -> Unit
) {
    val context = LocalContext.current
    val prayerSettings by viewModel.prayerSettings.collectAsState()
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val azkarReminders by viewModel.azkarRemindersEnabled.collectAsState()
    val prefsRevision by NotificationPrefs.revision.collectAsState()
    val primary = MaterialTheme.colorScheme.primary

    Column(Modifier.fillMaxSize().testTag("adhan_control_screen")) {
        TarteelyTopHeader(title = "الأذان", subtitle = "تفعيل الأذان لكل صلاة واختباره وتشخيصه", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { AlarmAccessCard() }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("تنبيهات الأذان", fontWeight = FontWeight.ExtraBold)
                                Text("تشغيل الأذان التلقائي في وقت كل صلاة", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prayerSettings.notificationsEnabled,
                                onCheckedChange = { viewModel.togglePrayerNotifications(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = primary)
                            )
                        }
                        HorizontalDivider()
                        prefsRevision.let { }
                        listOf(prayerTimes.fajr, prayerTimes.dhuhr, prayerTimes.asr, prayerTimes.maghrib, prayerTimes.isha)
                            .forEachIndexed { idx, p ->
                                var enabled by remember(prefsRevision, idx) { mutableStateOf(NotificationPrefs.prayerEnabled(context, idx)) }
                                val voiceName = remember(prefsRevision, idx) { NotificationPrefs.voiceTitleFor(context, idx) }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${p.nameArabic} • ${p.timeFormatted}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("المؤذن: $voiceName", fontSize = 11.sp, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = {
                                            enabled = it
                                            NotificationPrefs.setPrayerEnabled(context, idx, it)
                                            AdhanNotificationScheduler.scheduleAll(context, prayerTimes, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = primary)
                                    )
                                }
                                if (idx < 4) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            }
                    }
                }
            }
            item { AdhanTestSection() }
            item {
                var fullScreen by remember { mutableStateOf(NotificationPrefs.isFullScreenAdhanEnabled(context)) }
                var silentOn by remember { mutableStateOf(com.example.data.notifications.SilentDuringPrayer.enabled(context)) }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("شاشة الأذان الكاملة", fontWeight = FontWeight.Bold)
                                Text("عرض شاشة الأذان فوق القفل", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = fullScreen, onCheckedChange = { fullScreen = it; NotificationPrefs.setFullScreenAdhanEnabled(context, it) })
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("الوضع الصامت أثناء الصلاة", fontWeight = FontWeight.Bold)
                                Text("كتم الإشعارات وقت الصلاة ثم إعادتها", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = silentOn, onCheckedChange = { silentOn = it; com.example.data.notifications.SilentDuringPrayer.setEnabled(context, it) })
                        }
                    }
                }
            }
            item {
                TarteelyListCard(
                    title = "تشخيص التنبيهات والأذان",
                    subtitle = "اعرف حالة المواعيد المجدولة وأي تنبيه تأخر أو فاته الوقت",
                    icon = Icons.Default.BugReport,
                    testTag = "adhan_control_diag",
                    onClick = onOpenDiag
                )
            }
            item {
                TarteelyListCard(
                    title = "إعدادات أصوات الأذان",
                    subtitle = "مستويات صوت مستقلة ورفع مؤقت واستعادة مستوى الصوت",
                    icon = Icons.Default.Tune,
                    testTag = "adhan_control_audio_settings",
                    onClick = onOpenAudioSettings
                )
            }
        }
    }
}

/** ٣) صفحة اختيار المؤذنين المستقلة (تحفظ التعيين فوراً عند الضغط على الدائرة أو الاسم) */
@Composable
fun MuezzinPickerScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val playbackState by viewModel.playbackState.collectAsState()
    val customVoices by viewModel.customAdhanVoices.collectAsState()
    val downloadStatuses by viewModel.adhanDownloadStatuses.collectAsState()
    val prefsRevision by NotificationPrefs.revision.collectAsState()
    var localRev by remember { mutableIntStateOf(0) }
    var prayerPicker by remember { mutableStateOf<Int?>(null) }

    val selectedVoiceId = remember(prefsRevision, localRev) { NotificationPrefs.voice(context) }
    val perPrayerEnabled = remember(prefsRevision, localRev) { NotificationPrefs.perPrayerVoiceEnabled(context) }
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    val pickAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = try {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                }
            } catch (_: Exception) { null }
            val added = viewModel.addAdhanVoiceFromUri(uri, name, selectImmediately = false)
            if (added != null) {
                localRev++
                Toast.makeText(context, "تمت إضافة «${added.title}» — اضغط على اسمه أو الدائرة لتعيينه.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(Modifier.fillMaxSize().testTag("muezzin_picker_screen")) {
        TarteelyTopHeader(title = "المؤذنين", subtitle = "اضغط على الاسم أو الدائرة للتعيين الفوري", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("مؤذن مختلف لكل صلاة", fontWeight = FontWeight.Bold)
                                Text("تخصيص صوت مستقل لكل صلاة من الصلوات الخمس", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = perPrayerEnabled,
                                onCheckedChange = {
                                    NotificationPrefs.setPerPrayerVoiceEnabled(context, it)
                                    localRev++
                                    AdhanNotificationScheduler.ensureChannels(context)
                                }
                            )
                        }
                        if (perPrayerEnabled) {
                            PrayerNames.forEachIndexed { idx, pName ->
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                val currentTitle = remember(prefsRevision, localRev, customVoices) {
                                    NotificationPrefs.voiceTitleFor(context, idx)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { prayerPicker = idx }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pName, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(currentTitle, color = primary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Icon(Icons.Default.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { TarteelySectionLabel("المؤذن الأساسي", trailing = "معاينة فورية دون تعيين") }

            item {
                val allVoices = remember(customVoices) {
                    NotificationPrefs.selectableVoices(context).map { (id, title) -> Triple(id, title, false) } +
                        customVoices.map { Triple(it.id, it.title, true) }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        allVoices.forEachIndexed { idx, (id, title, isCustom) ->
                            val selected = selectedVoiceId == id
                            val playingUrl = if (isCustom) customVoices.firstOrNull { it.id == id }?.path else "raw://${NotificationPrefs.rawForVoice(context, id)}"
                            val playingThis = playbackState.audioUrl == playingUrl && playbackState.state == PlayerState.PLAYING
                            val selectNow = {
                                NotificationPrefs.setVoice(context, id)
                                localRev++
                                AdhanNotificationScheduler.ensureChannels(context)
                                Toast.makeText(context, "تم تعيين المؤذن: $title", Toast.LENGTH_SHORT).show()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectNow() }
                                    .background(if (selected) primary.copy(alpha = 0.09f) else Color.Transparent)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("muezzin_row_${id.replace(":", "_")}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = selectNow,
                                    modifier = Modifier.testTag("muezzin_circle_${id.replace(":", "_")}")
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "تعيين $title",
                                        tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    title,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isCustom) {
                                    IconButton(onClick = { viewModel.removeCustomAdhanVoice(id); localRev++ }) {
                                        Icon(Icons.Default.DeleteOutline, "حذف")
                                    }
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (playingThis) viewModel.togglePlayPause() else viewModel.previewAdhanVoice(id)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (playingThis) primary else gold.copy(alpha = 0.16f),
                                        contentColor = if (playingThis) Color.White else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(if (playingThis) Icons.Default.Stop else Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (playingThis) "إيقاف" else "معاينة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (idx < allVoices.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pickAudioLauncher.launch(arrayOf("audio/*")) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Add, null, tint = primary)
                            Text("أضف صوت أذان من هاتفك (MP3)", fontWeight = FontWeight.Bold, color = primary)
                        }
                    }
                }
            }

            item { TarteelySectionLabel("تحميل مؤذنين من الإنترنت") }
            item {
                val allOnline = remember { AdhanProvider.egyptianAdhan + AdhanProvider.worldAdhan }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allOnline.forEach { adhan ->
                        val status = downloadStatuses[adhan.id]
                            ?: if (viewModel.adhanVoiceManager.isDownloaded(adhan.id)) AdhanDownloadStatus.Downloaded else AdhanDownloadStatus.NotDownloaded
                        val playingThis = playbackState.audioUrl == adhan.audioUrl && playbackState.state == PlayerState.PLAYING
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(adhan.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(adhan.place, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    if (playingThis) viewModel.togglePlayPause() else viewModel.previewAdhanUrl(adhan.audioUrl, adhan.title)
                                }) {
                                    Icon(if (playingThis) Icons.Default.Stop else Icons.Default.PlayArrow, "تجربة", tint = gold)
                                }
                                when (status) {
                                    is AdhanDownloadStatus.Downloaded -> Icon(Icons.Default.CheckCircle, "محمّل", tint = primary, modifier = Modifier.padding(horizontal = 12.dp))
                                    is AdhanDownloadStatus.Downloading -> CircularProgressIndicator(modifier = Modifier.size(22.dp).padding(horizontal = 2.dp), strokeWidth = 2.dp)
                                    else -> IconButton(onClick = { viewModel.downloadAdhan(adhan) }) {
                                        Icon(Icons.Default.Download, "تحميل", tint = primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    prayerPicker?.let { pIdx ->
        val options = NotificationPrefs.selectableVoices(context, pIdx) + customVoices.map { it.id to it.title }
        AlertDialog(
            onDismissRequest = { prayerPicker = null },
            title = { Text("مؤذن صلاة ${PrayerNames[pIdx]}", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { (id, title) ->
                        val selected = remember(prefsRevision, localRev, pIdx) { NotificationPrefs.voiceFor(context, pIdx) } == id
                        val choose = {
                            NotificationPrefs.setPrayerVoice(context, pIdx, id)
                            localRev++
                            AdhanNotificationScheduler.ensureChannels(context)
                            Toast.makeText(context, "تم تعيين $title لصلاة ${PrayerNames[pIdx]}", Toast.LENGTH_SHORT).show()
                            prayerPicker = null
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { choose() }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = choose) {
                                Icon(if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null, tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(title, modifier = Modifier.weight(1f), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            IconButton(onClick = { viewModel.previewAdhanVoice(id) }) {
                                Icon(Icons.Default.PlayArrow, "معاينة", tint = gold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { NotificationPrefs.clearPrayerVoice(context, pIdx); localRev++; prayerPicker = null }) {
                    Text("استخدم المؤذن الأساسي")
                }
            },
            dismissButton = { TextButton(onClick = { prayerPicker = null }) { Text("إلغاء") } }
        )
    }
}

/** ٤) صفحة الإقامة المستقلة */
@Composable
fun IqamaControlScreen(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val prayerSettings by viewModel.prayerSettings.collectAsState()
    val azkarReminders by viewModel.azkarRemindersEnabled.collectAsState()
    var delay by remember { mutableIntStateOf(NotificationPrefs.iqamaDelay(context)) }
    var diag by remember { mutableStateOf<String?>(null) }
    var sourceLabel by remember { mutableStateOf(IqamaAudio.selected(context)?.label) }
    var fallbackTone by remember { mutableStateOf(NotificationPrefs.iqamaFallbackToneEnabled(context)) }

    fun refresh() {
        sourceLabel = IqamaAudio.selected(context)?.label
        AdhanNotificationScheduler.scheduleAll(context, prayerTimes, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val input = checkNotNull(context.contentResolver.openInputStream(uri))
                val dst = IqamaAudio.importRecording(context, input)
                refresh()
                diag = "تم اختيار صوت الإقامة (${dst.length() / 1024} ك.ب)"
            } catch (e: Exception) {
                diag = "تعذر نسخ الملف: ${e.javaClass.simpleName}"
            }
        }
    }

    Column(Modifier.fillMaxSize().testTag("iqama_control_screen")) {
        TarteelyTopHeader(title = "الإقامة", subtitle = "صوت الإقامة والمدة بعد الأذان لكل صلاة", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الصوت الحالي: ${sourceLabel ?: "غير محدد"}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        val bundled = IqamaAudio.bundledOptions(context)
                        if (bundled.size > 1) {
                            val chosen = IqamaAudio.bundledChoice(context)
                            val custom = IqamaAudio.selected(context)?.file != null
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                bundled.forEach { (id, title) ->
                                    FilterChip(
                                        selected = !custom && chosen == id,
                                        onClick = { IqamaAudio.setBundledChoice(context, id); refresh() },
                                        label = { Text(title) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("اختيار من الهاتف", fontSize = 12.sp)
                            }
                            Button(onClick = { viewModel.previewIqamaSound() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("معاينة", fontSize = 12.sp)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("نغمة قياسية عند عدم وجود ملف", fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Switch(checked = fallbackTone, onCheckedChange = { fallbackTone = it; NotificationPrefs.setIqamaFallbackToneEnabled(context, it); refresh() })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = sourceLabel != null || fallbackTone,
                                onClick = {
                                    com.example.data.notifications.IqamaDiag.clear(context)
                                    AdhanNotificationScheduler.testIqama(context, 1, 15)
                                    diag = "تمت جدولة تجربة الإقامة بعد ١٥ ثانية."
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("تجربة بعد ١٥ ثانية", fontSize = 12.sp) }
                            TextButton(onClick = { diag = com.example.data.notifications.IqamaDiag.report(context) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("النتيجة")
                            }
                        }
                        diag?.let { Text(it, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("المدة بعد الأذان", fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(NotificationPrefs.IQAMA_DELAYS.size) { i ->
                                val m = NotificationPrefs.IQAMA_DELAYS[i]
                                FilterChip(
                                    selected = delay == m,
                                    onClick = { delay = m; NotificationPrefs.setIqamaDelay(context, m); refresh() },
                                    label = { Text("$m د") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        HorizontalDivider()
                        PrayerNames.forEachIndexed { idx, pName ->
                            var on by remember { mutableStateOf(NotificationPrefs.iqamaEnabled(context, idx)) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("إقامة $pName", fontWeight = FontWeight.Medium)
                                Switch(checked = on, onCheckedChange = { on = it; NotificationPrefs.setIqamaEnabled(context, idx, it); refresh() })
                            }
                        }
                    }
                }
            }
        }
    }
}

/** ٥) صفحة التنبيه قبل الصلاة المستقلة */
@Composable
fun PrePrayerControlScreen(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val prayerSettings by viewModel.prayerSettings.collectAsState()
    val azkarReminders by viewModel.azkarRemindersEnabled.collectAsState()
    var preVoice by remember { mutableStateOf(NotificationPrefs.preVoiceEnabled(context)) }
    var testIdx by remember { mutableIntStateOf(1) }

    Column(Modifier.fillMaxSize().testTag("pre_prayer_control_screen")) {
        TarteelyTopHeader(title = "التنبيه قبل الصلاة", subtitle = "استعد للصلاة قبل دخول وقتها", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("نوع صوت التنبيه", fontWeight = FontWeight.Bold)
                                Text(if (preVoice) "تسجيل صوتي «صلاة ... بعد قليل»" else "نغمة الإشعار الافتراضية", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = preVoice, onCheckedChange = { preVoice = it; NotificationPrefs.setPreVoiceEnabled(context, it) })
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PrayerNames.size) { i ->
                                FilterChip(selected = testIdx == i, onClick = { testIdx = i }, label = { Text(PrayerNames[i]) }, modifier = Modifier.heightIn(min = 48.dp))
                            }
                        }
                        Button(onClick = { AdhanNotificationScheduler.testPre(context, testIdx) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("جرّب التنبيه الآن")
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrayerNames.forEachIndexed { pIdx, pName ->
                            var on by remember { mutableStateOf(NotificationPrefs.prePrayerEnabled(context, pIdx)) }
                            var mins by remember { mutableIntStateOf(NotificationPrefs.preMinutes(context, pIdx)) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("تنبيه قبل $pName", fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = on,
                                    onCheckedChange = {
                                        on = it
                                        NotificationPrefs.setPrePrayerEnabled(context, pIdx, it)
                                        AdhanNotificationScheduler.scheduleAll(context, prayerTimes, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
                                    }
                                )
                            }
                            if (on) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(NotificationPrefs.PRE_CHOICES.size) { k ->
                                        val m = NotificationPrefs.PRE_CHOICES[k]
                                        FilterChip(
                                            selected = mins == m,
                                            onClick = {
                                                mins = m
                                                NotificationPrefs.setPreMinutes(context, pIdx, m)
                                                AdhanNotificationScheduler.scheduleAll(context, prayerTimes, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
                                            },
                                            label = { Text("$m د") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                            if (pIdx < 4) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }
    }
}
