package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

// مقاطع المنشاوي موقوفة مؤقتًا لحد ما ملكية التسجيل تتأكد (حقوق تسجيلات ما قبل ١٩٧٢ في أمريكا).
// لما تتأكد: رجّع الملفات لـ app/src/main/res/raw/minshawi_salawat_1..5.mp3 وفك التعليق عن القايمة دي.
// private val CLIPS = listOf(
//     Clip(R.raw.minshawi_salawat_1, "الصلاة على النبي — ١", 32),
//     Clip(R.raw.minshawi_salawat_2, "الصلاة على النبي — ٢", 12),
//     Clip(R.raw.minshawi_salawat_3, "الصلاة على النبي — ٣", 11),
//     Clip(R.raw.minshawi_salawat_4, "الصلاة على النبي — ٤", 10),
//     Clip(R.raw.minshawi_salawat_5, "الصلاة على النبي — ٥", 13)
// )
private val CLIPS: List<Clip> = emptyList()

/**
 * مقاطع الصلاة على النبي بصوت الشيخ محمد صديق المنشاوي (تسجيلات الخمسينيات والستينيات).
 * بتتحط جوه قسم الصلاة على النبي تحت الميدالية: ميدالية + عدّاد + المقاطع + سطر الحقوق.
 */
@Composable
fun MinshawiSalawatBlock(modifier: Modifier = Modifier) {
    if (CLIPS.isEmpty()) return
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

    LaunchedEffect(playingIndex) {
        while (playingIndex >= 0) {
            try { positionMs = player?.currentPosition ?: 0 } catch (_: Exception) {}
            delay(400)
        }
    }
    DisposableEffect(Unit) { onDispose { stop() } }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "بصوت الشيخ محمد صديق المنشاوي (١٩٢٠–١٩٦٩)",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )
        CLIPS.forEachIndexed { index, clip ->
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
        Text(
            "تسجيلات من الخمسينيات والستينيات، نُظّف صوتها واتوحّد مستواها. الصوت ملك صاحبه ومصدره مذكور. لو ثبت إن حد من الورثة عنده اعتراض، بيتشال من التطبيق.",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
        )
    }
}
