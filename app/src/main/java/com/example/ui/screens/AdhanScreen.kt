package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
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
import com.example.data.notifications.IqamaAudio
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.launch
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
    val prefsRevision by NotificationPrefs.revision.collectAsState()
    val selectedVoiceId = remember(prefsRevision) { NotificationPrefs.voice(context) }
    val perPrayerEnabled = remember(prefsRevision) { NotificationPrefs.perPrayerVoiceEnabled(context) }
    val prayerVoiceTitles = remember(prefsRevision, customVoices) {
        (0..4).map { NotificationPrefs.voiceTitleFor(context, it) }
    }
    var localRev by remember { mutableStateOf(0) }
    var prayerVoicePicker by remember { mutableStateOf<Int?>(null) }
    var showAudioSettings by remember { mutableStateOf(false) }

    if (showAudioSettings) {
        AdhanAudioSettingsScreen(
            viewModel = viewModel,
            onNavigateBack = {
                showAudioSettings = false
                localRev++
            },
            modifier = modifier
        )
        return
    }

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
                android.widget.Toast.makeText(
                    context,
                    "تمت إضافة «${added.title}» — اضغط على اسمه لتعيينه مؤذناً.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("adhan_screen")
    ) {
        if (isMuslimunaTheme()) {
            MuslimunaInternalTopBar(
                title = "الأذان ومواقيت الصلاة",
                subtitle = "الأصوات والتنبيه قبل الصلاة والإقامة"
            )
        } else {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "الأذان",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "الأصوات والتنبيه قبل الصلاة والإقامة",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }

        val adhanListState = androidx.compose.foundation.lazy.rememberLazyListState()
        val adhanScope = androidx.compose.runtime.rememberCoroutineScope()
        LazyColumn(
            state = adhanListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp).testTag("adhan_content"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
        ) {
            // Architectural prayer sanctuary identity hero
            item {
                com.example.ui.components.SectionIdentityHero(
                    title = "الصلاة القادمة: ${prayerTimes.nextPrayerName}",
                    subtitle = "${prayerTimes.timeRemainingFormatted} • ${prayerTimes.locationName} • ${prayerTimes.hijriDateFormatted}",
                    icon = Icons.Default.Mosque,
                    gradientStart = Color(0xFF0A1D33),
                    gradientEnd = Color(0xFF072B24),
                    accent = Color(0xFFE7C878),
                    badge = "الأذان والإقامة"
                )
            }
            // شبكة أيقونات القسم: أول ما يفتح الأذان يشوف الأقسام الثلاثة وينط للي عايزه
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().testTag("adhan_icon_grid"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdhanShortcut(
                        title = "الأذان",
                        icon = Icons.Default.Campaign,
                        tag = "adhan_shortcut_adhan",
                        modifier = Modifier.weight(1f)
                    ) { adhanScope.launch { adhanListState.animateScrollToItem(4) } }
                    AdhanShortcut(
                        title = "تنبيه قبل الأذان",
                        icon = Icons.Default.NotificationsActive,
                        tag = "adhan_shortcut_pre",
                        modifier = Modifier.weight(1f)
                    ) { adhanScope.launch { adhanListState.animateScrollToItem(8) } }
                    AdhanShortcut(
                        title = "الإقامة",
                        icon = Icons.Default.Alarm,
                        tag = "adhan_shortcut_iqama",
                        modifier = Modifier.weight(1f)
                    ) { adhanScope.launch { adhanListState.animateScrollToItem(8) } }
                }
            }
            item { com.example.ui.components.AlarmAccessCard() }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAudioSettings = true }
                        .testTag("open_adhan_audio_settings_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = EmeraldPrimary)
                            Column {
                                Text("إعدادات الأذان والأصوات", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "مستويات صوت مستقلة • رفع مؤقت وإعادة الصوت • الإقامة • قبل الصلاة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = EmeraldPrimary)
                    }
                }
            }
            item { com.example.ui.components.AdhanTestSection() }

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
                                muezzinName = prayerVoiceTitles.getOrElse(index) { NotificationPrefs.voiceTitleFor(context, index) },
                                enabled = remember(prefsRevision, localRev, index) { NotificationPrefs.prayerEnabled(context, index) },
                                onSelectMuezzin = { prayerVoicePicker = index },
                                onToggle = { checked ->
                                    NotificationPrefs.setPrayerEnabled(context, index, checked)
                                    localRev++
                                    AdhanNotificationScheduler.scheduleAll(
                                        context,
                                        viewModel.prayerTimes.value,
                                        prayerSettings.notificationsEnabled,
                                        azkarReminders,
                                        forceReplace = true
                                    )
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

            // مستوى صوت الأذان والإقامة
            item {
                var adhanVol by remember { mutableStateOf(NotificationPrefs.adhanVolume(context)) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("مستوى صوت الأذان", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text("${(adhanVol * 100).toInt()}٪", fontSize = 12.sp, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = adhanVol,
                            onValueChange = {
                                adhanVol = it
                                NotificationPrefs.setAdhanVolume(context, it)
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("adhan_volume_slider")
                        )
                    }
                }
            }

            // الوضع الصامت أثناء وقت الصلاة
            item {
                var silentOn by remember { mutableStateOf(com.example.data.notifications.SilentDuringPrayer.enabled(context)) }
                var silentAllowed by remember { mutableStateOf(com.example.data.notifications.SilentDuringPrayer.canUse(context)) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الوضع الصامت أثناء الصلاة", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "بيسكت إشعارات الموبايل وقت الأذان ويرجّعها بعده.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = silentOn,
                                onCheckedChange = {
                                    silentOn = it
                                    com.example.data.notifications.SilentDuringPrayer.setEnabled(context, it)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("silent_prayer_switch")
                            )
                        }
                        if (!silentAllowed) {
                            Text(
                                "المفتاح ده محتاج صلاحية «الوصول لعدم الإزعاج» من النظام.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = {
                                    com.example.data.notifications.SilentDuringPrayer.openSettings(context)
                                    silentAllowed = com.example.data.notifications.SilentDuringPrayer.canUse(context)
                                },
                                modifier = Modifier.fillMaxWidth().testTag("silent_prayer_permission")
                            ) { Text("اسمح بالصلاحية") }
                        }
                    }
                }
            }

            // مؤذن مختلف لكل صلاة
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
                                Text("مؤذن مختلف لكل صلاة", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (perPrayerEnabled)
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
                                checked = perPrayerEnabled,
                                onCheckedChange = {
                                    NotificationPrefs.setPerPrayerVoiceEnabled(context, it)
                                    localRev++
                                    AdhanNotificationScheduler.ensureChannels(context)
                                },
                                modifier = Modifier.testTag("per_prayer_voice_switch")
                            )
                        }
                        if (perPrayerEnabled) {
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
                                            prayerVoiceTitles.getOrElse(idx) { NotificationPrefs.voiceTitleFor(context, idx) },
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
                            if (perPrayerEnabled)
                                "المؤذن الأساسي يُطبّق على الصلوات غير المخصّصة. اضغط على اسم المؤذن أو الدائرة لتعيينه فوراً."
                            else
                                "اضغط على اسم المؤذن أو الدائرة لتعيينه فوراً (أذان نصر الدين طوبار للفجر فقط عند تفعيل مؤذن لكل صلاة).",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val allVoices = remember(customVoices) {
                            NotificationPrefs.selectableVoices(context).map { (id, title) -> Triple(id, title, false) } +
                                customVoices.map { Triple(it.id, it.title, true) }
                        }
                        allVoices.forEachIndexed { index, (id, title, isCustom) ->
                            val selected = selectedVoiceId == id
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
                                    localRev++
                                    AdhanNotificationScheduler.ensureChannels(context)
                                    android.widget.Toast.makeText(
                                        context,
                                        "تم تعيين المؤذن: $title",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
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
                                        localRev++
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
                    text = "حمّل أذانًا من الإنترنت (${(AdhanProvider.egyptianAdhan + AdhanProvider.worldAdhan).size} تسجيلًا موثّقًا)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                )
            }

            item {
                var filterIdx by remember { mutableStateOf(0) }
                val allList = remember { AdhanProvider.egyptianAdhan + AdhanProvider.worldAdhan }
                val filtered = remember(filterIdx, downloadStatuses) {
                    when (filterIdx) {
                        1 -> AdhanProvider.egyptianAdhan
                        2 -> AdhanProvider.worldAdhan
                        3 -> allList.filter {
                            downloadStatuses[it.id] is AdhanDownloadStatus.Downloaded ||
                                viewModel.adhanVoiceManager.isDownloaded(it.id)
                        }
                        else -> allList
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("الكل", "مصري", "الحرمين والعالم", "محمّل").forEachIndexed { idx, label ->
                            FilterChip(
                                selected = filterIdx == idx,
                                onClick = { filterIdx = idx },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            "لم تُحمّل أي تسجيلات بعد. اضغط زر التحميل بجانب أي مؤذن للعمل بدون إنترنت.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        filtered.forEach { adhan ->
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
                    }
                }
            }

            item {
                Text(
                    text = "تسجيلات الأذان من أرشيف الإنترنت (archive.org — مجموعات Mp3CollectionAdzan و adhan.notifications المفتوحة). التحميل يحفظ الملف داخل التطبيق ويتيح تعيينه لكل صلاة على حدة بدون إنترنت. لإضافة تسجيلات أخرى (مثل السديس أو المعيقلي أو الحصري أو رفعت أو مصطفى إسماعيل أو عبد الباسط أو علي أحمد الملا) يمكنك استخدام زر «أضف أذان من موبايلك (mp3)» أعلاه.",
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
                                        AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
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
                                                AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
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

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.testTag("iqama_card")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("الإقامة بعد الأذان", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (IqamaAudio.hasBundled(context)) {
                                "تسجيل حقيقي للإقامة (حيّ على الصلاة، حيّ على الفلاح) بعد الأذان بمدة تختارها."
                            } else {
                                "لا يوجد تسجيل إقامة مدمج داخل التطبيق حالياً — يمكنك اختيار ملف صوتي من هاتفك أو تفعيل نغمة التنبيه القياسية."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        var iqamaDiag by remember { mutableStateOf<String?>(null) }
                        var sourceLabel by remember { mutableStateOf(IqamaAudio.selected(context)?.label) }
                        var iqamaFallback by remember { mutableStateOf(NotificationPrefs.iqamaFallbackToneEnabled(context)) }
                        fun refreshIqama() {
                            sourceLabel = IqamaAudio.selected(context)?.label
                            AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
                        }
                        val iqamaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                            if (uri != null) {
                                try {
                                    val input = checkNotNull(context.contentResolver.openInputStream(uri))
                                    val dst = IqamaAudio.importRecording(context, input)
                                    refreshIqama()
                                    iqamaDiag = "تم اختيار صوت الإقامة من الجهاز (${dst.length() / 1024} كيلو)"
                                } catch (e: Exception) {
                                    iqamaDiag = "تعذر نسخ الملف: ${e.javaClass.simpleName}"
                                }
                            }
                        }
                        Text(
                            "صوت الإقامة: ${sourceLabel ?: "اختار تسجيل"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("iqama_source_label")
                        )
                        // اختيار بين التسجيلات المدمجة (السديس / الحصري)
                        val bundled = com.example.data.notifications.IqamaAudio.bundledOptions(context)
                        if (bundled.size > 1) {
                            val chosen = com.example.data.notifications.IqamaAudio.bundledChoice(context)
                            val usingCustom = com.example.data.notifications.IqamaAudio.selected(context)?.file != null
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState())
                            ) {
                                bundled.forEach { (id, title) ->
                                    FilterChip(
                                        selected = !usingCustom && chosen == id,
                                        onClick = {
                                            com.example.data.notifications.IqamaAudio.setBundledChoice(context, id)
                                            refreshIqama()
                                        },
                                        label = { Text(title, fontSize = 12.sp) },
                                        modifier = Modifier.testTag("iqama_voice_$id")
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                            OutlinedButton(onClick = { iqamaPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.testTag("iqama_pick_btn")) {
                                Text("صوت الإقامة من الجهاز", fontSize = 12.sp)
                            }
                            if (IqamaAudio.selected(context)?.file != null && IqamaAudio.legacy(context) != 0) {
                                TextButton(onClick = {
                                    NotificationPrefs.setIqamaCustomPath(context, null)
                                    refreshIqama()
                                    iqamaDiag = "رجعنا للتسجيل المدمج"
                                }) { Text("استخدام المدمج", fontSize = 12.sp) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            OutlinedButton(enabled = sourceLabel != null || iqamaFallback, onClick = {
                                com.example.data.notifications.IqamaDiag.clear(context)
                                com.example.data.notifications.AdhanNotificationScheduler.testIqama(context, 1, 15)
                                iqamaDiag = "استنى ١٥ ثانية (تقدر تقفل الشاشة)، وبعدين اضغط اعرض النتيجة."
                            }) { Text("تجربة الإقامة بالجدولة", fontSize = 12.sp) }
                            TextButton(onClick = { viewModel.previewIqamaSound() }) { Text("معاينة", fontSize = 12.sp) }
                            TextButton(onClick = { iqamaDiag = com.example.data.notifications.IqamaDiag.report(context) }) { Text("اعرض النتيجة", fontSize = 12.sp) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("نغمة تنبيه قياسية عند عدم وجود ملف", fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Switch(
                                checked = iqamaFallback,
                                onCheckedChange = {
                                    iqamaFallback = it
                                    NotificationPrefs.setIqamaFallbackToneEnabled(context, it)
                                    refreshIqama()
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                            )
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
                                        AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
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
                                        AdhanNotificationScheduler.scheduleAll(context, viewModel.prayerTimes.value, prayerSettings.notificationsEnabled, azkarReminders, forceReplace = true)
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
                        var fullScreenAllowed by remember { mutableStateOf(com.example.data.notifications.FullScreenAdhan.canUse(context)) }
                        if (fullScreen && !fullScreenAllowed) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "أندرويد مانع الشاشة الكاملة للتطبيق. اسمح بيها وشاشة الأذان هتظهر فوق القفل.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = {
                                    com.example.data.notifications.FullScreenAdhan.openSettings(context)
                                    fullScreenAllowed = com.example.data.notifications.FullScreenAdhan.canUse(context)
                                },
                                modifier = Modifier.fillMaxWidth().testTag("fullscreen_permission_btn")
                            ) { Text("اسمح بالشاشة الكاملة") }
                        }
                        var showDiag by remember { mutableStateOf(false) }
                        TextButton(
                            onClick = { showDiag = true },
                            modifier = Modifier.fillMaxWidth().testTag("adhan_diag_btn")
                        ) { Text("تشخيص الأذان (فشل فين؟)", fontSize = 12.sp) }
                        if (showDiag) {
                            AlertDialog(
                                onDismissRequest = { showDiag = false },
                                title = { Text("تشخيص الأذان", fontWeight = FontWeight.Bold) },
                                text = {
                                    Text(
                                        com.example.data.notifications.FsDiag.summary(context),
                                        fontSize = 12.sp
                                    )
                                },
                                confirmButton = { TextButton(onClick = { showDiag = false }) { Text("تمام") } },
                                dismissButton = {
                                    TextButton(onClick = {
                                        com.example.data.notifications.FsDiag.clear(context)
                                        showDiag = false
                                    }) { Text("مسح السجل") }
                                }
                            )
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
                        // نتيجة آخر تجربة: بنقراها من سجل التطبيق نفسه، عشان على الموبايل الحقيقي
                        // مايكونش فيه أي طريقة تانية نعرف بيها الصوت اشتغل ولا لأ.
                        var trialTick by remember { mutableStateOf(0) }
                        var trialLine by remember { mutableStateOf<String?>(null) }
                        LaunchedEffect(trialTick) {
                            if (trialTick == 0) return@LaunchedEffect
                            trialLine = "بنجرب… استنى لحد ٤٠ ثانية"
                            repeat(40) {
                                kotlinx.coroutines.delay(1000)
                                val player = com.example.data.notifications.FsDiag.get(context, "player")
                                val clip = com.example.data.notifications.FsDiag.get(context, "clip")
                                if (player != null) {
                                    trialLine = "المشغل: $player" + (clip?.let { "\nالصوت: $it" } ?: "")
                                    return@LaunchedEffect
                                }
                            }
                            trialLine = "مفيش صوت خلال ٤٠ ثانية — اضغط «اعرض نتيجة الشاشة الكاملة» وابعتلي اللي مكتوب"
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                com.example.data.notifications.FsDiag.clear(context)
                                trialTick++
                                val res = AdhanNotificationScheduler.testAdhanDelayed(context, 20)
                                fsDiag = if (res.ok) {
                                    "تمت جدولة الاختبار عبر AlarmManager (${res.mode}). اقفل الشاشة وانتظر 20 ثانية ثم افتح هنا." +
                                        (res.warningOrError?.let { "\nتحذير: $it" } ?: "")
                                } else {
                                    "تعذّرت جدولة الاختبار: ${res.warningOrError ?: "سبب غير معروف"}"
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("adhan_test_locked_btn")
                        ) { Text("اختبار سريع بعد 20 ثانية (عبر AlarmManager)") }
                        TextButton(onClick = {
                            overlayOk = com.example.data.notifications.FsDiag.canDrawOverlays(context)
                            fsDiag = com.example.data.notifications.FsDiag.report(context)
                        }) { Text("اعرض نتيجة الشاشة الكاملة", fontSize = 12.sp) }
                        fsDiag?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("fs_diag")) }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                com.example.data.notifications.FsDiag.clear(context)
                                trialTick++
                                AdhanNotificationScheduler.testNow(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("adhan_test_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("اختبار الأذان الآن", color = Color.White)
                        }
                        trialLine?.let {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                it,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("trial_result")
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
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
                            val selected = remember(prefsRevision, localRev, pickIdx) {
                                NotificationPrefs.voiceFor(context, pickIdx)
                            } == id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        NotificationPrefs.setPrayerVoice(context, pickIdx, id)
                                        localRev++
                                        AdhanNotificationScheduler.ensureChannels(context)
                                        android.widget.Toast.makeText(
                                            context,
                                            "تم تعيين $title لصلاة ${prayerLabels[pickIdx]}",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                        prayerVoicePicker = null
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                                    .testTag("prayer_voice_opt_${pickIdx}_${id.replace(":", "_")}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        NotificationPrefs.setPrayerVoice(context, pickIdx, id)
                                        localRev++
                                        AdhanNotificationScheduler.ensureChannels(context)
                                        android.widget.Toast.makeText(
                                            context,
                                            "تم تعيين $title لصلاة ${prayerLabels[pickIdx]}",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                        prayerVoicePicker = null
                                    },
                                    modifier = Modifier.testTag("prayer_voice_circle_${pickIdx}_${id.replace(":", "_")}")
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = if (selected) "محدد" else "تعيين $title",
                                        tint = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { viewModel.previewAdhanVoice(id) },
                                    modifier = Modifier.testTag("prayer_voice_preview_${pickIdx}_${id.replace(":", "_")}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "معاينة $title",
                                        tint = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        NotificationPrefs.clearPrayerVoice(context, pickIdx)
                        localRev++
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
    muezzinName: String,
    enabled: Boolean,
    onSelectMuezzin: () -> Unit,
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
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onSelectMuezzin() }
                .padding(vertical = 2.dp)
        ) {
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
            Text(
                text = "المؤذن: $muezzinName",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onSelect,
                modifier = Modifier.testTag("${tag}_select_circle")
            ) {
                Icon(
                    imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (selected) "المؤذن المختار" else "تعيين $title",
                    tint = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp).testTag("${tag}_delete")) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "حذف",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        FilledTonalButton(
            onClick = onPreview,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("${tag}_play"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (isPlayingThis) EmeraldPrimary else GoldAccent.copy(alpha = 0.16f),
                contentColor = if (isPlayingThis) Color.White else MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(
                imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = if (isPlayingThis) "إيقاف المعاينة" else "تجربة الصوت",
                modifier = Modifier.size(18.dp),
                tint = if (isPlayingThis) Color.White else GoldAccent
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (isPlayingThis) "إيقاف" else "تجربة الصوت",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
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
                modifier = Modifier.size(48.dp).testTag("${tag}_play")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (isPlayingThis) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "معاينة",
                        tint = if (isPlayingThis) Color.White else EmeraldPrimary
                    )
                }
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
                    IconButton(onClick = onDownload, modifier = Modifier.size(48.dp).testTag("${tag}_download")) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "إعادة المحاولة", tint = MaterialTheme.colorScheme.error)
                    }
                }
                else -> {
                    IconButton(onClick = onDownload, modifier = Modifier.size(48.dp).testTag("${tag}_download")) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = "تحميل", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/** أيقونة قسم في شبكة الأذان: شكل موحّد وسريع. */
@androidx.compose.runtime.Composable
private fun AdhanShortcut(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldPrimary)
            Spacer(Modifier.height(6.dp))
            Text(title, fontSize = 11.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
