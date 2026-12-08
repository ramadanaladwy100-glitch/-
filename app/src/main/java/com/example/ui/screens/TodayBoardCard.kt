package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.KhatmaPlan
import com.example.data.more.MoreStore
import com.example.data.more.ReminderScheduler
import com.example.data.notifications.AlarmClock
import com.example.ui.components.AlarmCountdownText
import com.example.ui.components.AlarmMissCard
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.TarteeliViewModel

/** لوحة اليوم: ورد الختمة، أذكار الصباح/المساء، والقبلة في مكان واحد. */
@Composable
fun TodayBoardCard(viewModel: TarteeliViewModel) {
    val ctx = LocalContext.current
    val khatmat by viewModel.khatmat.collectAsState()
    val active = khatmat.firstOrNull { !it.isCompleted && it.currentPagesRead < it.totalPages }
    var morningDone by remember { mutableStateOf(MoreStore.azkarDone(ctx, MoreStore.K_MORNING)) }
    var eveningDone by remember { mutableStateOf(MoreStore.azkarDone(ctx, MoreStore.K_EVENING)) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("today_board")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("لوحة اليوم", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)

            Surface(
                color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { viewModel.openMore("WIRD") }.testTag("board_khatma")
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("📖 ختمتك", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        if (active != null) KhatmaPlan.daySummary(active, MoreStore.khatmaDoneDays(ctx, active.id).size) else "لسه مفيش ختمة مضافة",
                        fontSize = 14.sp, fontWeight = FontWeight.Medium
                    )
                    if (active == null) {
                        Button(
                            onClick = { viewModel.openMore("WIRD") },
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("board_start_khatma"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("➕ ابدأ ختمة جديدة", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                BoardChip(
                    "🌅 أذكار الصباح", morningDone, Modifier.weight(1f).testTag("board_morning"),
                    onClick = { morningDone = !morningDone; MoreStore.setAzkarDone(ctx, MoreStore.K_MORNING, morningDone) },
                    sub = {
                        AlarmCountdownText(
                            alarmKey = AlarmClock.remKey(MoreStore.K_MORNING),
                            enabled = MoreStore.remEnabled(ctx, MoreStore.K_MORNING),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            onStale = { ReminderScheduler.rescheduleAll(ctx) }
                        )
                    }
                )
                BoardChip(
                    "🌇 أذكار المساء", eveningDone, Modifier.weight(1f).testTag("board_evening"),
                    onClick = { eveningDone = !eveningDone; MoreStore.setAzkarDone(ctx, MoreStore.K_EVENING, eveningDone) },
                    sub = {
                        AlarmCountdownText(
                            alarmKey = AlarmClock.remKey(MoreStore.K_EVENING),
                            enabled = MoreStore.remEnabled(ctx, MoreStore.K_EVENING),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            onStale = { ReminderScheduler.rescheduleAll(ctx) }
                        )
                    }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { viewModel.openQibla() }, modifier = Modifier.weight(1f).testTag("board_qibla")) { Text("🧭 القبلة", color = MaterialTheme.colorScheme.primary) }
                OutlinedButton(onClick = { viewModel.setTab(com.example.ui.viewmodel.AppNavTab.AZKAR) }, modifier = Modifier.weight(1f).testTag("board_azkar")) { Text("📿 الأذكار", color = MaterialTheme.colorScheme.primary) }
            }

            // لو تنبيه كان مفروض يشتغل وفات، بيظهر هنا بوقته بالظبط
            AlarmMissCard()
        }
    }
}

@Composable
private fun BoardChip(
    label: String,
    done: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    sub: @Composable (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (done) EmeraldPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable { onClick() }
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(if (done) "✓ تمت" else "اضغط عند الانتهاء", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (sub != null) {
                Spacer(Modifier.height(4.dp))
                sub()
            }
        }
    }
}
