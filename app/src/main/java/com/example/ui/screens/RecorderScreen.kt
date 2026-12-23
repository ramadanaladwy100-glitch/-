package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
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

private fun clock(ms: Long): String {
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private fun sizeText(bytes: Long): String = String.format(Locale.US, "%.1f ميجا", bytes / 1_000_000.0)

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
    var wet by remember { mutableStateOf(0.35f) }
    var title by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var renaming by remember { mutableStateOf<Recording?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Recording?>(null) }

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
        } catch (t: Throwable) {
            message = "مش قادر أشغّل الملف ده."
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
            if (f == null) message = "مش قادر أفتح الميكروفون. جرّب تقفل أي تطبيق تاني بيستخدمه."
        } else {
            message = "التسجيل محتاج إذن الميكروفون. تقدر تسمح بيه من إعدادات التطبيق."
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
        if (f == null) message = "مش قادر أفتح الميكروفون. جرّب تقفل أي تطبيق تاني بيستخدمه."
    }

    fun stopRecording() {
        val f = recorder.stop()
        recording = false
        rawFile = f
        if (f == null) message = "التسجيل مطلعش فاضي. جرّب تاني."
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مسجل الصوت", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                navigationIcon = {
                    IconButton(onClick = {
                        stopPlayback()
                        if (recorder.isRecording) recorder.stop()
                        onBack()
                    }) { Icon(Icons.Default.ArrowBack, "رجوع", tint = MaterialTheme.colorScheme.primary) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner).testTag("recorder_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (recording) "جاري التسجيل" else "سجّل تلاوتك",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (recording) "اضغط لإيقاف التسجيل" else "التسجيل بيتحفظ على تليفونك بس، من غير إنترنت",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Box(
                            Modifier.size(96.dp).background(if (recording) Color(0xFFD43276) else EmeraldPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = { if (recording) stopRecording() else startRecording() },
                                modifier = Modifier.size(96.dp).testTag("record_button")
                            ) {
                                Icon(
                                    if (recording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (recording) "إيقاف" else "تسجيل",
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(clock(elapsed), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier.fillMaxWidth().height(10.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                        ) {
                            Box(
                                Modifier.fillMaxWidth(level.coerceIn(0f, 1f)).fillMaxHeight()
                                    .background(EmeraldPrimary, RoundedCornerShape(6.dp))
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "بيستخدم تقليل الضوضاء وتظبيط الصوت في الموبايل",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val raw = rawFile
            if (raw != null && !recording) {
                val rawConfirmed: File = raw
                item {
                    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Text("الصدى", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                            Text("اسمع الصوت قبل ما تحفظ، واختار مقدار الصدى اللي يعجبك", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Slider(value = wet, onValueChange = { wet = it }, valueRange = 0f..1f, colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = EmeraldPrimary))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("من غير صدى", fontSize = 11.sp)
                                Text("صدى عالي", fontSize = 11.sp)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val f = rawConfirmed
                                        scope.launch {
                                            val p = withContext(Dispatchers.Default) { store.preview(f, wet) }
                                            if (p != null) playFile(p, "preview") else message = "مش قادر أجهز المعاينة."
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (playingId == "preview") "بيشتغل..." else "معاينة") }
                                Button(
                                    onClick = { stopPlayback() },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface)
                                ) { Text("إيقاف") }
                            }
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("اسم التسجيل (مثلاً: سورة الرحمن)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("recording_title")
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val f = rawConfirmed
                                        if (busy) {
                                            // already saving; ignore a second tap
                                        } else scope.launch {
                                            busy = true
                                            val rec = withContext(Dispatchers.Default) { store.save(f, wet, title) }
                                            busy = false
                                            if (rec != null) {
                                                recordings = store.list()
                                                rawFile = null
                                                title = ""
                                                wet = 0.35f
                                                message = "اتحفظ التسجيل في تسجيلاتي"
                                            } else {
                                                message = "التسجيل مطلعش فيه صوت. جرّب تاني."
                                            }
                                        }
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (busy) "بيحفظ..." else "حفظ") }
                                OutlinedButton(
                                    onClick = {
                                        stopPlayback()
                                        rawFile = null
                                        title = ""
                                        wet = 0.35f
                                        message = "اتلغى التسجيل الجديد"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("إلغاء") }
                            }
                        }
                    }
                }
            }

            item {
                Text("تسجيلاتي (${recordings.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
            }

            if (recordings.isEmpty()) {
                item {
                    Text(
                        "لسه مفيش تسجيلات. سجّل تلاوتك وهتظهر هنا وتشتغل من غير إنترنت.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("recordings_empty")
                    )
                }
            } else {
                items(recordings, key = { it.id }) { r ->
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${clock(r.durationMs)} • ${sizeText(r.sizeBytes)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                if (playingId == r.id) stopPlayback() else playFile(File(r.path), r.id)
                            }) {
                                Icon(if (playingId == r.id) Icons.Default.Stop else Icons.Default.PlayArrow, "تشغيل", tint = MaterialTheme.colorScheme.primary)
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
                                    context.startActivity(Intent.createChooser(send, "مشاركة التسجيل"))
                                } catch (t: Throwable) {
                                    message = "مش قادر أشارك الملف ده."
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
            confirmButton = { TextButton(onClick = { message = null }) { Text("تمام") } },
            text = { Text(note) }
        )
    }

    val renamingTarget = renaming
    if (renamingTarget != null) {
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("اسم التسجيل") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true)
            },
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
            title = { Text("تحذف التسجيل؟") },
            text = { Text("هيتحذف \"${deletingTarget.title}\" من تليفونك. مفيش رجوع بعد كده.") },
            confirmButton = {
                TextButton(onClick = {
                    if (playingId == deletingTarget.id) stopPlayback()
                    store.delete(deletingTarget)
                    recordings = store.list()
                    deleting = null
                }) { Text("احذف") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("لا") } }
        )
    }
}
