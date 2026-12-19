package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.QadaStore
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

/**
 * عدّاد القضاء: صيام رمضان والصلوات الفايتة، كل واحد بعدّاد بيزيد وينقص
 * و«خلصت» لما تخلصه. الأرقام محفوظة على الموبايل وباقية بعد تحديث التطبيق.
 */
@Composable
fun QadaScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val total = QadaStore.total(ctx)
    val doneCount = QadaStore.doneCount(ctx)
    SubScaffold("قضاء الفوائت", onBack) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
            modifier = Modifier.fillMaxWidth().testTag("qada_header")
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("الباقي عليك", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                Text("$total", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (doneCount == 0) "لسه مفيش بند خلص" else "خلصت $doneCount من ${QadaStore.all.size}",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp
                )
            }
        }

        QadaRow(QadaStore.FASTING, tick) { tick++ }
        Text("الصلوات", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GoldAccent)
        QadaStore.prayers.forEach { key -> QadaRow(key, tick) { tick++ } }

        Text(
            "العداد محفوظ على موبايلك لوحده، وبيفضل زي ما هو بعد ما تقفل التطبيق وبعد تحديثه.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "«خلصت» بتصفّر عدّاد البند وتعلّمه إنه خلص؛ لو زاد تاني اضغط + ويرجع يعدّ.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QadaRow(key: String, tick: Int, onChange: () -> Unit) {
    val ctx = LocalContext.current
    val count = QadaStore.count(ctx, key)
    val done = QadaStore.done(ctx, key)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("qada_row_$key")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(QadaStore.title(key), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        when {
                            done -> "خلصت ✓"
                            count == 0 -> "مفيش باقي"
                            else -> "$count ${QadaStore.unit(key)}"
                        },
                        fontSize = 13.sp,
                        color = if (done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    Modifier.size(34.dp).background(MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$count", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                IconButton(
                    onClick = { QadaStore.add(ctx, key, -1); onChange() },
                    modifier = Modifier.testTag("qada_dec_$key")
                ) { Icon(Icons.Default.Remove, "أنقص واحد") }
                IconButton(
                    onClick = { QadaStore.add(ctx, key, 1); onChange() },
                    modifier = Modifier.testTag("qada_inc_$key")
                ) { Icon(Icons.Default.Add, "زوّد واحد") }
            }
            OutlinedButton(
                onClick = {
                    if (done) QadaStore.reopen(ctx, key) else QadaStore.markDone(ctx, key)
                    onChange()
                },
                modifier = Modifier.fillMaxWidth().testTag("qada_done_$key")
            ) {
                Icon(Icons.Default.Check, null, tint = if (done) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (done) "  رجّعه" else "  خلصت")
            }
        }
    }
}
