package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.recorder.PreviewBundle
import com.example.data.recorder.QuranAudioSettings
import com.example.data.recorder.RecitationPreset
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TarteelyUiFont
import java.util.Locale

private fun formatClock(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val m = total / 60L
    val s = total % 60L
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private fun formatDb(db: Float): String =
    if (db <= -90f) "صامت" else String.format(Locale.US, "%.1f dB", db)

@Composable
fun RecitationPresetGrid(
    selected: RecitationPreset,
    darkSurface: Boolean = false,
    onSelect: (RecitationPreset) -> Unit
) {
    val presets = RecitationPreset.entries
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { preset ->
                    val isSel = preset == selected
                    val bg = when {
                        darkSurface && isSel -> Color(0xFFF0C85C)
                        darkSurface -> Color.White.copy(alpha = 0.08f)
                        isSel -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    }
                    val fg = when {
                        darkSurface && isSel -> Color(0xFF062C23)
                        darkSurface -> Color(0xFFFFFDF5)
                        isSel -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val subFg = when {
                        darkSurface && isSel -> Color(0xFF0A3D31).copy(alpha = 0.85f)
                        darkSurface -> Color(0xFFDCE7DF).copy(alpha = 0.8f)
                        isSel -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = { onSelect(preset) },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(
                            width = if (isSel) 1.2.dp else 0.8.dp,
                            color = if (darkSurface) {
                                if (isSel) Color(0xFFF0C85C) else Color(0xFFF0C85C).copy(alpha = 0.30f)
                            } else {
                                if (isSel) MaterialTheme.colorScheme.primary else GoldAccent.copy(alpha = 0.30f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("preset_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = preset.label,
                                fontFamily = TarteelyUiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.subtitle,
                                fontFamily = TarteelyUiFont,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = subFg,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecorderMasteringPanel(
    settings: QuranAudioSettings,
    onSettingsChange: (QuranAudioSettings) -> Unit,
    onResetDefaults: () -> Unit,
    previewBundle: PreviewBundle?,
    rendering: Boolean,
    isPlaying: Boolean,
    playingEnhanced: Boolean,
    positionMs: Int,
    durationMs: Int,
    onTogglePlay: () -> Unit,
    onToggleAbMode: (Boolean) -> Unit,
    onSeek: (Int) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    saving: Boolean,
    editingExistingTitle: String?,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    var showAdvanced by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("mastering_panel")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Reset Defaults Button
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Icon(
                            Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            if (editingExistingTitle != null) "إعادة تحسين: $editingExistingTitle"
                            else "معالجة وتحسين صوت التلاوة",
                            fontFamily = TarteelyUiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "معالجة صوتية حقيقية تحافظ على طبقة صوتك ومخارج الحروف",
                            fontFamily = TarteelyUiFont,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.testTag("reset_dsp_defaults")
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "إعادة الإعدادات الافتراضية",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Live Waveform & Synchronized A/B Preview Box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Instant A/B Compare Segmented Selector
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "مقارنة:",
                            fontFamily = TarteelyUiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AbModeChip(
                            label = "الأصلي",
                            selected = !playingEnhanced,
                            modifier = Modifier.weight(1f).testTag("ab_raw_button"),
                            onClick = { onToggleAbMode(false) }
                        )
                        AbModeChip(
                            label = "المحسّن",
                            selected = playingEnhanced,
                            modifier = Modifier.weight(1f).testTag("ab_enhanced_button"),
                            onClick = { onToggleAbMode(true) }
                        )
                    }

                    // Interactive Waveform Scrubber
                    val waveform = if (playingEnhanced) {
                        previewBundle?.enhancedWaveform.orEmpty()
                    } else {
                        previewBundle?.rawWaveform.orEmpty()
                    }
                    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledIconButton(
                            onClick = onTogglePlay,
                            enabled = !rendering,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (playingEnhanced) MaterialTheme.colorScheme.primary else GoldAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(48.dp).testTag("preview_play_button")
                        ) {
                            if (rendering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف المعاينة" else "تشغيل المعاينة"
                                )
                            }
                        }

                        Column(Modifier.weight(1f)) {
                            WaveformBar(
                                bars = waveform,
                                progress = progress,
                                activeColor = if (playingEnhanced) EmeraldPrimary else GoldAccent,
                                inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                onSeekFraction = { frac ->
                                    if (durationMs > 0) onSeek((frac * durationMs).toInt())
                                }
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    formatClock(positionMs.toLong()),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (rendering) "جارٍ تجهيز الصوت..."
                                    else if (playingEnhanced) "وضع الاستماع: المحسّن"
                                    else "وضع الاستماع: الأصلي الخام",
                                    fontFamily = TarteelyUiFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (playingEnhanced) MaterialTheme.colorScheme.primary else GoldAccent
                                )
                                Text(
                                    formatClock(durationMs.toLong()),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Measured Before / After DSP Metrics
                    val res = previewBundle?.result
                    if (res != null) {
                        val inFloor = res.inputStats.noiseFloorDb
                        val outFloor = res.outputStats.noiseFloorDb
                        val peakDb = res.outputStats.peakDb
                        val clips = res.outputStats.clippingSamples
                        val tailSec = res.tailFramesAdded.toFloat() / res.sampleRate.coerceAtLeast(1)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MetricPill(
                                label = "الضوضاء",
                                value = if (settings.denoiseEnabled && settings.enhanceEnabled)
                                    "${formatDb(outFloor)}" else formatDb(inFloor),
                                sub = if (outFloor < inFloor - 1f) "أهدأ بـ ${String.format(Locale.US, "%.0f", inFloor - outFloor)} dB"
                                else "طبيعية",
                                modifier = Modifier.weight(1f)
                            )
                            MetricPill(
                                label = "الذروة",
                                value = formatDb(peakDb),
                                sub = if (clips == 0) "بدون تشويه ✓" else "تشويه: $clips",
                                highlightGood = clips == 0,
                                modifier = Modifier.weight(1f)
                            )
                            MetricPill(
                                label = "الجودة",
                                value = "${res.sampleRate / 1000} kHz",
                                sub = if (tailSec >= 0.2f) "ذيل صدى ${String.format(Locale.US, "%.1f", tailSec)}ث"
                                else "WAV نقي",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Ready-Made Studio Presets
            Text(
                "أنماط صوتية جاهزة",
                fontFamily = TarteelyUiFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
            RecitationPresetGrid(
                selected = settings.preset,
                darkSurface = false,
                onSelect = { preset ->
                    onSettingsChange(
                        preset.toDefaultSettings(
                            useHighRes48k = settings.useHighRes48k,
                            useHardwareNs = settings.useHardwareNs
                        )
                    )
                }
            )

            // Master Enhance & Noise Removal Toggles
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            MasterToggleRow(
                title = "تحسين الصوت",
                subtitle = "تفعيل محرك المعالجة الاحترافي بالكامل",
                checked = settings.enhanceEnabled,
                testTag = "toggle_enhance",
                onCheckedChange = { enabled ->
                    onSettingsChange(
                        settings.copy(
                            enhanceEnabled = enabled,
                            preset = if (!enabled) RecitationPreset.NATURAL_RAW else if (settings.preset == RecitationPreset.NATURAL_RAW) RecitationPreset.PURE_QURAN else settings.preset
                        )
                    )
                }
            )

            AnimatedVisibility(visible = settings.enhanceEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Denoise Toggle + Strength
                    MasterToggleRow(
                        title = "إزالة الضوضاء",
                        subtitle = "تقليل طنين الغرفة بذكاء دون إضعاف مخارج الحروف",
                        checked = settings.denoiseEnabled,
                        testTag = "toggle_denoise",
                        onCheckedChange = { onSettingsChange(settings.copy(denoiseEnabled = it)) }
                    )
                    AnimatedVisibility(visible = settings.denoiseEnabled) {
                        LabeledSlider(
                            label = "قوة إزالة الضوضاء",
                            valueText = "${(settings.denoiseStrength * 100).toInt()}٪",
                            value = settings.denoiseStrength,
                            onValueChange = { onSettingsChange(settings.copy(denoiseStrength = it)) }
                        )
                    }

                    // Reverb Toggle + Amount
                    MasterToggleRow(
                        title = "صدى المسجد (Reverb)",
                        subtitle = "محاكاة رحابة المسجد مع فصل زمني يحافظ على التجويد",
                        checked = settings.reverbEnabled,
                        testTag = "toggle_reverb",
                        onCheckedChange = { onSettingsChange(settings.copy(reverbEnabled = it)) }
                    )
                    AnimatedVisibility(visible = settings.reverbEnabled) {
                        LabeledSlider(
                            label = "شدة الصدى",
                            valueText = "${(settings.reverbAmount * 100).toInt()}٪",
                            value = settings.reverbAmount,
                            onValueChange = { onSettingsChange(settings.copy(reverbAmount = it)) }
                        )
                    }

                    // Clarity EQ Slider
                    LabeledSlider(
                        label = "نقاء الصوت ووضوح الحروف (EQ)",
                        valueText = "${(settings.clarity * 100).toInt()}٪",
                        value = settings.clarity,
                        onValueChange = { onSettingsChange(settings.copy(clarity = it)) }
                    )

                    // Warmth Slider
                    LabeledSlider(
                        label = "دفء الصوت",
                        valueText = "${(settings.warmth * 100).toInt()}٪",
                        value = settings.warmth,
                        onValueChange = { onSettingsChange(settings.copy(warmth = it)) }
                    )

                    // Master Effects Level (Wet/Dry Mix)
                    LabeledSlider(
                        label = "مستوى المؤثرات الكلي",
                        valueText = "${(settings.effectsMix * 100).toInt()}٪",
                        value = settings.effectsMix,
                        onValueChange = { onSettingsChange(settings.copy(effectsMix = it)) }
                    )

                    // Collapsible Advanced Studio Dynamics
                    Surface(
                        onClick = { showAdvanced = !showAdvanced },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    "إعدادات الديناميكية المتقدمة (Compressor • Limiter)",
                                    fontFamily = TarteelyUiFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    AnimatedVisibility(visible = showAdvanced) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MasterToggleRow(
                                title = "ضاغط الصوت (Compressor)",
                                subtitle = "موازنة لطيفة بين المقاطع الهادئة والعالية",
                                checked = settings.compressorEnabled,
                                testTag = "toggle_compressor",
                                onCheckedChange = { onSettingsChange(settings.copy(compressorEnabled = it)) }
                            )
                            MasterToggleRow(
                                title = "مانع التشويه (Limiter)",
                                subtitle = "يمنع تكسّر أو تشويه الصوت عند الارتفاع المفاجئ",
                                checked = settings.limiterEnabled,
                                testTag = "toggle_limiter",
                                onCheckedChange = { onSettingsChange(settings.copy(limiterEnabled = it)) }
                            )
                            MasterToggleRow(
                                title = "الضبط التلقائي للمستوى",
                                subtitle = "يرفع التسجيلات المنخفضة دون رفع ضجيج السكتات",
                                checked = settings.autoLevelEnabled,
                                testTag = "toggle_auto_level",
                                onCheckedChange = { onSettingsChange(settings.copy(autoLevelEnabled = it)) }
                            )
                            MasterToggleRow(
                                title = "تسجيل WAV فائق الدقة (48 kHz)",
                                subtitle = "للتسجيلات القادمة (يعود تلقائيًا إلى 44.1 kHz إن لم يدعمه الهاتف)",
                                checked = settings.useHighRes48k,
                                testTag = "toggle_48k",
                                onCheckedChange = { onSettingsChange(settings.copy(useHighRes48k = it)) }
                            )
                            MasterToggleRow(
                                title = "إزالة ضوضاء النظام (للمكالمات)",
                                subtitle = "مغلقة افتراضيًا حتى لا تتأثر مخارج الحروف — فعّلها فقط في ضجيج شديد",
                                checked = settings.useHardwareNs,
                                testTag = "toggle_hw_ns",
                                onCheckedChange = { onSettingsChange(settings.copy(useHardwareNs = it)) }
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                Text(
                                    "تعمل كل المؤثرات محليًا 100٪ بدون إنترنت أو اشتراكات ولا تغيّر طبقة صوتك الأصلية.",
                                    fontFamily = TarteelyUiFont,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Reset defaults button (clear visible text control)
            TextButton(
                onClick = onResetDefaults,
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("إعادة الإعدادات الافتراضية", fontFamily = TarteelyUiFont, fontSize = 12.sp)
            }

            // Save Title + Save / Cancel Actions
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("اسم التلاوة (مثلًا: سورة الفاتحة)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("recording_title")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSave,
                    enabled = !saving && !rendering,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1.2f).heightIn(min = 50.dp).testTag("save_recording_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("جارٍ الحفظ...", fontFamily = TarteelyUiFont, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (editingExistingTitle != null) "حفظ التعديل (WAV)" else "حفظ التلاوة (WAV)",
                            fontFamily = TarteelyUiFont,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !saving,
                    modifier = Modifier.weight(0.8f).heightIn(min = 50.dp).testTag("cancel_recording_button")
                ) {
                    Text("إلغاء", fontFamily = TarteelyUiFont, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AbModeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                fontFamily = TarteelyUiFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MasterToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontFamily = TarteelyUiFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                fontFamily = TarteelyUiFont,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontFamily = TarteelyUiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    valueText,
                    fontFamily = TarteelyUiFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = GoldAccent,
                activeTrackColor = EmeraldPrimary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        )
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    sub: String,
    highlightGood: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            0.7.dp,
            if (highlightGood) EmeraldPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
    ) {
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontFamily = TarteelyUiFont, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (highlightGood) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                sub,
                fontFamily = TarteelyUiFont,
                fontSize = 9.sp,
                color = if (highlightGood) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WaveformBar(
    bars: List<Float>,
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    onSeekFraction: (Float) -> Unit
) {
    val display = if (bars.isEmpty()) List(48) { 0.16f } else bars
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .pointerInput(display.size) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
    ) {
        val count = display.size
        val slotW = size.width / count
        val barW = (slotW * 0.58f).coerceAtLeast(2f)
        val cy = size.height / 2f
        val maxH = size.height * 0.90f
        for (i in 0 until count) {
            val h = (display[i].coerceIn(0.08f, 1f) * maxH).coerceAtLeast(4f)
            val x = i * slotW + (slotW - barW) / 2f
            val isPlayed = (i.toFloat() / count) <= progress
            drawRoundRect(
                color = if (isPlayed) activeColor else inactiveColor,
                topLeft = Offset(x, cy - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
