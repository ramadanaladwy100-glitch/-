package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.MedallionTapButton
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.delay

private data class Clip(val res: Int, val title: String, val seconds: Int)

private val CLIPS = listOf(
    Clip(R.raw.minshawi_salawat_1, "الصلاة على النبي ﷺ — ١", 32),
    Clip(R.raw.minshawi_salawat_2, "الصلاة على النبي ﷺ — ٢", 12),
    Clip(R.raw.minshawi_salawat_3, "الصلاة على النبي ﷺ — ٣", 11),
    Clip(R.raw.minshawi_salawat_4, "الصلاة على النبي ﷺ — ٤", 10),
    Clip(R.raw.minshawi_salawat_5, "الصلاة على النبي ﷺ — ٥", 13)
)

/**
 * الصلاة على النبي بصوت الشيخ محمد صديق المنشاوي (تسجيلات الخمسينيات والستينيات).
 * الصوت من تسجيل متداول، نُظِّف واتوحّد مستواه، والتسجيل ملك صاحبه ومصدره مذكور.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinshawiSalawatScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingIndex by remember { mutableIntStateOf(-1) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }

    fun stop() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
        playingIndex = -1
        positionMs = 0
        durationMs = 0
    }

    fun play(index: Int) {
        if (playingIndex == index) { stop(); return }
        stop()
        try {
            val mp = MediaPlayer.create(context, CLIPS[index].res) ?: return
            mp.setOnCompletionListener { stop() }
            mp.start()
            player = mp
            playingIndex = index
            durationMs = mp.duration
        } catch (_: Exception) { stop() }
    }

    // تحديث موضع التشغيل للشريط
    LaunchedEffect(playingIndex) {
        while (playingIndex >= 0) {
            try { positionMs = player?.currentPosition ?: 0 } catch (_: Exception) {}
            delay(400)
        }
    }
    DisposableEffect(Unit) { onDispose { stop() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الصلاة على النبي — المنشاوي", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = { stop(); onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = Modifier.testTag("minshawi_screen")
    ) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(10.dp, 6.dp, 10.dp, 90.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MedallionTapButton(
                        diameter = 132.dp,
                        centreText = "\uFDFA",
                        onTap = { play(if (playingIndex >= 0) playingIndex else 0) }
                    )
                    Text(
                        "الشيخ محمد صديق المنشاوي (١٩٢٠–١٩٦٩)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        "تسجيلات من الخمسينيات والستينيات، نُظّف صوتها واتوحّد مستواها. الصوت ملك صاحبه، والتطبيق بيشغّله من ملف مضمّن.",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            itemsIndexed(CLIPS) { index, clip ->
                val isPlaying = playingIndex == index
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth().clickable { play(index) }.testTag("minshawi_clip_$index")
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(40.dp).background(
                                    if (isPlaying) MaterialTheme.colorScheme.primary else GoldAccent.copy(alpha = 0.25f),
                                    RoundedCornerShape(50)
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isPlaying) Color.White else MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(clip.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text("${clip.seconds} ثانية", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isPlaying && durationMs > 0) {
                            LinearProgressIndicator(
                                progress = { (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    "المصدر: تسجيل متداول للشيخ المنشاوي، منسوب له. لو ثبت إن حد من الورثة عنده اعتراض، بيتشال من التطبيق.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
        }
    }
}
