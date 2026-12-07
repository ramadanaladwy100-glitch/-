package com.example.ui.components

import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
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
import com.example.data.notifications.SalawatPrefs
import com.example.data.notifications.SalawatScheduler
import com.example.data.salawat.SalawatClipManager
import com.example.data.salawat.SalawatDownloadStatus
import com.example.data.salawat.SalawatItem
import com.example.data.salawat.SalawatProvider
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SalawatSettingsCard() {
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(SalawatPrefs.isEnabled(ctx)) }
    var interval by remember { mutableStateOf(SalawatPrefs.intervalMinutes(ctx)) }
    var quiet by remember { mutableStateOf(SalawatPrefs.quietEnabled(ctx)) }
    var qStart by remember { mutableStateOf(SalawatPrefs.quietStartHour(ctx)) }
    var qEnd by remember { mutableStateOf(SalawatPrefs.quietEndHour(ctx)) }
    var sound by remember { mutableStateOf(SalawatPrefs.soundMode(ctx)) }
    var phrases by remember { mutableStateOf(SalawatPrefs.selectedPhrases(ctx)) }
    var clipSel by remember { mutableStateOf(SalawatPrefs.clipId(ctx)) }
    var expanded by remember { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    var diagText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val manager = remember { SalawatClipManager(ctx) }
    val customClips by manager.clips.collectAsState()
    val downloadStatuses by manager.statuses.collectAsState()

    // معاينة داخل الكارت نفسه بدون التأثير على تشغيل الأذان أو التلاوة
    var playingId by remember { mutableStateOf<String?>(null) }
    val previewPlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPreview() {
        try { previewPlayer.value?.release() } catch (_: Exception) {}
        previewPlayer.value = null
        playingId = null
    }

    fun playPreview(id: String, async: Boolean = false, setup: (MediaPlayer) -> Unit) {
        stopPreview()
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setup(mp)
            mp.setOnCompletionListener { stopPreview() }
            mp.setOnPreparedListener { it.start() }
            if (!async) mp.start()
            previewPlayer.value = mp
            playingId = id
        } catch (_: Exception) {
            try { mp.release() } catch (_: Exception) {}
        }
    }

    fun previewBuiltin(index: Int) = playPreview("builtin:$index") { mp ->
        val afd = ctx.resources.openRawResourceFd(SalawatScheduler.CLIP_RES[index])
        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        afd.close()
        mp.prepare()
    }

    fun previewRes(id: String, resId: Int) = playPreview(id) { mp ->
        val afd = ctx.resources.openRawResourceFd(resId)
        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        afd.close()
        mp.prepare()
    }

    fun previewFile(id: String, path: String) = playPreview(id) { mp ->
        mp.setDataSource(path)
        mp.prepare()
    }

    fun previewUrl(id: String, url: String) = playPreview(id, async = true) { mp ->
        mp.setDataSource(url)
        mp.prepareAsync()
    }

    DisposableEffect(Unit) {
        onDispose { try { previewPlayer.value?.release() } catch (_: Exception) {} }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
            val clip = manager.addFromUri(uri, name)
            if (clip != null) {
                clipSel = clip.id
                SalawatPrefs.setClipId(ctx, clip.id)
            }
        }
    }

    fun apply(force: Boolean = false) { SalawatScheduler.reschedule(ctx, force) }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).testTag("salawat_card")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("تذكير الصلاة على النبي ﷺ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (enabled) "كل ${if (interval == 60) "ساعة" else if (interval == 120) "ساعتين" else if (interval == 1) "دقيقة" else if (interval == 2) "دقيقتين" else "$interval دقيقة"}" else "متوقف",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it; SalawatPrefs.setEnabled(ctx, it); apply(true); if (it) expanded = true },
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("التذكير الجاي", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                AlarmCountdownText(
                    alarmKey = com.example.data.notifications.AlarmClock.K_SALAWAT,
                    enabled = enabled,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12,
                    onStale = { apply() }
                )
            }
            Spacer(Modifier.height(6.dp))
        Text("التكرار", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SalawatPrefs.INTERVALS.forEach { m ->
                FilterChip(
                    selected = interval == m,
                    onClick = { interval = m; SalawatPrefs.setIntervalMinutes(ctx, m); apply(true) },
                    label = { Text(when (m) { 60 -> "كل ساعة"; 120 -> "كل ساعتين"; 1 -> "كل دقيقة"; 2 -> "كل دقيقتين"; else -> "كل $m دقيقة" }) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("الصوت", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("بصوت" to SalawatPrefs.SOUND_DEFAULT, "اهتزاز فقط" to SalawatPrefs.SOUND_VIBRATE, "صامت" to SalawatPrefs.SOUND_SILENT).forEach { (label, mode) ->
                FilterChip(
                    selected = sound == mode,
                    onClick = { sound = mode; SalawatPrefs.setSoundMode(ctx, mode); apply(true) },
                    label = { Text(label) }
                )
            }
        }

        // صوت التذكير نفسه: تسجيل مدمج، أو مقطع منشاوي، أو تسجيل من الموبايل
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("صوت التذكير", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    SalawatScheduler.titleForSelection(clipSel),
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = { pickerOpen = true },
                modifier = Modifier.testTag("salawat_sound_pick")
            ) { Text("اختار التسجيل", color = MaterialTheme.colorScheme.primary) }
        }
        if (pickerOpen) {
            AlertDialog(
                onDismissRequest = { pickerOpen = false; stopPreview() },
                confirmButton = {
                    TextButton(onClick = { pickerOpen = false; stopPreview() }) { Text("تم") }
                },
                title = { Text("صوت تذكير الصلاة على النبي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                text = {
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SalawatClipRow(
                            title = "عشوائي — تسجيل مختلف كل مرة",
                            subtitle = null,
                            selected = clipSel == SalawatPrefs.CLIP_RANDOM,
                            isPlaying = false,
                            onSelect = { clipSel = SalawatPrefs.CLIP_RANDOM; SalawatPrefs.setClipId(ctx, SalawatPrefs.CLIP_RANDOM); apply(true); pickerOpen = false },
                            onPreview = null,
                            onDelete = null,
                            tag = "salawat_sound_random"
                        )
                        SalawatScheduler.CLIP_NAMES.forEachIndexed { idx, name ->
                            val id = "builtin:$idx"
                            SalawatClipRow(
                                title = name,
                                subtitle = "تسجيل مدمج",
                                selected = clipSel == id,
                                isPlaying = playingId == id,
                                onSelect = { clipSel = id; SalawatPrefs.setClipId(ctx, id); apply(true); pickerOpen = false },
                                onPreview = { if (playingId == id) stopPreview() else previewRes(id, SalawatScheduler.CLIP_RES[idx]) },
                                onDelete = null,
                                tag = "salawat_sound_builtin_$idx"
                            )
                        }
                        SalawatScheduler.MINSHAWI_NAMES.forEachIndexed { idx, name ->
                            val id = "minshawi:$idx"
                            SalawatClipRow(
                                title = name,
                                subtitle = "بصوت الشيخ محمد صديق المنشاوي",
                                selected = clipSel == id,
                                isPlaying = playingId == id,
                                onSelect = { clipSel = id; SalawatPrefs.setClipId(ctx, id); apply(true); pickerOpen = false },
                                onPreview = { if (playingId == id) stopPreview() else previewRes(id, SalawatScheduler.MINSHAWI_RES[idx]) },
                                onDelete = null,
                                tag = "salawat_sound_minshawi_$idx"
                            )
                        }
                        customClips.forEach { clip ->
                            SalawatClipRow(
                                title = clip.title,
                                subtitle = "من الموبايل",
                                selected = clipSel == clip.id,
                                isPlaying = playingId == clip.id,
                                onSelect = { clipSel = clip.id; SalawatPrefs.setClipId(ctx, clip.id); apply(true); pickerOpen = false },
                                onPreview = { if (playingId == clip.id) stopPreview() else previewFile(clip.id, clip.path) },
                                onDelete = null,
                                tag = "salawat_sound_file_" + clip.id
                            )
                        }
                    }
                }
            )
        }

        var showNotif by remember { mutableStateOf(SalawatPrefs.showNotification(ctx)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("إظهار إشعار مع الصوت", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Switch(checked = showNotif, onCheckedChange = { showNotif = it; SalawatPrefs.setShowNotification(ctx, it) }, colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary))
        }
        // لو إذن المنبهات الدقيقة ناقص، التذكير بيبقى مش مظبوط (ساعات بيجي وساعات لأ)
        val exactOk = SalawatScheduler.exactAlarmsAllowed(ctx)
        if (!exactOk) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3CD)),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("salawat_exact_warning")
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("التذكير ممكن يتأخر أو ميجيش خالص", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF7A5B00))
                    Text(
                        "النظام مش سامح للتطبيق بالمنبهات الدقيقة، فالتذكير بيبقى غير مظبوط. دوس الزرار واسمح بالتذكيرات والمنبهات.",
                        fontSize = 12.sp, color = Color(0xFF7A5B00), modifier = Modifier.padding(top = 4.dp)
                    )
                    Button(
                        onClick = {
                            try {
                                ctx.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        .setData(android.net.Uri.parse("package:${ctx.packageName}"))
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {
                                try {
                                    ctx.startActivity(
                                        android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } catch (_: Exception) {}
                            }
                        },
                        modifier = Modifier.padding(top = 8.dp).fillMaxWidth().testTag("salawat_exact_btn")
                    ) { Text("اسمح بالمنبهات الدقيقة") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                com.example.data.notifications.SalawatDiag.clear(ctx)
                diagText = "بنجرّب..."
                SalawatScheduler.testNow(ctx)
                scope.launch { kotlinx.coroutines.delay(2500); diagText = com.example.data.notifications.SalawatDiag.report(ctx) }
            },
            modifier = Modifier.fillMaxWidth().testTag("salawat_test_btn")
        ) { Text("تجربة التذكير الآن", color = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = {
                com.example.data.notifications.SalawatDiag.clear(ctx)
                SalawatScheduler.scheduleTest(ctx, 10)
                diagText = "اقفل الشاشة أو اخرج من التطبيق وانتظر 10 ثواني، بعدين افتح الشاشة دي تاني واضغط 'اعرض النتيجة'."
            },
            modifier = Modifier.fillMaxWidth().testTag("salawat_sched_test_btn")
        ) { Text("تجربة بالجدولة (بعد 10 ثواني)", color = MaterialTheme.colorScheme.primary) }
        TextButton(onClick = { diagText = com.example.data.notifications.SalawatDiag.report(ctx) }) { Text("اعرض النتيجة") }
        if (diagText != null) Text(diagText!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp).testTag("salawat_diag"))
        OutlinedButton(
        onClick = {
            SalawatPrefs.resetDefaults(ctx)
            enabled = SalawatPrefs.isEnabled(ctx); interval = SalawatPrefs.intervalMinutes(ctx)
            quiet = SalawatPrefs.quietEnabled(ctx); qStart = SalawatPrefs.quietStartHour(ctx); qEnd = SalawatPrefs.quietEndHour(ctx)
            sound = SalawatPrefs.soundMode(ctx); phrases = SalawatPrefs.selectedPhrases(ctx); clipSel = SalawatPrefs.clipId(ctx)
            apply()
        },
        modifier = Modifier.fillMaxWidth().testTag("salawat_reset_btn")
    ) { Text("رجّع الإعدادات الافتراضية") }
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("salawat_expand")) {
                Text(if (expanded) "إخفاء الخيارات المتقدمة" else "خيارات متقدمة (التسجيل، ساعات الهدوء، النصوص)", color = MaterialTheme.colorScheme.primary)
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ساعات الهدوء (بدون تذكير)", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = quiet,
                        onCheckedChange = { quiet = it; SalawatPrefs.setQuietEnabled(ctx, it); apply() },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                    )
                }
                if (quiet) {
                    HourStepper("من", qStart) { qStart = it; SalawatPrefs.setQuietStartHour(ctx, it); apply() }
                    HourStepper("إلى", qEnd) { qEnd = it; SalawatPrefs.setQuietEndHour(ctx, it); apply() }
                }
                // اختيار التسجيل الذي يُشغَّل عند التذكير
                Spacer(Modifier.height(10.dp))
                Text("التسجيل", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.testTag("salawat_clip_header"))
                Text(
                    "اختر تسجيلًا محددًا، أو اتركه عشوائيًا ليختلف كل مرة. اضغط ▶ للمعاينة.",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                SalawatClipRow(
                    title = "عشوائي — تسجيل مختلف كل مرة",
                    subtitle = null,
                    selected = clipSel == SalawatPrefs.CLIP_RANDOM,
                    isPlaying = false,
                    onSelect = { clipSel = SalawatPrefs.CLIP_RANDOM; SalawatPrefs.setClipId(ctx, SalawatPrefs.CLIP_RANDOM); apply() },
                    onPreview = null,
                    onDelete = null,
                    tag = "salawat_clip_random"
                )
                SalawatScheduler.CLIP_NAMES.forEachIndexed { idx, name ->
                    val id = "builtin:$idx"
                    SalawatClipRow(
                        title = name,
                        subtitle = "تسجيل مدمج",
                        selected = clipSel == id,
                        isPlaying = playingId == id,
                        onSelect = { clipSel = id; SalawatPrefs.setClipId(ctx, id); apply() },
                        onPreview = { if (playingId == id) stopPreview() else previewBuiltin(idx) },
                        onDelete = null,
                        tag = "salawat_clip_builtin_$idx"
                    )
                }
                SalawatScheduler.MINSHAWI_NAMES.forEachIndexed { idx, name ->
                    val id = "minshawi:$idx"
                    SalawatClipRow(
                        title = name,
                        subtitle = "تسجيل مدمج — المنشاوي",
                        selected = clipSel == id,
                        isPlaying = playingId == id,
                        onSelect = { clipSel = id; SalawatPrefs.setClipId(ctx, id); apply() },
                        onPreview = { if (playingId == id) stopPreview() else previewRes(id, SalawatScheduler.MINSHAWI_RES[idx]) },
                        onDelete = null,
                        tag = "salawat_clip_minshawi_$idx"
                    )
                }
                customClips.forEach { clip ->
                    SalawatClipRow(
                        title = clip.title,
                        subtitle = "تسجيل خاص بك",
                        selected = clipSel == clip.id,
                        isPlaying = playingId == clip.id,
                        onSelect = { clipSel = clip.id; SalawatPrefs.setClipId(ctx, clip.id); apply() },
                        onPreview = { if (playingId == clip.id) stopPreview() else previewFile(clip.id, clip.path) },
                        onDelete = {
                            stopPreview()
                            manager.remove(clip.id)
                            if (clipSel == clip.id) {
                                clipSel = SalawatPrefs.CLIP_RANDOM
                                SalawatPrefs.setClipId(ctx, SalawatPrefs.CLIP_RANDOM)
                                apply()
                            }
                        },
                        tag = "salawat_clip_custom_${clip.id.replace(":", "_")}"
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { audioPicker.launch(arrayOf("audio/*")) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("salawat_clip_add"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "أضف تسجيلًا من موبايلك (mp3)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("حمّل تسجيلات من الإنترنت", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.testTag("salawat_dl_header"))
                SalawatProvider.items.forEach { item ->
                    val status = downloadStatuses[item.id]
                        ?: if (manager.isDownloaded(item.id)) SalawatDownloadStatus.Downloaded else SalawatDownloadStatus.NotDownloaded
                    val downloadedId = manager.clipIdFor(item.id)
                    SalawatDownloadRow(
                        item = item,
                        status = status,
                        isPlaying = playingId == item.id,
                        selected = clipSel == downloadedId,
                        onPreview = { if (playingId == item.id) stopPreview() else previewUrl(item.id, item.audioUrl) },
                        onDownload = { manager.download(item) },
                        onSelect = {
                            if (manager.isDownloaded(item.id)) {
                                clipSel = downloadedId
                                SalawatPrefs.setClipId(ctx, downloadedId)
                                apply()
                            } else {
                                manager.download(item)
                            }
                        },
                        tag = "salawat_dl_${item.id}"
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    "التسجيلات المدمجة والمحمّلة من تسجيلات حقيقية لأصوات بشرية (بدون أي صوت مُصنَّع). المصدر: archive.org وsalawat.com.",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))
                Text("الصيغ (اختر واحدة أو أكثر)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                SalawatPrefs.PHRASES.forEachIndexed { idx, text ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = idx in phrases,
                            onCheckedChange = { on ->
                                val n = if (on) phrases + idx else phrases - idx
                                phrases = if (n.isEmpty()) phrases else n
                                SalawatPrefs.setSelectedPhrases(ctx, phrases)
                            }
                        )
                        Text(text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SalawatClipRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onPreview: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect() }
            .background(if (selected) EmeraldPrimary.copy(alpha = 0.10f) else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp).testTag("${tag}_delete")) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (onPreview != null) {
            IconButton(
                onClick = onPreview,
                modifier = Modifier
                    .size(34.dp)
                    .background(if (isPlaying) EmeraldPrimary else GoldAccent.copy(alpha = 0.18f), CircleShape)
                    .testTag("${tag}_play")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "معاينة",
                    tint = if (isPlaying) Color.White else GoldAccent
                )
            }
        }
    }
}

@Composable
private fun SalawatDownloadRow(
    item: SalawatItem,
    status: SalawatDownloadStatus,
    isPlaying: Boolean,
    selected: Boolean,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onSelect: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect() }
            .background(if (selected) EmeraldPrimary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column {
                Text(
                    item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(item.note, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(
            onClick = onPreview,
            modifier = Modifier
                .size(32.dp)
                .background(if (isPlaying) EmeraldPrimary else GoldAccent.copy(alpha = 0.18f), CircleShape)
                .testTag("${tag}_play")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "معاينة",
                tint = if (isPlaying) Color.White else GoldAccent
            )
        }
        when (status) {
            is SalawatDownloadStatus.Downloaded -> Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "تم التحميل",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )
            is SalawatDownloadStatus.Downloading -> Text(
                text = "${(status.progress * 100).toInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )
            else -> IconButton(onClick = onDownload, modifier = Modifier.size(32.dp).testTag("${tag}_download")) {
                Icon(imageVector = Icons.Default.Download, contentDescription = "تحميل", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { onChange((hour + 23) % 24) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("−") }
            Text("%02d:00".format(hour), modifier = Modifier.padding(horizontal = 12.dp), fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { onChange((hour + 1) % 24) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+") }
        }
    }
}
