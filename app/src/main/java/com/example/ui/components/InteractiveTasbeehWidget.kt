package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlinx.coroutines.launch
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
    TasbeehTheme(Color(0xFF3E2C5A), Color(0xFF7A639E), Color(0xFFB4A6CC), Color(0xFFF7F3FB), Color(0xFF6A5390), Color(0xFF2E2145)),
    // أزرق ليلي
    TasbeehTheme(Color(0xFF12233D), Color(0xFF3C5C86), Color(0xFF8FA9C9), Color(0xFFEFF4FB), Color(0xFF4E79B0), Color(0xFF0A1626)),
    // وردي هادي
    TasbeehTheme(Color(0xFF6E2A3A), Color(0xFFB06A7A), Color(0xFFD6AAB4), Color(0xFFFDF2F4), Color(0xFFB0566A), Color(0xFF4A1B26)),
    // أخضر بحري
    TasbeehTheme(Color(0xFF0C3B47), Color(0xFF3E8593), Color(0xFF9AC3CB), Color(0xFFF0F8FA), Color(0xFF2E7C8A), Color(0xFF08262E)),
    // رملي فاتح
    TasbeehTheme(Color(0xFF7A6238), Color(0xFFB99E6A), Color(0xFFDCC9A6), Color(0xFFFDF8EE), Color(0xFF8A6D3B), Color(0xFF54421F))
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
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("tarteeli_tasbeeh", Context.MODE_PRIVATE) }

    var themeIdx by remember { mutableIntStateOf(prefs.getInt("theme_idx", 0).coerceIn(0, TASBEEH_THEMES.size - 1)) }
    var soundOn by remember { mutableStateOf(prefs.getBoolean("sound_on", true)) }
    var vibrateOn by remember { mutableStateOf(prefs.getBoolean("vibrate_on", true)) }
    var soundStyle by remember { mutableIntStateOf(prefs.getInt("sound_style", 0)) }
    var target by remember(preset.id) { mutableIntStateOf(prefs.getInt("target_" + preset.id, preset.defaultTarget)) }
    var showTargetDialog by remember { mutableStateOf(false) }

    // مكافأة كل ١٠٠ عده: كليب «بارك الله فيك» + بانر صغير
    var showReward by remember { mutableStateOf(false) }
    var rewardLast by remember { mutableIntStateOf(currentCount) }
    LaunchedEffect(currentCount) {
        if (currentCount > rewardLast && currentCount > 0 && currentCount % 100 == 0) {
            com.example.data.audio.RewardSound.play(context)
            showReward = true
            kotlinx.coroutines.delay(1700)
            showReward = false
        }
        rewardLast = currentCount
    }

    val theme = TASBEEH_THEMES[themeIdx]
    val rounds = if (target > 0) currentCount / target + 1 else 1
    val presetIndex = presets.indexOfFirst { it.id == preset.id }.let { if (it < 0) 0 else it }

    val toneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 55)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try { toneGenerator?.release() } catch (_: Exception) {}
        }
    }

    fun tick() {
        if (vibrateOn) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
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
                val tone = when (soundStyle) {
                    1 -> ToneGenerator.TONE_PROP_BEEP
                    2 -> ToneGenerator.TONE_PROP_BEEP2
                    else -> ToneGenerator.TONE_PROP_ACK
                }
                toneGenerator?.startTone(tone, if (soundStyle == 0) 40 else 90)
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
            com.example.ui.components.RewardBanner(visible = showReward)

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
                    }, modifier = Modifier.testTag("tasbeeh_sound_toggle")) {
                        Icon(
                            imageVector = if (soundOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "الصوت",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = {
                        vibrateOn = !vibrateOn
                        prefs.edit().putBoolean("vibrate_on", vibrateOn).apply()
                    }, modifier = Modifier.testTag("tasbeeh_vibrate_toggle")) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = "الاهتزاز",
                            tint = if (vibrateOn) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(22.dp)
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
                            modifier = Modifier.testTag("tasbeeh_next_btn")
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

            // شاشة LCD زي السبحات الإلكترونية
            val lcdFrac = if (target > 0) (currentCount % target).toFloat() / target else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF07130E))
                    .border(2.dp, theme.cardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "العداد",
                        fontSize = 10.sp,
                        letterSpacing = 3.sp,
                        color = Color(0xFF2F7A57),
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "\u2066$currentCount\u2069",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 48.sp,
                            letterSpacing = 3.sp,
                            color = Color(0xFF5CF2A0),
                            modifier = Modifier.testTag("tasbeeh_counter_text")
                        )
                        Text(
                            text = " / $target",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF2F9A6B),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF123326))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(lcdFrac.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Color(0xFF3FD98A))
                        )
                    }
                    Text(
                        text = "الجولات: $rounds",
                        fontSize = 11.sp,
                        color = Color(0xFF2F9A6B),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // الزرار الدائري الكبير
            val pressInteraction = remember { MutableInteractionSource() }
            val isPressed by pressInteraction.collectIsPressedAsState()
            val btnScale by animateFloatAsState(
                targetValue = if (isPressed) 0.93f else 1f,
                label = "tasbeehBtnScale"
            )
            // السبحة حوالين الزرار: نفس حركة عدّاد «الصلاة على النبي» — كل دوسة بيلفّ حبة واحدة
            val beadRotation = remember { Animatable(0f) }
            val beadsCount = 33f
            val beadStep = 360f / beadsCount
            Box(
                modifier = Modifier
                    .size(232.dp)
                    .testTag("tasbeeh_bead_ring"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().testTag("tasbeeh_bead_canvas")) {
                    val beads = 33
                    val ringR = size.minDimension / 2f - 7.dp.toPx()
                    val beadR = 6.dp.toPx()
                    rotate(beadRotation.value) {
                        for (i in 0 until beads) {
                            val a = Math.toRadians((-90.0 + i * 360.0 / beads))
                            val c = Offset(
                                center.x + ringR * cos(a).toFloat(),
                                center.y + ringR * sin(a).toFloat()
                            )
                            // حبة مميزة عند علامة البداية عشان اللف يبان
                            val marked = i == 0
                            drawCircle(color = theme.string.copy(alpha = 0.30f), radius = beadR + 1.4.dp.toPx(), center = c)
                            drawCircle(color = if (marked) GoldAccent else theme.bead, radius = if (marked) beadR * 1.35f else beadR, center = c)
                            drawCircle(
                                color = theme.beadSheen,
                                radius = beadR * 0.34f,
                                center = Offset(c.x - beadR * 0.3f, c.y - beadR * 0.35f)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .graphicsLayer {
                            scaleX = btnScale
                            scaleY = btnScale
                        }
                        .shadow(14.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(theme.beadSheen, theme.bead, theme.string)))
                        .clickable(
                            interactionSource = pressInteraction,
                            indication = null
                        ) {
                            // اللفة بتبدأ مع اللمسة نفسها، والعداد بيتزوّد بعده
                            scope.launch { beadRotation.animateTo(beadRotation.value + beadStep, tween(320, easing = FastOutSlowInEasing)) }
                            tick()
                            onTap()
                        }
                        .testTag("tasbeeh_counter_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(9.dp)) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 9.dp.toPx())
                        )
                        if (lcdFrac > 0f) {
                            drawArc(
                                color = GoldAccent,
                                startAngle = -90f,
                                sweepAngle = 360f * lcdFrac.coerceIn(0f, 1f),
                                useCenter = false,
                                style = Stroke(width = 9.dp.toPx())
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "سبّح",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "اضغط هنا",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // تصفير العدّاد: تحت الزرار، بعيد عن شاشة LCD
            TextButton(
                onClick = onReset,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("tasbih_reset_label")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "تصفير العدّاد",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // نوع صوت النقرة
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الصوت",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                listOf("نقرة" to 0, "جرس" to 1, "وتري" to 2).forEach { (label, idx) ->
                    FilterChip(
                        selected = soundStyle == idx && soundOn,
                        onClick = {
                            soundStyle = idx
                            soundOn = true
                            prefs.edit().putInt("sound_style", idx).putBoolean("sound_on", true).apply()
                        },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.testTag("tasbeeh_sound_$idx")
                    )
                }
            }

            // Bottom row: edit target (pencil) + theme (palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showTargetDialog = true }, modifier = Modifier.testTag("tasbeeh_edit_btn")) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "تعديل الهدف",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = {
                    themeIdx = (themeIdx + 1) % TASBEEH_THEMES.size
                    prefs.edit().putInt("theme_idx", themeIdx).apply()
                }, modifier = Modifier.testTag("tasbeeh_theme_btn")) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "تغيير الشكل",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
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
