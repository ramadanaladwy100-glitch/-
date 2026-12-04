package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
                title = { Text("التنزيلات", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع", tint = MaterialTheme.colorScheme.primary) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { inner ->
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(inner).padding(24.dp), contentAlignment = Alignment.Center) {
                Text("لسه ماحملتش أي سورة. حمّل سورة من أي قارئ وهتظهر هنا وتشتغل من غير إنترنت.", modifier = Modifier.testTag("downloads_empty"))
            }
        } else {
            val grouped = items.groupBy { it.reciterName }
            LazyColumn(Modifier.fillMaxSize().padding(inner).testTag("downloads_list"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                IconButton(onClick = { viewModel.deleteSurahDownload(d.reciterId, d.surahNumber); revision++ }) { Icon(Icons.Default.Delete, "حذف") }
                            }
                        }
                    }
                }
            }
        }
    }
}
