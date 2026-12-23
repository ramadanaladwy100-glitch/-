package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.hajj.HajjDataProvider
import com.example.data.hajj.HajjStep
import com.example.data.hajj.HajjTrack
import com.example.ui.theme.Brand

private const val HAJJ_PREFS = "tarteeli_hajj_progress"
private val Gold: Color get() = com.example.ui.theme.GoldAccent

/** دليل الحج والعمرة: خطوات مرتبة + متابعة إنجاز محفوظة على الجهاز. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HajjScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var track by remember { mutableStateOf(HajjTrack.UMRAH) }
    var done by remember { mutableStateOf(loadDone(ctx)) }
    val steps = remember(track) { HajjDataProvider.byTrack(track) }
    val doneCount = steps.count { done.contains(it.id) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("دليل الحج والعمرة", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.testTag("hajj_screen")
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = track == HajjTrack.UMRAH,
                        onClick = { track = HajjTrack.UMRAH },
                        label = { Text("العمرة") },
                        modifier = Modifier.testTag("hajj_track_umrah")
                    )
                    FilterChip(
                        selected = track == HajjTrack.HAJJ,
                        onClick = { track = HajjTrack.HAJJ },
                        label = { Text("الحج") },
                        modifier = Modifier.testTag("hajj_track_hajj")
                    )
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Gold.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth().testTag("hajj_progress")
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Mosque, contentDescription = null, tint = Gold)
                            Spacer(Modifier.width(8.dp))
                            Text("متابعة إنجاز ${track.title}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(Modifier.weight(1f))
                            Text("$doneCount من ${steps.size}", fontSize = 13.sp, color = Gold, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { if (steps.isEmpty()) 0f else doneCount.toFloat() / steps.size },
                            modifier = Modifier.fillMaxWidth(),
                            color = Gold,
                            trackColor = Gold.copy(alpha = 0.2f)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "علّم كل منسك بعد ما تخلصه، وعلاماتك محفوظة على تليفونك.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(steps, key = { it.id }) { step ->
                HajjStepCard(
                    step = step,
                    isDone = done.contains(step.id),
                    onToggle = {
                        done = toggleDone(ctx, step.id, done)
                    }
                )
            }
            item {
                Text(
                    "المصادر: القرآن الكريم، صحيح البخاري، صحيح مسلم، وسنن أبي داود والترمذي. الصياغة بصياغة التطبيق، ومسائل الفقه على قول جمهور أهل العلم؛ ولو عندك حالة خاصة ارجع لشيخ أو كتاب مناسك معتمد.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun HajjStepCard(step: HajjStep, isDone: Boolean, onToggle: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().testTag("hajj_step_${step.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(if (isDone) Brand.primary else Gold.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    else Text("${step.order}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Gold)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).clickable { expanded = !expanded }) {
                    Text(step.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(3.dp))
                    Text(step.summary, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Checkbox(checked = isDone, onCheckedChange = { onToggle() }, modifier = Modifier.testTag("hajj_done_${step.id}"))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.clickable { expanded = !expanded },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(top = 10.dp)) {
                    step.details.forEach { line ->
                        Row(Modifier.padding(bottom = 6.dp)) {
                            Text("•", color = Gold, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text(line, fontSize = 13.sp, lineHeight = 22.sp)
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = Gold.copy(alpha = 0.10f)) {
                        Text(
                            "المصدر: ${step.source}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun loadDone(ctx: Context): Set<String> {
    val prefs = ctx.getSharedPreferences(HAJJ_PREFS, Context.MODE_PRIVATE)
    return HajjDataProvider.all.map { it.id }.filter { prefs.getBoolean(it, false) }.toSet()
}

private fun toggleDone(ctx: Context, id: String, current: Set<String>): Set<String> {
    val prefs = ctx.getSharedPreferences(HAJJ_PREFS, Context.MODE_PRIVATE)
    val now = !current.contains(id)
    prefs.edit().putBoolean(id, now).apply()
    return if (now) current + id else current - id
}
