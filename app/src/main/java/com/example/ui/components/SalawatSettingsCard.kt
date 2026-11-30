package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.notifications.SalawatPrefs
import com.example.data.notifications.SalawatScheduler
import com.example.ui.theme.EmeraldPrimary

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
    var expanded by remember { mutableStateOf(false) }

    fun apply() { SalawatScheduler.reschedule(ctx) }

    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).testTag("salawat_card")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("تذكير الصلاة على النبي ﷺ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (enabled) "كل ${if (interval == 60) "ساعة" else if (interval == 120) "ساعتين" else "$interval دقيقة"}" else "متوقف",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it; SalawatPrefs.setEnabled(ctx, it); apply(); if (it) expanded = true },
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                )
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "إخفاء الخيارات" else "خيارات التذكير", color = EmeraldPrimary)
            }
            if (expanded) {
                Text("التكرار", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SalawatPrefs.INTERVALS.forEach { m ->
                        FilterChip(
                            selected = interval == m,
                            onClick = { interval = m; SalawatPrefs.setIntervalMinutes(ctx, m); apply() },
                            label = { Text(when (m) { 60 -> "كل ساعة"; 120 -> "كل ساعتين"; else -> "كل $m دقيقة" }) }
                        )
                    }
                }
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
                Spacer(Modifier.height(8.dp))
                Text("الصوت", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("بصوت" to SalawatPrefs.SOUND_DEFAULT, "اهتزاز فقط" to SalawatPrefs.SOUND_VIBRATE, "صامت" to SalawatPrefs.SOUND_SILENT).forEach { (label, mode) ->
                        FilterChip(
                            selected = sound == mode,
                            onClick = { sound = mode; SalawatPrefs.setSoundMode(ctx, mode) },
                            label = { Text(label) }
                        )
                    }
                }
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
                OutlinedButton(
                    onClick = { SalawatScheduler.scheduleTest(ctx) },
                    modifier = Modifier.fillMaxWidth().testTag("salawat_test_btn")
                ) { Text("تجربة التذكير (بعد 8 ثواني)", color = EmeraldPrimary) }
                Spacer(Modifier.height(4.dp))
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
