package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TasbeehPreset
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private data class TasbeehTheme(
    val bead: Color,
    val beadSheen: Color,
    val string: Color,
    val card: Color,
    val cardBorder: Color,
    val counter: Color
)

private val TASBEEH_THEMES = listOf(
    TasbeehTheme(Color(0xFF242424), Color(0xFF6E6E6E), Color(0xFF9C9C9C), Color(0xFFFBF5E9), GoldAccent, Color(0xFF1A1A1A)),
    TasbeehTheme(Color(0xFF0E5C46), Color(0xFF4FA488), Color(0xFF8FB8AA), Color(0xFFF3F9F5), EmeraldPrimary, Color(0xFF0B3D2E)),
    TasbeehTheme(Color(0xFF6B4A2B), Color(0xFFA9805A), Color(0xFFC4AE94), Color(0xFFFAF3EA), Color(0xFF8A6D3B), Color(0xFF4A3318)),
    TasbeehTheme(Color(0xFF3E2C5A), Color(0xFF7A639E), Color(0xFFB4A6CC), Color(0xFFF7F3FB), Color(0xFF6A5390), Color(0xFF2E2145))
)

@Composable
fun InteractiveTasbeehWidget(
    currentCount: Int,
    preset: TasbeehPreset,
    onTap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    presets: List<TasbeehPreset> = listOf(preset),
    onSelectPreset: ((TasbeehPreset) -> Unit)? = null
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tarteeli_tasbeeh", Context.MODE_PRIVATE) }

    var themeIdx by remember { mutableIntStateOf(prefs.getInt("theme_idx", 0).coerceIn(0, TASBEEH_THEMES.size - 1)) }
    var soundOn by remember { mutableStateOf(prefs.getBoolean("sound_on", true)) }
    var vibrateOn by remember { mutableStateOf(prefs.getBoolean("vibrate_on", true)) }
    var target by remember(preset.id) { mutableIntStateOf(prefs.getInt("target_" + preset.id, preset.defaultTarget)) }
    var showTargetDialog by remember { mutableStateOf(false) }

    val beadCount = 33
    val theme = TASBEEH_THEMES[themeIdx]
    val rounds = if (target > 0) currentCount / target + 1 else 1
    val presetIndex = presets.indexOfFirst { it.id == preset.id }.let { if (it < 0) 0 else it }

    // Beads slide one bead per tap
    val beadPhase by animateFloatAsState(
        targetValue = currentCount.toFloat(),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "beadPhase"
    )

    fun tick() {
        if (vibrateOn) {
            try {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                val long = target > 0 && currentCount > 0 && (currentCount + 1) % target == 0
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(if (long) 150 else 30, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(if (long) 150 else 30)
                }
            } catch (_: Exception) {}
        }
        if (soundOn) {
            try {
                ToneGenerator(AudioManager.STREAM_MUSIC, 55).startTone(ToneGenerator.TONE_PROP_ACK, 40)
            } catch (_: Exception) {}
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_tasbeeh_widget"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: toggles & reset (left) | title + position + next (right, RTL-first)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        soundOn = !soundOn
                        prefs.edit().putBoolean("sound_on", soundOn).apply()
                    }, modifier = Modifier.size(36.dp).testTag("tasbeeh_sound_toggle")) {
                        Icon(
                            imageVector = if (soundOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "الصوت",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = {
                        vibrateOn = !vibrateOn
                        prefs.edit().putBoolean("vibrate_on", vibrateOn).apply()
                    }, modifier = Modifier.size(36.dp).testTag("tasbeeh_vibrate_toggle")) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = "الاهتزاز",
                            tint = if (vibrateOn) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onReset, modifier = Modifier.size(36.dp).testTag("tasbeeh_reset_btn")) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "إعادة ضبط العداد",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "التسبيح",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text(
                            text = "${presetIndex + 1}/${presets.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        )
                    }
                    if (onSelectPreset != null && presets.size > 1) {
                        IconButton(
                            onClick = { onSelectPreset(presets[(presetIndex + 1) % presets.size]) },
                            modifier = Modifier.size(36.dp).testTag("tasbeeh_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "الذكر التالي",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Cream ornamented dhikr card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.card)
                    .border(1.5.dp, theme.cardBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp)
                    .border(0.5.dp, theme.cardBorder.copy(alpha = 0.5f), RoundedCornerShape(13.dp))
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = preset.text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = theme.counter,
                        textAlign = TextAlign.Center,
                        lineHeight = 30.sp
                    )
                )
            }

            // السبحة حوالين العدّاد: خرز بيتلف حوالين الرقم، والدوس في أي مكان بيسبّح
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(238.dp)
                        .testTag("tasbeeh_ring")
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f - 9.dp.toPx()
                    val beadR = (size.minDimension * 0.032f).coerceAtLeast(3.dp.toPx())
                    val stepA = 360f / beadCount
                    rotate(beadPhase * stepA, pivot = Offset(cx, cy)) {
                        for (i in 1 until beadCount) {
                            val a = Math.toRadians((i * stepA).toDouble())
                            val x = cx + r * cos(a).toFloat()
                            val y = cy + r * sin(a).toFloat()
                            drawCircle(color = theme.bead, radius = beadR, center = Offset(x, y))
                            drawCircle(color = theme.beadSheen, radius = beadR * 0.4f, center = Offset(x - beadR * 0.3f, y - beadR * 0.3f))
                        }
                        // الحبة الكبيرة (الإمام) فوق
                        drawCircle(color = theme.bead, radius = beadR * 1.9f, center = Offset(cx, cy - r))
                        drawCircle(color = theme.beadSheen, radius = beadR * 0.8f, center = Offset(cx, cy - r))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(172.dp)
                        .clip(CircleShape)
                        .background(theme.card)
                        .border(1.5.dp, theme.cardBorder, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            tick()
                            onTap()
                        }
                        .testTag("tasbeeh_counter_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "\u2066$currentCount\u2069",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = theme.counter
                            ),
                            modifier = Modifier.testTag("tasbeeh_counter_text")
                        )
                        Text(
                            text = "الهدف: $target",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = theme.counter.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "الجولات: $rounds",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            TextButton(
                onClick = onReset,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp).testTag("tasbeeh_reset_label")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = theme.counter
                )
                Spacer(Modifier.width(4.dp))
                Text("تصفير العدّاد", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.counter)
            }

            Text(
                text = "دوس على السبحة أو على الرقم للتسبيح",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontSize = 10.sp
                )
            )

            // Bottom row: edit target (pencil) + theme (palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showTargetDialog = true }, modifier = Modifier.size(40.dp).testTag("tasbeeh_edit_btn")) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "تعديل الهدف",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = {
                    themeIdx = (themeIdx + 1) % TASBEEH_THEMES.size
                    prefs.edit().putInt("theme_idx", themeIdx).apply()
                }, modifier = Modifier.size(40.dp).testTag("tasbeeh_theme_btn")) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "تغيير الشكل",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showTargetDialog) {
        AlertDialog(
            onDismissRequest = { showTargetDialog = false },
            confirmButton = { TextButton(onClick = { showTargetDialog = false }) { Text("تم") } },
            title = { Text("هدف الذكر: ${preset.text}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر عدد التسبيحات في الجولة:")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(33, 66, 100).forEach { t ->
                            FilterChip(
                                selected = target == t,
                                onClick = {
                                    target = t
                                    prefs.edit().putInt("target_" + preset.id, t).apply()
                                },
                                label = { Text("$t") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(500, 1000, preset.defaultTarget).distinct().forEach { t ->
                            FilterChip(
                                selected = target == t,
                                onClick = {
                                    target = t
                                    prefs.edit().putInt("target_" + preset.id, t).apply()
                                },
                                label = { Text(if (t == preset.defaultTarget) "$t (الافتراضي)" else "$t") }
                            )
                        }
                    }
                }
            }
        )
    }
}
