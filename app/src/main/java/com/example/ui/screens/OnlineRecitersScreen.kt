@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.Reciter
import com.example.data.quran.QuranDataProvider
import com.example.data.download.SurahDownloadStatus
import com.example.ui.viewmodel.TarteeliViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

@Composable
fun OnlineRecitersScreen(vm: TarteeliViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var reciters by remember { mutableStateOf<List<Reciter>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var cached by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Reciter?>(null) }
    val chosenReciter by vm.selectedReciter.collectAsState()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    val states by vm.surahDownloadStates.collectAsState()
    LaunchedEffect(retry) {
        loading = true; error = false
        try {
            reciters = withContext(Dispatchers.IO) {
                val cache = java.io.File(ctx.filesDir, "mp3quran_catalog.json")
                val json = try {
                    OkHttpClient().newCall(Request.Builder().url("https://www.mp3quran.net/api/v3/reciters?language=ar").header("User-Agent", "Mozilla/5.0 Tarteeli/2.0").build()).execute().use { response ->
                        check(response.isSuccessful); response.body!!.string().also { JSONObject(it).getJSONArray("reciters"); cache.writeText(it) }
                    }
                } catch (e: Exception) { if (cache.exists()) { cached = true; cache.readText() } else throw e }
                val a = JSONObject(json).getJSONArray("reciters")
                buildList {
                    for (i in 0 until a.length()) {
                        val r = a.getJSONObject(i); val m = r.getJSONArray("moshaf")
                        for (j in 0 until m.length()) {
                            val f = m.getJSONObject(j)
                            val server = f.getString("server")
                            if (!server.startsWith("https://")) continue
                            add(Reciter(id = "mp3q_${r.getInt("id")}_${f.getInt("id")}", name = r.getString("name"), nationality = "مكتبة mp3quran.net", riwayah = f.getString("name"), serverUrl = server, isEgyptian = false,
                                availableSurahs = f.getString("surah_list").split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..114 }.toSet()))
                        }
                    }
                }
            }
        } catch (_: Exception) { error = true }
        loading = false
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(selected?.name ?: "كل القراء") }, navigationIcon = {
            IconButton(onClick = { if (selected != null) selected = null else onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") }
        })
        val current = selected
        if (current == null) {
            OutlinedTextField(query, onValueChange = { query = it }, label = { Text("ابحث باسم القارئ") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true)
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error) TextButton(onClick = { retry++ }) { Text("تعذر جلب القراء. اضغط لإعادة المحاولة") }
            val normalized = normalizeReciter(query)
            val filtered = reciters.filter { normalizeReciter(it.name + it.riwayah).contains(normalized) }
            if (cached) Text("قائمة محفوظة سابقًا. التحميل الجديد يحتاج إلى إنترنت.", Modifier.padding(horizontal = 16.dp))
            Text("${reciters.map { it.name }.distinct().size} قارئ • مصدر المكتبة: mp3quran.net", Modifier.padding(16.dp))
            LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { r ->
                    val chosen = r.id == chosenReciter.id
                    Card(modifier = Modifier.fillMaxWidth().testTag("online_reciter_${r.id}")) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (chosen) Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "القارئ المختار",
                                        tint = com.example.ui.theme.GoldAccent,
                                        modifier = Modifier.padding(end = 6.dp).testTag("online_reciter_selected")
                                    )
                                    Text(r.name, style = MaterialTheme.typography.titleMedium)
                                }
                                Text("${r.riwayah} • ${r.availableSurahs?.size ?: 114} سورة", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(
                                onClick = {
                                    vm.selectReciter(r)
                                    val first = QuranDataProvider.surahList.firstOrNull { r.availableSurahs?.contains(it.number) != false }
                                    if (first != null) vm.playSurahRecitation(r, first)
                                },
                                modifier = Modifier.testTag("online_reciter_play_${r.id}")
                            ) { Icon(Icons.Default.PlayArrow, "اسمع ${r.name}") }
                            IconButton(onClick = { selected = r; vm.selectReciter(r) }) { Icon(Icons.Default.Menu, "سور القارئ وتحميلها") }
                        }
                    }
                }
            }
        } else {
            Text("${current.riwayah}\nحمّل السورة مرة واحدة للاستماع بدون إنترنت.", Modifier.padding(16.dp))
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(QuranDataProvider.surahList.filter { current.availableSurahs?.contains(it.number) != false }, key = { it.number }) { surah ->
                    val status = states["${current.id}_${surah.number}"] ?: vm.downloadManager.status(current.id, surah.number)
                    Card { Row(Modifier.fillMaxWidth().padding(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("${surah.number}. ${surah.name}")
                            Text(when(status) { is SurahDownloadStatus.Downloaded -> "محملة بدون نت"; is SurahDownloadStatus.Downloading -> "جار التحميل ${(status.progress * 100).toInt()}٪"; is SurahDownloadStatus.Failed -> "فشل التحميل. اضغط لإعادة المحاولة"; else -> "متاحة للاستماع والتحميل" }, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { vm.playSurahRecitation(current, surah) }) { Icon(Icons.Default.PlayArrow, "تشغيل") }
                        IconButton(enabled = status !is SurahDownloadStatus.Downloading && status !is SurahDownloadStatus.Downloaded, onClick = { vm.downloadSurah(current, surah) }) { Icon(Icons.Default.Download, "تحميل") }
                    } }
                }
            }
        }
    }
}
private fun normalizeReciter(s: String) = s.replace(Regex("[ًٌٍَُِّْـ]"), "").replace('أ','ا').replace('إ','ا').replace('آ','ا').replace('ى','ي').trim()
