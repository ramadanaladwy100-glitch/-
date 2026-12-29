package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.data.model.PlayerState
import com.example.data.notifications.*
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanAudioSettingsScreen(
    viewModel: TarteeliViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val playbackState by viewModel.playbackState.collectAsState()
    val prayerSettings by viewModel.prayerSettings.collectAsState()
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val azkarReminders by viewModel.azkarRemindersEnabled.collectAsState()
    val customVoices by viewModel.customAdhanVoices.collectAsState()
    val prefsRev by NotificationPrefs.revision.collectAsState()
    val selectedVoiceId = remember(prefsRev) { NotificationPrefs.voice(context) }
    val perPrayerEnabled = remember(prefsRev) { NotificationPrefs.perPrayerVoiceEnabled(context) }
    val prayerVoiceTitles = remember(prefsRev, customVoices) {
        (0..4).map { NotificationPrefs.voiceTitleFor(context, it) }
    }

    var rev by remember { mutableStateOf(0) }
    var adhanVol by remember { mutableStateOf(NotificationPrefs.adhanVolume(context)) }
    var iqamaVol by remember { mutableStateOf(NotificationPrefs.iqamaVolume(context)) }
    var preVol by remember { mutableStateOf(NotificationPrefs.prePrayerVolume(context)) }
    var autoBoost by remember { mutableStateOf(NotificationPrefs.autoBoostVolume(context)) }
    var useAlarmStream by remember { mutableStateOf(NotificationPrefs.useAlarmStream(context)) }
    var boostTestMsg by remember { mutableStateOf<String?>(null) }
    var boostTesting by remember { mutableStateOf(false) }
    var prayerVoicePickerIdx by remember { mutableStateOf<Int?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var iqamaStatusMsg by remember { mutableStateOf<String?>(null) }
    var preStatusMsg by remember { mutableStateOf<String?>(null) }
    var preTestIdx by remember { mutableStateOf(1) }

    val prayerLabels = remember { listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء") }
    val streamStatus = remember(rev, useAlarmStream) { VolumeBoostManager.inspectStatus(context) }
    val readiness = remember(rev, useAlarmStream) { OemPowerHelper.inspect(context) }

    fun showMsg(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short) }
    }

    fun reschedule() {
        AdhanNotificationScheduler.scheduleAll(
            context,
            prayerTimes,
            prayerSettings.notificationsEnabled,
            azkarReminders,
            forceReplace = true
        )
        rev++
    }

    val pickAdhanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                }
            }.getOrNull()
            val added = viewModel.addAdhanVoiceFromUri(uri, name, selectImmediately = false)
            if (added != null) {
                rev++
                showMsg("تمت إضافة «${added.title}» — اضغط على اسمه لتعيينه مؤذناً.")
            } else {
                showMsg("تعذر إضافة الملف الصوتي.")
            }
        }
    }

    val pickIqamaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val input = checkNotNull(context.contentResolver.openInputStream(uri))
                val file = IqamaAudio.importRecording(context, input)
                iqamaStatusMsg = "تم حفظ صوت الإقامة (${file.length() / 1024} ك.ب)"
                reschedule()
                showMsg("تم تعيين ملف الإقامة بنجاح.")
            } catch (e: Exception) {
                iqamaStatusMsg = "تعذر نسخ ملف الإقامة: ${e.javaClass.simpleName}"
            }
        }
    }

    val pickPreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val path = viewModel.importPrePrayerAudioFromUri(uri)
            if (path != null) {
                preStatusMsg = "تم حفظ ملف التنبيه قبل الصلاة."
                reschedule()
                showMsg("تم تعيين صوت التنبيه المخصص.")
            } else {
                preStatusMsg = "تعذر استيراد الملف الصوتي."
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("adhan_audio_settings_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("إعدادات الأذان والأصوات", fontWeight = FontWeight.ExtraBold)
                        Text(
                            "مستويات الصوت • المؤذنون • الإقامة • قبل الصلاة",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("audio_settings_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { rev++ }, modifier = Modifier.testTag("audio_settings_refresh")) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث الحالة")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
        ) {
            // 1. Device Status & Audio Stream
            item {
                val warn = streamStatus.warningText()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (warn != null) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (warn != null) Icons.Default.WarningAmber else Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (warn != null) MaterialTheme.colorScheme.error else EmeraldPrimary
                            )
                            Text("حالة الصوت ووضع الجهاز", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge("المنبه ${streamStatus.alarmPct}%", Modifier.weight(1f))
                            StatusBadge("الوسائط ${streamStatus.mediaPct}%", Modifier.weight(1f))
                            StatusBadge("الوضع: ${streamStatus.ringerLabel}", Modifier.weight(1f))
                        }
                        Text(
                            "عدم الإزعاج: ${streamStatus.dndLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (warn != null) {
                            Text(
                                warn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("استخدام قناة المنبه (موصى به)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "تُسمع بوضوح حتى لو كان صوت الوسائط 0% أو الهاتف مقفلاً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = useAlarmStream,
                                onCheckedChange = {
                                    useAlarmStream = it
                                    NotificationPrefs.setUseAlarmStream(context, it)
                                    rev++
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("settings_alarm_stream_switch")
                            )
                        }
                    }
                }
            }

            // 2. Independent Volume Sliders & Auto-Boost
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "مستويات الصوت المستقلة",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        VolumeSliderRow("مستوى صوت الأذان", adhanVol, "settings_adhan_volume") {
                            adhanVol = it
                            NotificationPrefs.setAdhanVolume(context, it)
                        }
                        VolumeSliderRow("مستوى صوت الإقامة", iqamaVol, "settings_iqama_volume") {
                            iqamaVol = it
                            NotificationPrefs.setIqamaVolume(context, it)
                        }
                        VolumeSliderRow("مستوى صوت التنبيه قبل الصلاة", preVol, "settings_pre_volume") {
                            preVol = it
                            NotificationPrefs.setPrePrayerVolume(context, it)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("رفع الصوت تلقائياً وإعادته", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "يرفع مستوى القناة مؤقتاً أثناء التشغيل ثم يعيده تلقائياً كما كان.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoBoost,
                                onCheckedChange = {
                                    autoBoost = it
                                    NotificationPrefs.setAutoBoostVolume(context, it)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("settings_auto_boost_switch")
                            )
                        }
                        OutlinedButton(
                            enabled = !boostTesting,
                            onClick = {
                                boostTesting = true
                                boostTestMsg = "جاري اختبار الرفع المؤقت وإعادة الصوت..."
                                VolumeBoostManager.runQuickTest(context, useAlarmStream, adhanVol) { res ->
                                    boostTesting = false
                                    boostTestMsg = res.message
                                    rev++
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_boost_test_btn")
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (boostTesting) "جاري الاختبار..." else "اختبار رفع وإعادة الصوت")
                        }
                        boostTestMsg?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // 3. Muezzin Selection & Per-Prayer Assignment
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "مكتبة المؤذنين",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "اضغط على اسم المؤذن أو الدائرة لتعيينه فوراً. زر المعاينة للاستماع فقط ولا يغيّر الاختيار.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("مؤذن مختلف لكل صلاة", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Switch(
                                checked = perPrayerEnabled,
                                onCheckedChange = {
                                    NotificationPrefs.setPerPrayerVoiceEnabled(context, it)
                                    AdhanNotificationScheduler.ensureChannels(context)
                                    rev++
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("settings_per_prayer_switch")
                            )
                        }
                        if (perPrayerEnabled) {
                            prayerLabels.forEachIndexed { idx, pName ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .clickable { prayerVoicePickerIdx = idx }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("settings_prayer_voice_$idx"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pName, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            prayerVoiceTitles.getOrElse(idx) { NotificationPrefs.voiceTitleFor(context, idx) },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(Icons.Default.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        val voices = remember(customVoices) {
                            NotificationPrefs.selectableVoices(context).map { (id, title) -> Triple(id, title, false) } +
                                customVoices.map { Triple(it.id, it.title, true) }
                        }
                        voices.forEach { (id, title, isCustom) ->
                            val selected = selectedVoiceId == id
                            val playingUrl = if (isCustom) customVoices.firstOrNull { it.id == id }?.path
                            else "raw://${NotificationPrefs.rawForVoice(context, id)}"
                            val playingThis = playbackState.audioUrl == playingUrl && playbackState.state == PlayerState.PLAYING
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) EmeraldPrimary.copy(alpha = 0.11f) else Color.Transparent)
                                    .clickable {
                                        NotificationPrefs.setVoice(context, id)
                                        AdhanNotificationScheduler.ensureChannels(context)
                                        rev++
                                        showMsg("تم تعيين المؤذن: $title")
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("settings_voice_${id.replace(":", "_")}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        NotificationPrefs.setVoice(context, id)
                                        AdhanNotificationScheduler.ensureChannels(context)
                                        rev++
                                        showMsg("تم تعيين المؤذن: $title")
                                    },
                                    modifier = Modifier.testTag("settings_voice_circle_${id.replace(":", "_")}")
                                ) {
                                    Icon(
                                        if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = if (selected) "المؤذن المختار" else "تعيين $title",
                                        tint = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(title, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (isCustom) "ملف من الجهاز / محمّل أوفلاين" else "مدمج أوفلاين",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isCustom) {
                                    IconButton(
                                        onClick = {
                                            viewModel.removeCustomAdhanVoice(id)
                                            rev++
                                            showMsg("تم حذف الملف.")
                                        },
                                        modifier = Modifier.testTag("settings_voice_del_${id.replace(":", "_")}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (playingThis) viewModel.stopAudio() else viewModel.previewAdhanVoice(id)
                                    },
                                    modifier = Modifier.testTag("settings_voice_play_${id.replace(":", "_")}")
                                ) {
                                    Icon(
                                        if (playingThis) Icons.Default.StopCircle else Icons.Default.PlayCircle,
                                        contentDescription = if (playingThis) "إيقاف المعاينة" else "معاينة",
                                        tint = if (playingThis) EmeraldPrimary else GoldAccent
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { pickAdhanLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_add_adhan_btn")
                        ) {
                            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("أضف أذاناً من هاتفك (MP3)")
                        }
                    }
                }
            }

            // 4. Iqama Settings
            item {
                rev.let { }
                val iqamaSource = IqamaAudio.selected(context)
                val fallbackOn = NotificationPrefs.iqamaFallbackToneEnabled(context)
                val delay = NotificationPrefs.iqamaDelay(context)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "الإقامة بعد الأذان",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            when {
                                iqamaSource != null -> "الصوت الحالي: ${iqamaSource.label}"
                                IqamaAudio.hasBundled(context) -> "جاهز للتسجيل المدمج"
                                else -> "لا يوجد تسجيل إقامة مدمج داخل التطبيق حالياً. يمكنك اختيار ملف صوتي من هاتفك أو استخدام نغمة التنبيه القياسية."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (iqamaSource != null) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نغمة تنبيه قياسية عند عدم وجود ملف", fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Switch(
                                checked = fallbackOn,
                                onCheckedChange = {
                                    NotificationPrefs.setIqamaFallbackToneEnabled(context, it)
                                    reschedule()
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("settings_iqama_fallback_switch")
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { pickIqamaLauncher.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("اختر ملفاً", fontSize = 12.sp) }
                            FilledTonalButton(
                                onClick = { viewModel.previewIqamaSound() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("معاينة الإقامة", fontSize = 12.sp) }
                        }
                        iqamaStatusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                        Text("المدة بعد الأذان:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NotificationPrefs.IQAMA_DELAYS.forEach { m ->
                                FilterChip(
                                    selected = delay == m,
                                    onClick = {
                                        NotificationPrefs.setIqamaDelay(context, m)
                                        reschedule()
                                    },
                                    label = { Text("$m د") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        prayerLabels.forEachIndexed { idx, pName ->
                            val enabled = NotificationPrefs.iqamaEnabled(context, idx)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("إقامة $pName")
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = {
                                        NotificationPrefs.setIqamaEnabled(context, idx, it)
                                        reschedule()
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Pre-Prayer Alert Settings
            item {
                rev.let { }
                val mode = NotificationPrefs.prePrayerSoundMode(context)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "التنبيه قبل الصلاة",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                NotificationPrefs.PRE_SOUND_VOICE to "تسجيل صوتي",
                                NotificationPrefs.PRE_SOUND_SYSTEM to "نغمة النظام",
                                NotificationPrefs.PRE_SOUND_CUSTOM to "ملف من الهاتف"
                            ).forEach { (id, label) ->
                                FilterChip(
                                    selected = mode == id,
                                    onClick = {
                                        NotificationPrefs.setPrePrayerSoundMode(context, id)
                                        rev++
                                    },
                                    label = { Text(label, fontSize = 12.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { pickPreLauncher.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("ملف مخصص", fontSize = 12.sp) }
                            FilledTonalButton(
                                onClick = { viewModel.previewPrePrayerSound(preTestIdx) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("معاينة", fontSize = 12.sp) }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            prayerLabels.forEachIndexed { idx, pName ->
                                FilterChip(
                                    selected = preTestIdx == idx,
                                    onClick = { preTestIdx = idx },
                                    label = { Text(pName, fontSize = 11.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Button(
                            onClick = {
                                AdhanNotificationScheduler.testPre(context, preTestIdx)
                                preStatusMsg = "تم إرسال تجربة التنبيه قبل ${prayerLabels[preTestIdx]}."
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_pre_test_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) { Text("تجربة التنبيه قبل الصلاة الآن") }
                        preStatusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                        prayerLabels.forEachIndexed { idx, pName ->
                            val enabled = NotificationPrefs.prePrayerEnabled(context, idx)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("تنبيه قبل $pName")
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = {
                                        NotificationPrefs.setPrePrayerEnabled(context, idx, it)
                                        reschedule()
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                                )
                            }
                            if (enabled) {
                                val mins = NotificationPrefs.preMinutes(context, idx)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NotificationPrefs.PRE_CHOICES.forEach { m ->
                                        FilterChip(
                                            selected = mins == m,
                                            onClick = {
                                                NotificationPrefs.setPreMinutes(context, idx, m)
                                                reschedule()
                                            },
                                            label = { Text("$m د", fontSize = 11.sp) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Permissions & Quick Tests
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "الأذونات والاختبار السريع",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        PermissionActionRow("إشعارات التطبيق", readiness.notificationsEnabled) {
                            OemPowerHelper.openNotificationSettings(context)
                        }
                        PermissionActionRow("المنبهات الدقيقة", readiness.exactAlarmAllowed) {
                            OemPowerHelper.openExactAlarmSettings(context)
                        }
                        PermissionActionRow("استثناء تحسين البطارية", readiness.batteryExempt) {
                            OemPowerHelper.openBatteryOptimization(context)
                        }
                        PermissionActionRow("شاشة الأذان الكاملة", readiness.fullScreenAllowed) {
                            FullScreenAdhan.openSettings(context)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    AdhanNotificationScheduler.testNow(context)
                                    showMsg("تم بدء اختبار الأذان الآن.")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) { Text("اختبار الأذان الآن", fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = {
                                    val r = AdhanNotificationScheduler.testAdhanDelayed(context, 20)
                                    showMsg(if (r.ok) "تمت الجدولة بعد 20 ثانية — اقفل الشاشة للتجربة." else (r.warningOrError ?: "تعذرت الجدولة"))
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("بعد 20 ثانية", fontSize = 12.sp) }
                        }
                    }
                }
            }

            // 7. Restore Defaults
            item {
                OutlinedButton(
                    onClick = { showRestoreConfirm = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_restore_defaults_btn"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("استعادة الإعدادات الافتراضية")
                }
            }
        }
    }

    val pickIdx = prayerVoicePickerIdx
    if (pickIdx != null) {
        val options = NotificationPrefs.selectableVoices(context, pickIdx) +
            customVoices.map { it.id to it.title }
        AlertDialog(
            onDismissRequest = { prayerVoicePickerIdx = null },
            title = { Text("مؤذن صلاة ${prayerLabels[pickIdx]}", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { (id, title) ->
                        val selected = remember(prefsRev, rev, pickIdx) {
                            NotificationPrefs.voiceFor(context, pickIdx)
                        } == id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    NotificationPrefs.setPrayerVoice(context, pickIdx, id)
                                    AdhanNotificationScheduler.ensureChannels(context)
                                    rev++
                                    showMsg("تم تعيين $title لصلاة ${prayerLabels[pickIdx]}")
                                    prayerVoicePickerIdx = null
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    NotificationPrefs.setPrayerVoice(context, pickIdx, id)
                                    AdhanNotificationScheduler.ensureChannels(context)
                                    rev++
                                    showMsg("تم تعيين $title لصلاة ${prayerLabels[pickIdx]}")
                                    prayerVoicePickerIdx = null
                                }
                            ) {
                                Icon(
                                    if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = if (selected) "محدد" else "تعيين $title",
                                    tint = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(title, modifier = Modifier.weight(1f), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            IconButton(onClick = { viewModel.previewAdhanVoice(id) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "معاينة $title", tint = GoldAccent)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    NotificationPrefs.clearPrayerVoice(context, pickIdx)
                    rev++
                    prayerVoicePickerIdx = null
                }) { Text("استخدم المؤذن الأساسي") }
            },
            dismissButton = { TextButton(onClick = { prayerVoicePickerIdx = null }) { Text("إلغاء") } }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("استعادة الإعدادات الافتراضية؟", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم إعادة المؤذن ومستويات الصوت ومهل التنبيه والإقامة للقيم الافتراضية الآمنة دون حذف ملفاتك المحمّلة.") },
            confirmButton = {
                TextButton(onClick = {
                    NotificationPrefs.restoreAudioDefaults(context)
                    adhanVol = NotificationPrefs.adhanVolume(context)
                    iqamaVol = NotificationPrefs.iqamaVolume(context)
                    preVol = NotificationPrefs.prePrayerVolume(context)
                    autoBoost = NotificationPrefs.autoBoostVolume(context)
                    useAlarmStream = NotificationPrefs.useAlarmStream(context)
                    reschedule()
                    showRestoreConfirm = false
                    showMsg("تمت استعادة الإعدادات الافتراضية.")
                }) { Text("استعادة", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showRestoreConfirm = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${(value * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun StatusBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PermissionActionRow(label: String, granted: Boolean, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                if (granted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (granted) EmeraldPrimary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(label, fontSize = 13.sp)
        }
        if (!granted) {
            TextButton(onClick = onOpen, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("تفعيل", fontSize = 12.sp)
            }
        } else {
            Text("مفعّل", fontSize = 11.sp, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
    }
}
