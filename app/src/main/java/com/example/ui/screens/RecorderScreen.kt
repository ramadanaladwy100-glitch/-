package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import com.example.data.recorder.AcousticPreset
import com.example.data.recorder.Recording
import com.example.data.recorder.RecordingStore
import com.example.data.recorder.VoiceRecorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

private fun clock(ms: Long): String {
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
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
    val level by recorder.level.collectAsState()
    val elapsed by recorder.elapsedMs.collectAsState()
    val scope = rememberCoroutineScope()

    var recordings by remember { mutableStateOf(store.list()) }
    var recording by remember { mutableStateOf(false) }
    var rawFile by remember { mutableStateOf<File?>(null) }
    var preset by remember { mutableStateOf(AcousticPreset.STUDIO) }
    var wet by remember { mutableStateOf(AcousticPreset.STUDIO.defaultWet) }
    var title by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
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

    fun stopPlayback() {
        try { player?.stop() } catch (_: Throwable) {}
        try { player?.release() } catch (_: Throwable) {}
        player = null
        playingId = null
    }

    fun playFile(file: File, id: String) {
        stopPlayback()
        try {
            val mp = MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener { playingId = null }
            mp.prepare()
            mp.start()
            player = mp
            playingId = id
        } catch (_: Throwable) {
            message = "تعذر تشغيل الملف الصوتي."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopPlayback()
            if (recorder.isRecording) recorder.stop()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val f = recorder.start()
            rawFile = f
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
        stopPlayback()
        val f = recorder.start()
        rawFile = f
        recording = f != null
        if (f == null) message = "تعذر فتح الميكروفون. أغلق أي تطبيق آخر يستخدمه."
    }

    fun stopRecording() {
        val f = recorder.stop()
        recording = false
        rawFile = f
        if (f == null) message = "التسجيل كان فارغًا، حاول مرة أخرى."
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("استوديو تسجيل التلاوة", fontWeight = FontWeight.Bold, fontSize = creamTitleSize()) },
                navigationIcon = {
                    IconButton(onClick = {
                        stopPlayback()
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner).testTag("recorder_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Luxury Quran Studio Microphone Stage
            item {
                StudioMicrophoneStage(
                    recording = recording,
                    level = level,
                    elapsedMs = elapsed,
                    selectedPreset = preset,
                    onSelectPreset = {
                        preset = it
                        wet = it.defaultWet
                    },
                    onToggleRecord = { if (recording) stopRecording() else startRecording() }
                )
            }

            // 2. Built-in Quran Recitation Teleprompter Stand
            if (showStand) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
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
                                    Text("مُلقّن التلاوة (من المصحف)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { standFontSp = (standFontSp - 2f).coerceAtLeast(15f) },
                                        modifier = Modifier.size(48.dp)
                                    ) { Text("أ−", fontWeight = FontWeight.Bold) }
                                    TextButton(
                                        onClick = { standFontSp = (standFontSp + 2f).coerceAtMost(32f) },
                                        modifier = Modifier.size(48.dp)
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
                                        label = { Text(name, fontSize = 11.sp) },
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
                                    color = MaterialTheme.colorScheme.surface,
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
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Post-recording Studio Mastering Card (Acoustic Presets + Fine Echo + Preview + Save)
            val raw = rawFile
            if (raw != null && !recording) {
                val rawConfirmed: File = raw
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text("معالجة صوت التلاوة", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                "اختر البيئة الصوتية المناسبة واسمع المعاينة قبل الحفظ",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AcousticPresetRow(preset) {
                                preset = it
                                wet = it.defaultWet
                            }
                            AnimatedVisibility(visible = preset != AcousticPreset.CLEAN) {
                                Column {
                                    Slider(
                                        value = wet,
                                        onValueChange = { wet = it },
                                        valueRange = 0f..1f,
                                        colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = EmeraldPrimary)
                                    )
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("خفيف", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("عمق الصدى: ${(wet * 100).toInt()}٪", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text("واسع", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val f = rawConfirmed
                                        val pChosen = preset
                                        val wChosen = wet
                                        scope.launch {
                                            val p = withContext(Dispatchers.Default) {
                                                store.previewWithPreset(f, wChosen, pChosen)
                                            }
                                            if (p != null) playFile(p, "preview") else message = "تعذر تجهيز المعاينة."
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text(if (playingId == "preview") "جارٍ التشغيل..." else "معاينة الصوت") }
                                Button(
                                    onClick = { stopPlayback() },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) { Text("إيقاف") }
                            }
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("اسم التلاوة (مثلًا: سورة الفاتحة)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("recording_title")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val f = rawConfirmed
                                        val pChosen = preset
                                        val wChosen = wet
                                        if (!busy) scope.launch {
                                            busy = true
                                            val rec = withContext(Dispatchers.Default) {
                                                store.saveWithPreset(f, wChosen, pChosen, title)
                                            }
                                            busy = false
                                            if (rec != null) {
                                                recordings = store.list()
                                                rawFile = null
                                                title = ""
                                                message = "تم حفظ التلاوة في تسجيلاتي بنجاح ✓"
                                            } else {
                                                message = "التسجيل لم يحتوي على صوت واضح، حاول مجددًا."
                                            }
                                        }
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text(if (busy) "جارٍ الحفظ..." else "حفظ التلاوة") }
                                OutlinedButton(
                                    onClick = {
                                        stopPlayback()
                                        rawFile = null
                                        title = ""
                                        message = "تم إلغاء التسجيل"
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("إلغاء") }
                            }
                        }
                    }
                }
            }

            // 4. Saved Recordings Library
            item {
                Text(
                    "تسجيلاتي (${recordings.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (recordings.isEmpty()) {
                item {
                    Text(
                        "لا توجد تسجيلات بعد. اضغط على الميكروفون وابدأ تلاوتك وستُحفظ هنا وتعمل بدون إنترنت.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("recordings_empty")
                    )
                }
            } else {
                items(recordings, key = { it.id }) { r ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "${clock(r.durationMs)} • ${sizeText(r.sizeBytes)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                if (playingId == r.id) stopPlayback() else playFile(File(r.path), r.id)
                            }) {
                                Icon(
                                    if (playingId == r.id) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    "تشغيل",
                                    tint = MaterialTheme.colorScheme.primary
                                )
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

    val note = message
    if (note != null) {
        AlertDialog(
            onDismissRequest = { message = null },
            confirmButton = { TextButton(onClick = { message = null }) { Text("حسنًا") } },
            text = { Text(note) }
        )
    }

    val renamingTarget = renaming
    if (renamingTarget != null) {
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("تعديل اسم التلاوة") },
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
            title = { Text("حذف التسجيل؟") },
            text = { Text("سيتم حذف \"${deletingTarget.title}\" من جهازك نهائيًا.") },
            confirmButton = {
                TextButton(onClick = {
                    if (playingId == deletingTarget.id) stopPlayback()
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
    level: Float,
    elapsedMs: Long,
    selectedPreset: AcousticPreset,
    onSelectPreset: (AcousticPreset) -> Unit,
    onToggleRecord: () -> Unit
) {
    val smoothLevel by animateFloatAsState(
        targetValue = if (recording) level.coerceIn(0.05f, 1f) else 0f,
        animationSpec = tween(90),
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

    val deepTop = Color(0xFF0B4639)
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
            // Top "ON AIR" Studio Status Badge
            Surface(
                shape = RoundedCornerShape(50),
                color = if (recording) onAirRed.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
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
                        if (recording) "على الهواء • جارٍ تسجيل التلاوة" else "ميكروفون الاستوديو • جاهز للتلاوة",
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
                    .size(164.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleRecord)
                    .testTag("record_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension / 2f

                    // Warm radial glow reacting to live recitation voice level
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

                    // Expanding acoustic wave rings while recording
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

                    // Inner studio medallion plate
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

                    // Condenser studio microphone body (gold capsule + mesh grille + yoke + stand)
                    val capW = size.width * 0.20f
                    val capH = size.height * 0.31f
                    val capLeft = cx - capW / 2f
                    val capTop = cy - capH * 0.62f

                    // Capsule metallic gradient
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

                    // Dark condenser grille mesh lines across upper 62% of capsule
                    val grilleColor = Color(0xFF2B2211).copy(alpha = 0.68f)
                    val lineCount = 6
                    for (i in 1..lineCount) {
                        val gy = capTop + capH * (0.10f + i * 0.085f)
                        drawLine(
                            color = grilleColor,
                            start = Offset(capLeft + capW * 0.18f, gy),
                            end = Offset(capLeft + capW * 0.82f, gy),
                            strokeWidth = 2.4f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Gold ring collar below capsule mesh
                    val collarY = capTop + capH * 0.68f
                    drawLine(
                        color = Color(0xFF5A4011),
                        start = Offset(capLeft + 2f, collarY),
                        end = Offset(capLeft + capW - 2f, collarY),
                        strokeWidth = 3f
                    )

                    // U-shaped shock-mount yoke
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

                    // Stem & weighted desk stand base
                    val stemTop = capTop + capH * 1.09f
                    val stemBot = stemTop + size.height * 0.11f
                    drawLine(gold, Offset(cx, stemTop), Offset(cx, stemBot), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(
                        gold,
                        Offset(cx - capW * 0.75f, stemBot),
                        Offset(cx + capW * 0.75f, stemBot),
                        strokeWidth = 5.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Large Tabular Timer
            Text(
                text = clock(elapsedMs),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFFDF5),
                letterSpacing = 1.5.sp
            )
            Text(
                text = if (recording) "اضغط على الميكروفون لإيقاف التسجيل" else "اضغط على الميكروفون لبدء التلاوة",
                fontSize = 11.sp,
                color = gold.copy(alpha = 0.88f)
            )

            Spacer(Modifier.height(12.dp))

            // 24-bar symmetrical live studio VU equalizer
            Row(
                Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                val barCount = 24
                for (i in 0 until barCount) {
                    val dist = abs(i - (barCount - 1) / 2f) / (barCount / 2f)
                    val envelope = (1f - dist * 0.78f).coerceAtLeast(0.22f)
                    val wave = if (recording) {
                        val ripple = 0.55f + 0.45f * kotlin.math.sin((pulse * Math.PI * 2 + i * 0.7)).toFloat()
                        (0.14f + smoothLevel * envelope * ripple * 0.92f).coerceIn(0.12f, 1f)
                    } else 0.14f * envelope
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(wave)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (recording && smoothLevel > 0.12f) gold else gold.copy(alpha = 0.35f))
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Acoustic Studio Presets
            AcousticPresetRow(selectedPreset, darkSurface = true, onSelect = onSelectPreset)

            Spacer(Modifier.height(8.dp))
            Text(
                "نصيحة: اجعل الهاتف على بُعد ١٥–٢٠ سم في مكان هادئ لصوت دافئ نقي",
                fontSize = 10.sp,
                color = Color(0xFFD8E6DC).copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AcousticPresetRow(
    selected: AcousticPreset,
    darkSurface: Boolean = false,
    onSelect: (AcousticPreset) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AcousticPreset.entries.forEach { p ->
            val isSel = p == selected
            val bg = when {
                darkSurface && isSel -> Color(0xFFF0C85C)
                darkSurface -> Color.White.copy(alpha = 0.08f)
                isSel -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val fg = when {
                darkSurface && isSel -> Color(0xFF062C23)
                darkSurface -> Color(0xFFFFFDF5)
                isSel -> MaterialTheme.colorScheme.onPrimary
                else -> MaterialTheme.colorScheme.onSurface
            }
            Surface(
                onClick = { onSelect(p) },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = if (darkSurface && !isSel) BorderStroke(0.8.dp, Color(0xFFF0C85C).copy(alpha = 0.35f)) else null,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                    Text(p.label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
