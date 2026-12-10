package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.data.adhan.AdhanDownloadStatus
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.NotificationPrefs
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.adhan.AdhanItem
import com.example.data.adhan.AdhanProvider
import com.example.data.model.PlayerState
import com.example.data.model.PrayerTimeItem
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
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
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val customVoices by viewModel.customAdhanVoices.collectAsState()
    val downloadStatuses by viewModel.adhanDownloadStatuses.collectAsState()
    val context = LocalContext.current
    var prefsRevision by remember { mutableStateOf(0) }
    var prayerVoicePicker by remember { mutableStateOf<Int?>(null) }

    val pickAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = try {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                }
            } catch (_: Exception) { null }
            viewModel.addAdhanVoiceFromUri(uri, name)
            prefsRevision++
        }
    }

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
            // Today's prayer times with per-prayer on/off
            item {
                Text(
                    text = "مواقيت اليوم",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                )
            }

            item {
                prefsRevision.let { }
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
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("adhan_master_switch")
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        val prayers = listOf(
                            prayerTimes.fajr,
                            prayerTimes.dhuhr,
                            prayerTimes.asr,
                            prayerTimes.maghrib,
                            prayerTimes.isha
                        )
                        prayers.forEachIndexed { index, prayer ->
                            PrayerTimeToggleRow(
                                prayer = prayer,
                                enabled = NotificationPrefs.prayerEnabled(context, index),
                                onToggle = { checked ->
                                    NotificationPrefs.setPrayerEnabled(context, index, checked)
                                    prefsRevision++
                                    AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders)
                                },
                                tag = "prayer_toggle_$index"
                            )
                            if (index < prayers.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            }
                        }
                    }
                }
            }

            // Muezzin picker with preview
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "صوت الأذان",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                )
            }

            // مؤذن مختلف لكل صلاة
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column {
                        prefsRevision.let { }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("مؤذن مختلف لكل صلاة", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (NotificationPrefs.perPrayerVoiceEnabled(context))
                                        "كل صلاة ليها مؤذنها، واللي مش مختار لها بتاخد المؤذن الأساسي"
                                    else if (NotificationPrefs.usesLegacyFajrDefault(context))
                                        "اختيارك القديم لطوبار للفجر فقط. باقي الصلوات على الأذان المصري."
                                    else
                                        "مقفول: نفس المؤذن للصلوات الخمس",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = NotificationPrefs.perPrayerVoiceEnabled(context),
                                onCheckedChange = {
                                    NotificationPrefs.setPerPrayerVoiceEnabled(context, it)
                                    prefsRevision++
                                    AdhanNotificationScheduler.ensureChannels(context)
                                },
                                modifier = Modifier.testTag("per_prayer_voice_switch")
                            )
                        }
                        if (NotificationPrefs.perPrayerVoiceEnabled(context)) {
                            val prayerLabels = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
                            prayerLabels.forEachIndexed { idx, label ->
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { prayerVoicePicker = idx }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("prayer_voice_row_$idx"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            NotificationPrefs.voiceTitleFor(context, idx),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column {
                        Text(
                            "أذان نصر الدين طوبار للفجر فقط. فعّل مؤذن مختلف لكل صلاة لاختياره للفجر.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val allVoices = NotificationPrefs.selectableVoices(context).map { (id, title) -> Triple(id, title, false) } +
                            customVoices.map { Triple(it.id, it.title, true) }
                        allVoices.forEachIndexed { index, (id, title, isCustom) ->
                            val selected = NotificationPrefs.voice(context) == id
                            val playingUrl = if (isCustom) {
                                customVoices.firstOrNull { it.id == id }?.path
                            } else {
                                "raw://${NotificationPrefs.rawForVoice(context, id)}"
                            }
                            VoicePickerRow(
                                title = title,
                                selected = selected,
                                isCustom = isCustom,
                                isPlayingThis = playbackState.audioUrl == playingUrl && playbackState.state == PlayerState.PLAYING,
                                onSelect = {
                                    NotificationPrefs.setVoice(context, id)
                                    prefsRevision++
                                    AdhanNotificationScheduler.ensureChannels(context)
                                },
                                onPreview = {
                                    if (playbackState.audioUrl == playingUrl && playbackState.state == PlayerState.PLAYING) {
                                        viewModel.togglePlayPause()
                                    } else {
                                        viewModel.previewAdhanVoice(id)
                                    }
                                },
                                onDelete = if (isCustom) {
                                    {
                                        viewModel.removeCustomAdhanVoice(id)
                                        prefsRevision++
                                    }
                                } else null,
                                tag = "voice_row_${id.replace(":", "_")}"
                            )
                            if (index < allVoices.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { pickAudioLauncher.launch(arrayOf("audio/*")) }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("voice_add_from_phone"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                "أضف أذان من موبايلك (mp3)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Download adhans from the internet
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "حمّل أذانًا من الإنترنت",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                )
            }

            items(AdhanProvider.egyptianAdhan + AdhanProvider.worldAdhan) { adhan ->
                val status = downloadStatuses[adhan.id]
                    ?: if (viewModel.adhanVoiceManager.isDownloaded(adhan.id)) AdhanDownloadStatus.Downloaded else AdhanDownloadStatus.NotDownloaded
                AdhanDownloadRow(
                    adhan = adhan,
                    status = status,
                    isPlayingThis = playbackState.audioUrl == adhan.audioUrl && playbackState.state == PlayerState.PLAYING,
                    onPreview = {
                        if (playbackState.audioUrl == adhan.audioUrl && playbackState.state == PlayerState.PLAYING) {
                            viewModel.togglePlayPause()
                        } else {
                            viewModel.previewAdhanUrl(adhan.audioUrl, adhan.title)
                        }
                    },
                    onDownload = { viewModel.downloadAdhan(adhan) },
                    tag = "adhan_dl_${adhan.id}"
                )
            }

            item {
                Text(
                    text = "تسجيلات الأذان من أرشيف الإنترنت (archive.org) بترخيص مجاني CC BY-NC-ND 4.0. التحميل يحفظ الملف داخل التطبيق ويتيح اختياره كصوت للأذان بدون إنترنت.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Azkar + salawat reminders
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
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


            // Instant adhan test + battery exemption
            item {
                val powerManager = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                var batteryIgnored by remember {
                    mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
                }
                var exactAlarmsOk by remember {
                    mutableStateOf(com.example.data.notifications.AdhanNotificationScheduler.exactAlarmsAllowed(context))
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.testTag("pre_prayer_card")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("تنبيه قبل الأذان", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text("\"صلاة العصر بعد قليل\" وكذلك باقي الصلوات. اختار الصلوات اللي عايزها، وقبل الأذان بكام دقيقة لكل صلاة:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        var preVoice by remember { mutableStateOf(NotificationPrefs.preVoiceEnabled(context)) }
                        Row(Modifier.fillMaxWidth().testTag("pre_voice_row"), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (preVoice) "الصوت: تسجيل صوتي \"صلاة ... بعد قليل\"" else "الصوت: نغمة الإشعار الافتراضية", fontWeight = FontWeight.Bold)
                            Switch(
                                checked = preVoice,
                                onCheckedChange = { preVoice = it; NotificationPrefs.setPreVoiceEnabled(context, it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                            )
                        }
                        var testIdx by remember { mutableStateOf(1) }
                        Row(Modifier.fillMaxWidth().testTag("pre_test_row"), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").forEachIndexed { i, n ->
                                FilterChip(selected = testIdx == i, onClick = { testIdx = i }, label = { Text(n, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                        Button(
                            onClick = { AdhanNotificationScheduler.testPre(context, testIdx) },
                            modifier = Modifier.fillMaxWidth().testTag("pre_test_btn")
                        ) { Text("جرّب التنبيه دلوقتي") }
                        listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").forEachIndexed { pIdx, pName ->
                            var on by remember { mutableStateOf(NotificationPrefs.prePrayerEnabled(context, pIdx)) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("صلاة $pName بعد قليل")
                                Switch(
                                    checked = on,
                                    onCheckedChange = {
                                        on = it
                                        NotificationPrefs.setPrePrayerEnabled(context, pIdx, it)
                                        AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders)
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                                )
                            }
                            if (on) {
                                var mins by remember { mutableStateOf(NotificationPrefs.preMinutes(context, pIdx)) }
                                androidx.compose.foundation.lazy.LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("pre_minutes_row_$pIdx")
                                ) {
                                    items(NotificationPrefs.PRE_CHOICES.size) { k ->
                                        val m = NotificationPrefs.PRE_CHOICES[k]
                                        FilterChip(
                                            selected = mins == m,
                                            onClick = {
                                                mins = m
                                                NotificationPrefs.setPreMinutes(context, pIdx, m)
                                                AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders)
                                            },
                                            label = { Text("$m د", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (!com.example.BuildConfig.PUBLIC_BUILD && context.resources.getIdentifier("iqama_makkah", "raw", context.packageName) != 0) Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.testTag("iqama_card")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("الإقامة بعد الأذان", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text("تسجيل حقيقي للإقامة (حيّ على الصلاة، حيّ على الفلاح) بعد الأذان بمدة تختارها.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        var iqamaDiag by remember { mutableStateOf<String?>(null) }
                        var iqamaCustom by remember { mutableStateOf(NotificationPrefs.iqamaCustomPath(context)) }
                        val iqamaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                            if (uri != null) {
                                try {
                                    val dst = java.io.File(context.filesDir, "iqama_custom.mp3")
                                    context.contentResolver.openInputStream(uri)?.use { input ->
                                        dst.outputStream().use { out -> input.copyTo(out) }
                                    }
                                    NotificationPrefs.setIqamaCustomPath(context, dst.absolutePath)
                                    iqamaCustom = dst.absolutePath
                                    iqamaDiag = "تم اختيار صوت الإقامة من الجهاز (${dst.length() / 1024} كيلو)"
                                } catch (e: Exception) {
                                    iqamaDiag = "تعذر نسخ الملف: ${e.javaClass.simpleName}"
                                }
                            }
                        }
                        Text(
                            if (iqamaCustom != null) "صوت الإقامة: ملف من جهازك" else "صوت الإقامة: التسجيل المدمج",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("iqama_source_label")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                            OutlinedButton(onClick = { iqamaPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.testTag("iqama_pick_btn")) {
                                Text("صوت الإقامة من الجهاز", fontSize = 12.sp)
                            }
                            if (iqamaCustom != null) TextButton(onClick = {
                                NotificationPrefs.setIqamaCustomPath(context, null)
                                iqamaCustom = null
                                iqamaDiag = "رجعنا للتسجيل المدمج"
                            }) { Text("استخدام المدمج", fontSize = 12.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            OutlinedButton(onClick = {
                                com.example.data.notifications.IqamaDiag.clear(context)
                                com.example.data.notifications.AdhanNotificationScheduler.testIqama(context, 1, 15)
                                iqamaDiag = "استنى ١٥ ثانية (تقدر تقفل الشاشة)، وبعدين اضغط اعرض النتيجة."
                            }) { Text("تجربة الإقامة بالجدولة", fontSize = 12.sp) }
                            TextButton(onClick = { iqamaDiag = com.example.data.notifications.IqamaDiag.report(context) }) { Text("اعرض النتيجة", fontSize = 12.sp) }
                        }
                        iqamaDiag?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("iqama_diag")) }
                        var delay by remember { mutableStateOf(NotificationPrefs.iqamaDelay(context)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            NotificationPrefs.IQAMA_DELAYS.forEach { m ->
                                FilterChip(
                                    selected = delay == m,
                                    onClick = {
                                        delay = m
                                        NotificationPrefs.setIqamaDelay(context, m)
                                        AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders)
                                    },
                                    label = { Text("$m د") }
                                )
                            }
                        }
                        listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").forEachIndexed { pIdx, pName ->
                            var on by remember { mutableStateOf(NotificationPrefs.iqamaEnabled(context, pIdx)) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("إقامة $pName")
                                Switch(
                                    checked = on,
                                    onCheckedChange = {
                                        on = it
                                        NotificationPrefs.setIqamaEnabled(context, pIdx, it)
                                        AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders)
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        var fullScreen by remember { mutableStateOf(NotificationPrefs.isFullScreenAdhanEnabled(context)) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("شاشة الأذان الكاملة", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "عرض شاشة كاملة فوق القفل عند الأذان",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = fullScreen,
                                onCheckedChange = {
                                    fullScreen = it
                                    NotificationPrefs.setFullScreenAdhanEnabled(context, it)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("fullscreen_adhan_switch")
                            )
                        }
                        val fullScreenAllowed = remember { com.example.data.notifications.FullScreenAdhan.canUse(context) }
                        if (fullScreen && !fullScreenAllowed) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "أندرويد مانع الشاشة الكاملة للتطبيق. اسمح بيها وشاشة الأذان هتظهر فوق القفل.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = { com.example.data.notifications.FullScreenAdhan.openSettings(context) },
                                modifier = Modifier.fillMaxWidth().testTag("fullscreen_permission_btn")
                            ) { Text("اسمح بالشاشة الكاملة") }
                        }
                        var overlayOk by remember { mutableStateOf(com.example.data.notifications.FsDiag.canDrawOverlays(context)) }
                        if (fullScreen && !overlayOk) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "عشان الشاشة تظهر والموبايل شغال (مش مقفول) لازم تسمح بالعرض فوق التطبيقات الأخرى.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = {
                                    try {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                android.net.Uri.parse("package:" + context.packageName)
                                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (_: Exception) {}
                                    overlayOk = com.example.data.notifications.FsDiag.canDrawOverlays(context)
                                },
                                modifier = Modifier.fillMaxWidth().testTag("overlay_permission_btn")
                            ) { Text("اسمح بالعرض فوق التطبيقات") }
                        }
                        var fsDiag by remember { mutableStateOf<String?>(null) }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                AdhanNotificationScheduler.testAdhanDelayed(context, 20)
                                fsDiag = "استنى ٢٠ ثانية وإنت قافل الشاشة، وبعدين افتح هنا واضغط اعرض النتيجة."
                            },
                            modifier = Modifier.fillMaxWidth().testTag("adhan_test_locked_btn")
                        ) { Text("اختبار الأذان بعد ٢٠ ثانية (اقفل الشاشة)") }
                        TextButton(onClick = {
                            overlayOk = com.example.data.notifications.FsDiag.canDrawOverlays(context)
                            fsDiag = com.example.data.notifications.FsDiag.report(context)
                        }) { Text("اعرض نتيجة الشاشة الكاملة", fontSize = 12.sp) }
                        fsDiag?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("fs_diag")) }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                AdhanNotificationScheduler.testNow(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("adhan_test_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("اختبار الأذان الآن", color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!exactAlarmsOk) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                android.net.Uri.parse("package:${context.packageName}")
                                            )
                                        )
                                    } catch (_: Exception) {
                                    }
                                    exactAlarmsOk = com.example.data.notifications.AdhanNotificationScheduler.exactAlarmsAllowed(context)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exact_alarm_btn")
                            ) {
                                Text("اسمح بالمنبهات الدقيقة (مهم جدًا لوقت الأذان)", color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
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
                                Text("السماح للتطبيق بالعمل في الخلفية (مهم لاشتغال الأذان)", color = MaterialTheme.colorScheme.primary)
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
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "رفع صوت الإشعارات والسماح بالتنبيهات ضروري. بعض الأجهزة قد تقصر مدة صوت الإشعار.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Qibla entry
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
                        Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // اختيار مؤذن صلاة واحدة
        val pickIdx = prayerVoicePicker
        if (pickIdx != null) {
            val prayerLabels = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
            val voiceOptions = NotificationPrefs.selectableVoices(context, pickIdx) +
                customVoices.map { it.id to it.title }
            AlertDialog(
                onDismissRequest = { prayerVoicePicker = null },
                title = { Text("مؤذن صلاة ${prayerLabels[pickIdx]}", fontWeight = FontWeight.Bold) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        voiceOptions.forEach { (id, title) ->
                            val selected = NotificationPrefs.voiceFor(context, pickIdx) == id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        NotificationPrefs.setPrayerVoice(context, pickIdx, id)
                                        prefsRevision++
                                        AdhanNotificationScheduler.ensureChannels(context)
                                        prayerVoicePicker = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp)
                                    .testTag("prayer_voice_opt_${pickIdx}_${id.replace(":", "_")}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        NotificationPrefs.clearPrayerVoice(context, pickIdx)
                        prefsRevision++
                        prayerVoicePicker = null
                    }) {
                        Text(if (pickIdx == NotificationPrefs.FAJR_INDEX && NotificationPrefs.usesLegacyFajrDefault(context))
                            "استخدم أذان طوبار للفجر" else "استخدم المؤذن الأساسي")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { prayerVoicePicker = null }) { Text("إلغاء") }
                }
            )
        }
    }
}

@Composable
private fun PrayerTimeToggleRow(
    prayer: PrayerTimeItem,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    prayer.nameArabic,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (prayer.isNext) GoldAccent else MaterialTheme.colorScheme.onSurface
                )
                if (prayer.isNext) {
                    Text(
                        "التالية",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                        color = GoldAccent
                    )
                }
            }
        }
        Text(
            prayer.timeFormatted,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun VoicePickerRow(
    title: String,
    selected: Boolean,
    isCustom: Boolean,
    isPlayingThis: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
    onDelete: (() -> Unit)?,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect() }
            .background(if (selected) EmeraldPrimary.copy(alpha = 0.10f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column {
                Text(
                    title,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCustom) {
                    Text(
                        "صوت مخصص",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp).testTag("${tag}_delete")) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "حذف",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onPreview,
            modifier = Modifier
                .size(38.dp)
                .background(if (isPlayingThis) EmeraldPrimary else GoldAccent.copy(alpha = 0.18f), CircleShape)
                .testTag("${tag}_play")
        ) {
            Icon(
                imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlayingThis) "إيقاف المعاينة" else "معاينة",
                tint = if (isPlayingThis) Color.White else GoldAccent
            )
        }
    }
}

@Composable
private fun AdhanDownloadRow(
    adhan: AdhanItem,
    status: AdhanDownloadStatus,
    isPlayingThis: Boolean,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag(tag),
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
                onClick = onPreview,
                modifier = Modifier
                    .size(38.dp)
                    .background(if (isPlayingThis) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    .testTag("${tag}_play")
            ) {
                Icon(
                    imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "معاينة",
                    tint = if (isPlayingThis) Color.White else EmeraldPrimary
                )
            }

            when (status) {
                is AdhanDownloadStatus.Downloaded -> {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "تم التحميل",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                is AdhanDownloadStatus.Downloading -> {
                    Text(
                        text = "${(status.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                is AdhanDownloadStatus.Failed -> {
                    IconButton(onClick = onDownload, modifier = Modifier.size(38.dp).testTag("${tag}_download")) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "إعادة المحاولة", tint = MaterialTheme.colorScheme.error)
                    }
                }
                else -> {
                    IconButton(onClick = onDownload, modifier = Modifier.size(38.dp).testTag("${tag}_download")) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = "تحميل", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
