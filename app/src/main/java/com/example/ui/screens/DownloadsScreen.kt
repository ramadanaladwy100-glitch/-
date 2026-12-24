package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.work.WorkInfo
import com.example.data.download.SurahDownloadStatus
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.quran.QuranDataProvider
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.TarteeliViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(viewModel: TarteeliViewModel, onBack: () -> Unit) {
    val states by viewModel.surahDownloadStates.collectAsState()
    var revision by remember { mutableStateOf(0) }
    val items = remember(states, revision) { viewModel.downloadedSurahs() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("التنزيلات", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع", tint = MaterialTheme.colorScheme.primary) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { inner ->
        val grouped = items.groupBy { it.reciterName }
        LazyColumn(Modifier.fillMaxSize().padding(inner).testTag("downloads_list"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item(key = "khatma_download") { KhatmaDownloadCard(viewModel, states) }
            if (items.isEmpty()) {
                item { Text("لسه ماحملتش أي سورة. التحميلات هتظهر هنا وتشتغل من غير إنترنت.", modifier = Modifier.padding(12.dp).testTag("downloads_empty")) }
            }
            grouped.forEach { (reciter, list) ->
                item(key = "h_$reciter") {
                    Text("$reciter  (${list.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                }
                items(list, key = { it.reciterId + "_" + it.surahNumber }) { d ->
                    val sname = QuranDataProvider.surahList.firstOrNull { it.number == d.surahNumber }?.name ?: d.surahNumber.toString()
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("سورة $sname", fontWeight = FontWeight.Bold)
                                Text("%.1f ميجا".format(d.sizeBytes / 1_000_000.0), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.playDownloaded(d) }) { Icon(Icons.Default.PlayArrow, "تشغيل", tint = MaterialTheme.colorScheme.primary) }
                            // وضع التلفزيون من التنزيلات مباشرة: بيفتح الشاشة الأفقية على نفس السورة والقارئ
                            // من غير ما يعدّي على «القراء والتلاوات». بيظهر بس للقراء اللي عندهم ملفات آية-آية
                            // (AyahReciters)، لأن وضع التلفزيون بيشغّل آية-آية مش ملف السورة الكامل.
                            if (com.example.data.audio.AyahReciters.FROM_APP_ID.containsKey(d.reciterId)) {
                                IconButton(
                                    onClick = { viewModel.openTvMode(surah = d.surahNumber, ayah = 1, reciterId = d.reciterId) },
                                    modifier = Modifier.testTag("download_tv_${d.reciterId}_${d.surahNumber}")
                                ) { Icon(Icons.Default.Tv, "وضع التلفزيون", tint = MaterialTheme.colorScheme.primary) }
                            }
                            IconButton(onClick = { viewModel.deleteSurahDownload(d.reciterId, d.surahNumber); revision++ }) { Icon(Icons.Default.Delete, "حذف") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KhatmaDownloadCard(viewModel: TarteeliViewModel, states: Map<String, SurahDownloadStatus>) {
    val reciters = viewModel.khatmaReciters
    if (reciters.isEmpty()) return
    var selectedId by rememberSaveable { mutableStateOf(reciters.first().id) }
    val reciter = reciters.firstOrNull { it.id == selectedId } ?: reciters.first()
    val batch = viewModel.khatmaDownloads
    val workFlow = remember(reciter.id) { viewModel.khatmaJobs(reciter.id) }
    val jobs by workFlow.collectAsState(initial = emptyList())
    val job = jobs.firstOrNull { !it.state.isFinished } ?: jobs.firstOrNull()
    val running = job?.state == WorkInfo.State.RUNNING
    val queued = job?.state == WorkInfo.State.ENQUEUED || job?.state == WorkInfo.State.BLOCKED
    val count = remember(reciter.id, states, job?.state) {
        (1..114).count { viewModel.downloadManager.isDownloaded(reciter.id, it) }
    }
    val size = batch.sizes.getValue(reciter.id).sum()
    val remaining = remember(reciter.id, count) { batch.remaining(reciter.id) }
    var free by remember { mutableLongStateOf(batch.available()) }
    LaunchedEffect(batch) {
        while (true) { free = batch.available(); delay(3000) }
    }
    var expanded by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var insufficient by remember(reciter.id) { mutableStateOf(false) }
    val lowSpace = free < remaining + com.example.data.download.KhatmaDownloads.RESERVE_BYTES
    val failures = job?.outputData?.getIntArray("failed")?.size ?: 0
    val surah = job?.progress?.getInt("surah", 0) ?: 0
    val progress = (states["${reciter.id}_$surah"] as? SurahDownloadStatus.Downloading)?.progress ?: 0f
    fun sizeLabel(bytes: Long) = if (bytes >= 1_000_000_000) "%.2f جيجا".format(bytes / 1_000_000_000.0) else "%.0f ميجا".format(bytes / 1_000_000.0)
    Card(Modifier.fillMaxWidth().testTag("khatma_download_card")) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("تنزيل ختمة كاملة", fontWeight = FontWeight.Bold)
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.testTag("khatma_pick_reciter")) { Text(reciter.name) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    reciters.forEach { reader ->
                        DropdownMenuItem(text = { Text(reader.name) }, onClick = { selectedId = reader.id; expanded = false })
                    }
                }
            }
            Text("الختمة: حوالي ${sizeLabel(size)} • المتاح: ${sizeLabel(free)}")
            if (remaining > 0) Text("المتبقي للتنزيل: حوالي ${sizeLabel(remaining)}")
            LinearProgressIndicator(progress = { (count + if (running) progress else 0f).coerceAtMost(114f) / 114f }, modifier = Modifier.fillMaxWidth().testTag("khatma_total_progress"))
            Text("${count} من 114 سورة محفوظة")
            if (running && surah > 0) {
                val name = QuranDataProvider.surahList.firstOrNull { it.number == surah }?.name.orEmpty()
                Text("سورة $name • ${(progress * 100).toInt()}٪")
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().testTag("khatma_surah_progress"))
            }
            if (queued) Text("في الانتظار. هيكمل تلقائي لما الاتصال يرجع.")
            if (failures > 0) Text("تعذر تنزيل $failures سورة. السور المحفوظة مش هتتنزّل تاني.")
            if (remaining > 0 && (lowSpace || insufficient || job?.outputData?.getBoolean("noSpace", false) == true)) {
                Text("المساحة مش كفاية. فرّغ مساحة وبعدين كمّل.", color = MaterialTheme.colorScheme.error)
            }
            when {
                running || queued -> OutlinedButton(onClick = { batch.pause(reciter.id) }, modifier = Modifier.testTag("khatma_pause")) { Text("إيقاف مؤقت") }
                count == 114 -> TextButton(onClick = { viewModel.chosenKhatmaReciter(reciter.id); viewModel.selectReciter(reciter) }) { Text("اختار القارئ للمصحف والختمة") }
                else -> Button(enabled = !lowSpace, onClick = { confirm = true }, modifier = Modifier.testTag("khatma_start")) {
                    Text(if (failures > 0) "أعد محاولة السور اللي فشلت" else if (count > 0 || job?.state == WorkInfo.State.CANCELLED) "كمّل التنزيل" else "نزّل الختمة كاملة")
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(onDismissRequest = { confirm = false }, title = { Text("تنزيل الختمة") },
            text = { Text("${reciter.name}\nالمتبقي حوالي ${sizeLabel(remaining)}، والمتاح ${sizeLabel(free)}. التنزيل بيشتغل سورة سورة في الخلفية.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    insufficient = !batch.start(reciter)
                    if (!insufficient) {
                        viewModel.chosenKhatmaReciter(reciter.id)
                        viewModel.selectReciter(reciter)
                    }
                }) { Text("ابدأ") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } })
    }
}
