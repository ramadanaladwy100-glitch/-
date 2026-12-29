package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.quran.QuranSurahTextProvider
import com.example.data.recorder.AbAudioPlayer
import com.example.data.recorder.CaptureTelemetry
import com.example.data.recorder.PreviewBundle
import com.example.data.recorder.QuranAudioSettings
import com.example.data.recorder.RecitationPreset
import com.example.data.recorder.Recording
import com.example.data.recorder.RecordingStore
import com.example.data.recorder.VoiceRecorder
import com.example.ui.components.TarteelyGeometricBackdrop
import com.example.ui.components.isTarteelyTheme
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TarteelyUiFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private fun clock(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val m = total / 60L
    val s = total % 60L
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private fun sizeText(bytes: Long): String = String.format(Locale.US, "%.1f ميجا", bytes / 1_000_000.0)

private val STUDIO_SURAHS = listOf(
    1 to "الفاتحة",
    112 to "الإخلاص",
    113 to "الفلق",
    114 to "الناس",
    108 to "الكوثر",
    103 to "العصر",
    94 to "الشرح",
    93 to "الضحى",
    55 to "الرحمن",
    67 to "الملك"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecorderScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RecordingStore(context) }
    val recorder = remember { VoiceRecorder(context) }
    val abPlayer = remember { AbAudioPlayer() }

    val elapsed by recorder.elapsedMs.collectAsState()
    val telemetry by recorder.telemetry.collectAsState()
    val abPlaying by abPlayer.playing.collectAsState()
    val abEnhanced by abPlayer.playingEnhanced.collectAsState()
    val abPosMs by abPlayer.positionMs.collectAsState()
    val abDurMs by abPlayer.durationMs.collectAsState()
    val scope = rememberCoroutineScope()

    var recordings by remember { mutableStateOf(store.list()) }
    var recording by remember { mutableStateOf(false) }
    var rawFile by remember { mutableStateOf<File?>(null) }
    var editingExistingId by remember { mutableStateOf<String?>(null) }
    var editingExistingTitle by remember { mutableStateOf<String?>(null) }

    var settings by remember { mutableStateOf(RecitationPreset.PURE_QURAN.toDefaultSettings()) }
    var previewBundle by remember { mutableStateOf<PreviewBundle?>(null) }
    var previewVersion by remember { mutableIntStateOf(0) }
    var rendering by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var libPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var renaming by remember { mutableStateOf<Recording?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Recording?>(null) }

    // Recitation Teleprompter state
    var showStand by remember { mutableStateOf(true) }
    var standSurah by remember { mutableStateOf(1) }
    var standFontSp by remember { mutableStateOf(20f) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { runCatching { QuranSurahTextProvider.init(context) } }
    }
    val standAyahs = remember(standSurah) {
        runCatching { QuranSurahTextProvider.getAyahsForSurah(standSurah) }.getOrDefault(emptyList())
    }

    // Automatically re-render studio A/B preview smoothly whenever DSP controls change (debounced)
    LaunchedEffect(rawFile, settings) {
        val raw = rawFile
        if (raw == null || !raw.exists() || recording) {
            previewBundle = null
            return@LaunchedEffect
        }
        val wasPlaying = abPlaying
        val savedPos = abPosMs
        val keepMode = abEnhanced
        rendering = true
        delay(220) // responsive debounce while dragging sliders
        val bundle = withContext(Dispatchers.Default) {
            store.buildPreviewBundle(raw, settings)
        }
        if (bundle != null) {
            val nextVer = previewVersion + 1
            previewVersion = nextVer
            previewBundle = bundle
            val ready = abPlayer.prepare(bundle.rawFile, bundle.enhancedFile, "v$nextVer")
            if (ready && wasPlaying) {
                abPlayer.seekTo(savedPos)
                abPlayer.start(keepMode)
            } else {
                abPlayer.setEnhancedMode(keepMode)
            }
        }
        rendering = false
    }

    // Poll A/B playback position smoothly while previewing
    LaunchedEffect(abPlaying) {
        while (abPlaying) {
            abPlayer.pollPosition()
            delay(80)
        }
    }

    fun stopLibraryPlayback() {
        try { libPlayer?.stop() } catch (_: Throwable) {}
        try { libPlayer?.release() } catch (_: Throwable) {}
        libPlayer = null
        playingId = null
    }

    fun stopAllPlayback() {
        stopLibraryPlayback()
        abPlayer.stop()
    }

    fun playLibraryFile(file: File, id: String) {
        stopAllPlayback()
        try {
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener { playingId = null }
            mp.prepare()
            mp.start()
            libPlayer = mp
            playingId = id
        } catch (_: Throwable) {
            message = "تعذر تشغيل الملف الصوتي."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopLibraryPlayback()
            abPlayer.release()
            if (recorder.isRecording) recorder.stop()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            stopAllPlayback()
            val f = recorder.start(
                preferHighRes48k = settings.useHighRes48k,
                enableHardwareNs = settings.useHardwareNs
            )
            rawFile = f
            editingExistingId = null
            editingExistingTitle = null
            recording = f != null
            if (f == null) message = "تعذر فتح الميكروفون. أغلق أي تطبيق آخر يستخدمه."
        } else {
            message = "التسجيل يحتاج إذن الميكروفون. يمكنك السماح به من إعدادات التطبيق."
        }
    }

    fun startRecording() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        stopAllPlayback()
        abPlayer.release()
        previewBundle = null
        editingExistingId = null
        editingExistingTitle = null
        title = ""
        val f = recorder.start(
            preferHighRes48k = settings.useHighRes48k,
            enableHardwareNs = settings.useHardwareNs
        )
        rawFile = f
        recording = f != null
        if (f == null) message = "تعذر فتح الميكروفون. أغلق أي تطبيق آخر يستخدمه."
    }

    fun stopRecording() {
        val f = recorder.stop()
        recording = false
        rawFile = f
        if (f == null || f.length() <= 44L) {
            rawFile = null
            message = "التسجيل كان فارغًا، حاول مرة أخرى."
        }
    }

    val useTarteelyBg = isTarteelyTheme()
    Box(Modifier.fillMaxSize()) {
        if (useTarteelyBg) TarteelyGeometricBackdrop(Modifier.fillMaxSize())
        Scaffold(
            containerColor = if (useTarteelyBg) Color.Transparent else MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "استوديو تسجيل التلاوة",
                                fontFamily = TarteelyUiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = creamTitleSize()
                            )
                            Text(
                                "معالجة احترافية نقية بدون إنترنت",
                                fontFamily = TarteelyUiFont,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            stopAllPlayback()
                            if (recorder.isRecording) recorder.stop()
                            onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showStand = !showStand },
                            modifier = Modifier.testTag("toggle_stand_btn")
                        ) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = "مُلقّن المصحف",
                                tint = if (showStand) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { inner ->
            LazyColumn(
                Modifier.fillMaxSize().padding(inner).testTag("recorder_screen"),
                contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Luxury Quran Studio Microphone Stage
                item {
                    StudioMicrophoneStage(
                        recording = recording,
                        telemetry = telemetry,
                        elapsedMs = elapsed,
                        selectedPreset = settings.preset,
                        useHighRes48k = settings.useHighRes48k,
                        onSelectPreset = { preset ->
                            settings = preset.toDefaultSettings(
                                useHighRes48k = settings.useHighRes48k,
                                useHardwareNs = settings.useHardwareNs
                            )
                        },
                        onToggleRecord = { if (recording) stopRecording() else startRecording() }
                    )
                }

                // 2. Real DSP Mastering Studio & Synchronized A/B Preview
                val raw = rawFile
                if (raw != null && !recording) {
                    val rawConfirmed: File = raw
                    item {
                        RecorderMasteringPanel(
                            settings = settings,
                            onSettingsChange = { settings = it },
                            onResetDefaults = {
                                settings = settings.resetToPresetDefaults(RecitationPreset.PURE_QURAN)
                            },
                            previewBundle = previewBundle,
                            rendering = rendering,
                            isPlaying = abPlaying,
                            playingEnhanced = abEnhanced,
                            positionMs = abPosMs,
                            durationMs = abDurMs,
                            onTogglePlay = {
                                stopLibraryPlayback()
                                if (abPlaying) abPlayer.pause() else {
                                    val bundle = previewBundle
                                    if (bundle != null && abPlayer.prepare(bundle.rawFile, bundle.enhancedFile, "v$previewVersion")) {
                                        abPlayer.start(abEnhanced)
                                    }
                                }
                            },
                            onToggleAbMode = { enhanced ->
                                abPlayer.setEnhancedMode(enhanced)
                            },
                            onSeek = { ms -> abPlayer.seekTo(ms) },
                            title = title,
                            onTitleChange = { title = it },
                            saving = saving,
                            editingExistingTitle = editingExistingTitle,
                            onSave = {
                                if (!saving) scope.launch {
                                    stopAllPlayback()
                                    saving = true
                                    val saved = withContext(Dispatchers.Default) {
                                        store.saveWithSettings(
                                            raw = rawConfirmed,
                                            settings = settings,
                                            title = title,
                                            existingId = editingExistingId
                                        )
                                    }
                                    saving = false
                                    if (saved != null) {
                                        recordings = store.list()
                                        rawFile = null
                                        previewBundle = null
                                        abPlayer.release()
                                        editingExistingId = null
                                        editingExistingTitle = null
                                        title = ""
                                        val clips = saved.second.outputStats.clippingSamples
                                        message = if (clips == 0) {
                                            "تم حفظ التلاوة بجودة WAV نقية وبدون أي تشويه في تسجيلاتي ✓"
                                        } else {
                                            "تم حفظ التلاوة في تسجيلاتي بنجاح ✓"
                                        }
                                    } else {
                                        message = "التسجيل لم يحتوِ على صوت واضح، حاول مجددًا."
                                    }
                                }
                            },
                            onCancel = {
                                stopAllPlayback()
                                abPlayer.release()
                                rawFile = null
                                previewBundle = null
                                editingExistingId = null
                                editingExistingTitle = null
                                title = ""
                                message = "تم إغلاق لوحة التحرير"
                            }
                        )
                    }
                }

                // 3. Built-in Quran Recitation Teleprompter Stand
                if (showStand) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "مُلقّن التلاوة (من المصحف)",
                                            fontFamily = TarteelyUiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = { standFontSp = (standFontSp - 2f).coerceAtLeast(15f) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("أ−", fontWeight = FontWeight.Bold) }
                                        TextButton(
                                            onClick = { standFontSp = (standFontSp + 2f).coerceAtMost(32f) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Text("أ+", fontWeight = FontWeight.Bold) }
                                    }
                                }

                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    STUDIO_SURAHS.forEach { (num, name) ->
                                        FilterChip(
                                            selected = standSurah == num,
                                            onClick = { standSurah = num },
                                            label = { Text(name, fontFamily = TarteelyUiFont, fontSize = 11.sp) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }

                                val previewText = remember(standAyahs) {
                                    standAyahs.take(12).joinToString(" ") { "${it.text} ﴿${it.numberInSurah}﴾" }
                                }
                                if (previewText.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ",
                                                color = MaterialTheme.colorScheme.primary,
                                                fontSize = (standFontSp - 4f).sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                previewText,
                                                fontSize = standFontSp.sp,
                                                lineHeight = (standFontSp * 1.75f).sp,
                                                textAlign = TextAlign.Center,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        "جارٍ تحميل آيات السورة من المصحف...",
                                        fontFamily = TarteelyUiFont,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Saved Recordings Library
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            "تسجيلاتي (${recordings.size})",
                            fontFamily = TarteelyUiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (recordings.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "لا توجد تسجيلات بعد. اضغط على الميكروفون وابدأ تلاوتك وستُحفظ بجودة WAV نقية وتعمل بدون إنترنت.",
                                fontFamily = TarteelyUiFont,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp).testTag("recordings_empty")
                            )
                        }
                    }
                } else {
                    items(recordings, key = { it.id }) { r ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.7.dp, GoldAccent.copy(alpha = 0.25f))
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(r.title, fontFamily = TarteelyUiFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            buildString {
                                                append(clock(r.durationMs))
                                                append(" • ")
                                                append(sizeText(r.sizeBytes))
                                                append(" • ")
                                                append("${r.sampleRate / 1000} kHz WAV")
                                                if (r.presetLabel.isNotBlank()) {
                                                    append(" • ")
                                                    append(r.presetLabel)
                                                }
                                            },
                                            fontFamily = TarteelyUiFont,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        if (playingId == r.id) stopLibraryPlayback() else playLibraryFile(File(r.path), r.id)
                                    }) {
                                        Icon(
                                            if (playingId == r.id) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            "تشغيل",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (r.hasRawMaster) {
                                        TextButton(
                                            onClick = {
                                                val rawMaster = store.rawFileFor(r.id)
                                                if (rawMaster != null && rawMaster.exists()) {
                                                    stopAllPlayback()
                                                    abPlayer.release()
                                                    rawFile = rawMaster
                                                    editingExistingId = r.id
                                                    editingExistingTitle = r.title
                                                    title = r.title
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تعديل الصوت", fontFamily = TarteelyUiFont, fontSize = 11.sp)
                                        }
                                    }
                                    IconButton(onClick = { renaming = r; renameText = r.title }) {
                                        Icon(Icons.Default.Edit, "تغيير الاسم", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = {
                                        try {
                                            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", File(r.path))
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "audio/wav"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(send, "مشاركة التلاوة"))
                                        } catch (_: Throwable) {
                                            message = "تعذر مشاركة الملف."
                                        }
                                    }) {
                                        Icon(Icons.Default.Share, "مشاركة", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { deleting = r }) {
                                        Icon(Icons.Default.Delete, "حذف", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val note = message
    if (note != null) {
        AlertDialog(
            onDismissRequest = { message = null },
            confirmButton = { TextButton(onClick = { message = null }) { Text("حسنًا") } },
            text = { Text(note, fontFamily = TarteelyUiFont) }
        )
    }

    val renamingTarget = renaming
    if (renamingTarget != null) {
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("تعديل اسم التلاوة", fontFamily = TarteelyUiFont) },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    store.rename(renamingTarget.id, renameText)
                    recordings = store.list()
                    renaming = null
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("إلغاء") } }
        )
    }

    val deletingTarget = deleting
    if (deletingTarget != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف التسجيل؟", fontFamily = TarteelyUiFont) },
            text = { Text("سيتم حذف \"${deletingTarget.title}\" من جهازك نهائيًا.", fontFamily = TarteelyUiFont) },
            confirmButton = {
                TextButton(onClick = {
                    if (playingId == deletingTarget.id) stopLibraryPlayback()
                    if (editingExistingId == deletingTarget.id) {
                        abPlayer.release()
                        rawFile = null
                        previewBundle = null
                        editingExistingId = null
                        editingExistingTitle = null
                    }
                    store.delete(deletingTarget)
                    recordings = store.list()
                    deleting = null
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun StudioMicrophoneStage(
    recording: Boolean,
    telemetry: CaptureTelemetry,
    elapsedMs: Long,
    selectedPreset: RecitationPreset,
    useHighRes48k: Boolean,
    onSelectPreset: (RecitationPreset) -> Unit,
    onToggleRecord: () -> Unit
) {
    val smoothLevel by animateFloatAsState(
        targetValue = if (recording) telemetry.level.coerceIn(0.05f, 1f) else 0f,
        animationSpec = tween(80),
        label = "mic_level"
    )
    val inf = rememberInfiniteTransition(label = "mic_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )

    val deepTop = Color(0xFF0B5B45)
    val deepBottom = Color(0xFF04221C)
    val gold = Color(0xFFF0C85C)
    val goldSoft = Color(0xFFE3B94F)
    val onAirRed = Color(0xFFE84C68)

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(deepTop, deepBottom)))
            .border(1.5.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Top status badge + quality info
            Surface(
                shape = RoundedCornerShape(50),
                color = when {
                    recording && telemetry.clipping -> onAirRed.copy(alpha = 0.35f)
                    recording -> onAirRed.copy(alpha = 0.22f)
                    else -> Color.White.copy(alpha = 0.08f)
                },
                border = BorderStroke(1.dp, if (recording) onAirRed else gold.copy(alpha = 0.45f))
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (recording) onAirRed.copy(alpha = 0.55f + 0.45f * (1f - pulse)) else gold)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            recording && telemetry.clipping -> "الصوت مرتفع جدًا — ابتعد قليلًا"
                            recording -> "جارٍ التسجيل • ${telemetry.sourceLabel}"
                            else -> "ميكروفون ترتيلي • ${if (useHighRes48k) "WAV 48 kHz" else "WAV 44.1 kHz"}"
                        },
                        fontFamily = TarteelyUiFont,
                        color = Color(0xFFFFFDF5),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Interactive Condenser Studio Microphone Centerpiece
            Box(
                Modifier
                    .size(156.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleRecord)
                    .testTag("record_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension / 2f

                    val haloR = maxR * (0.62f + smoothLevel * 0.34f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (recording) gold else goldSoft).copy(alpha = if (recording) 0.34f + smoothLevel * 0.25f else 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(cx, cy)
                    )

                    if (recording) {
                        val r1 = maxR * (0.50f + pulse * 0.46f)
                        drawCircle(
                            color = gold.copy(alpha = (1f - pulse) * 0.55f),
                            radius = r1,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5f)
                        )
                        val p2 = (pulse + 0.5f) % 1f
                        val r2 = maxR * (0.50f + p2 * 0.46f)
                        drawCircle(
                            color = onAirRed.copy(alpha = (1f - p2) * 0.40f),
                            radius = r2,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2f)
                        )
                    }

                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF155C4C), Color(0xFF072B23)),
                            center = Offset(cx, cy - maxR * 0.12f),
                            radius = maxR * 0.56f
                        ),
                        radius = maxR * 0.54f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (recording) onAirRed else gold,
                        radius = maxR * 0.54f,
                        center = Offset(cx, cy),
                        style = Stroke(width = if (recording) 4f else 3f)
                    )

                    val capW = size.width * 0.20f
                    val capH = size.height * 0.31f
                    val capLeft = cx - capW / 2f
                    val capTop = cy - capH * 0.62f

                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFFB38629), gold, Color(0xFFFFE599), Color(0xFFB38629)),
                            startX = capLeft,
                            endX = capLeft + capW
                        ),
                        topLeft = Offset(capLeft, capTop),
                        size = Size(capW, capH),
                        cornerRadius = CornerRadius(capW / 2f, capW / 2f)
                    )

                    val grilleColor = Color(0xFF2B2211).copy(alpha = 0.68f)
                    for (i in 1..6) {
                        val gy = capTop + capH * (0.10f + i * 0.085f)
                        drawLine(
                            color = grilleColor,
                            start = Offset(capLeft + capW * 0.18f, gy),
                            end = Offset(capLeft + capW * 0.82f, gy),
                            strokeWidth = 2.4f,
                            cap = StrokeCap.Round
                        )
                    }

                    val collarY = capTop + capH * 0.68f
                    drawLine(
                        color = Color(0xFF5A4011),
                        start = Offset(capLeft + 2f, collarY),
                        end = Offset(capLeft + capW - 2f, collarY),
                        strokeWidth = 3f
                    )

                    val yokeW = capW * 1.48f
                    val yokePath = Path().apply {
                        moveTo(cx - yokeW / 2f, capTop + capH * 0.56f)
                        lineTo(cx - yokeW / 2f, capTop + capH * 0.86f)
                        cubicTo(
                            cx - yokeW / 2f, capTop + capH * 1.18f,
                            cx + yokeW / 2f, capTop + capH * 1.18f,
                            cx + yokeW / 2f, capTop + capH * 0.86f
                        )
                        lineTo(cx + yokeW / 2f, capTop + capH * 0.56f)
                    }
                    drawPath(yokePath, color = gold, style = Stroke(width = 4.5f, cap = StrokeCap.Round))

                    val stemTop = capTop + capH * 1.09f
                    val stemBot = stemTop + size.height * 0.11f
                    drawLine(gold, Offset(cx, stemTop), Offset(cx, stemBot), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(gold, Offset(cx - capW * 0.75f, stemBot), Offset(cx + capW * 0.75f, stemBot), strokeWidth = 5.5f, cap = StrokeCap.Round)
                }
            }

            // Timer + Live dBFS Metering
            Text(
                text = clock(elapsedMs),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFFDF5),
                letterSpacing = 1.5.sp
            )
            Text(
                text = if (recording) {
                    "الذروة: ${String.format(Locale.US, "%.1f", telemetry.peakDb)} dB • ${telemetry.noiseFloorHint}"
                } else {
                    "اضغط على الميكروفون لبدء التلاوة (التقاط نقي بدون معالجة مكالمات)"
                },
                fontFamily = TarteelyUiFont,
                fontSize = 11.sp,
                color = gold.copy(alpha = 0.90f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            // Real rolling 24-bar studio waveform meter
            Row(
                Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                val bars = telemetry.bars
                bars.forEachIndexed { idx, value ->
                    val hFrac = if (recording) value.coerceIn(0.10f, 1f) else 0.12f
                    val barColor = when {
                        recording && telemetry.clipping && idx > bars.size - 4 -> onAirRed
                        recording && hFrac > 0.25f -> gold
                        else -> gold.copy(alpha = 0.35f)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(hFrac)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 4 Ready-Made Recitation Studio Presets
            RecitationPresetGrid(
                selected = selectedPreset,
                darkSurface = true,
                onSelect = onSelectPreset
            )

            Spacer(Modifier.height(8.dp))
            Text(
                "نصيحة: اجعل الهاتف على بُعد ١٥–٢٠ سم وتجنب النفخ المباشر في الميكروفون لصوت قرآني دافئ ونقي.",
                fontFamily = TarteelyUiFont,
                fontSize = 10.sp,
                color = Color(0xFFD8E6DC).copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}
