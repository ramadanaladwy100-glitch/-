package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.notifications.QiyamPrefs
import com.example.data.notifications.QiyamReminder
import com.example.data.notifications.SystemAlarm
import com.example.ui.components.AlarmAccessCard
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

/**
 * منبه قيام الليل: مفتاح واحد يشتغل ويقفل، والوقت بيتحسب من عشاء الليلة وفجر اللي بعدها.
 * لو إذن المنبهات الدقيقة مقفول، الشاشة بتقولها بوضوح ومش بتدّعي إن المنبه هيشتغل.
 */
@Composable
fun QiyamScreen(
    onBack: () -> Unit,
    previewPlan: QiyamReminder.Plan? = null,
    previewExactAllowed: Boolean? = null
) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(QiyamPrefs.on(ctx)) }
    var plan by remember { mutableStateOf(previewPlan ?: QiyamReminder.plan(ctx)) }
    var exact by remember { mutableStateOf(previewExactAllowed ?: SystemAlarm.exactAllowed(ctx)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exact = previewExactAllowed ?: SystemAlarm.exactAllowed(ctx)
                plan = previewPlan ?: QiyamReminder.plan(ctx)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    SubScaffold("قيام الليل", onBack) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("منبه قيام الليل", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                    Text(
                        "ينبّهك في الثلث الأخير ويشغّل صوت",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = on,
                    onCheckedChange = {
                        on = it
                        QiyamPrefs.setOn(ctx, it)
                        QiyamReminder.reschedule(ctx)
                        plan = previewPlan ?: QiyamReminder.plan(ctx)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = GoldAccent,
                        checkedBorderColor = Color.White,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.22f),
                        uncheckedBorderColor = Color.White
                    ),
                    modifier = Modifier.testTag("qiyam_switch")
                )
            }
        }

        val p = plan
        if (p != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                modifier = Modifier.fillMaxWidth().testTag("qiyam_plan")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("الليلة", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        "الثلث الأخير يبدأ ${QiyamReminder.clock(p.lastThirdAt)}",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "العشاء ${QiyamReminder.clock(p.ishaAt)} · فجر بكرة ${QiyamReminder.clock(p.fajrAt)}",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp
                    )
                    Text(
                        leftText(p.lastThirdAt),
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("qiyam_plan_missing")) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("مش لاقي مواقيت العشاء والفجر", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "افتح شاشة مواقيت الصلاة مرة عشان المواقيت تتحدّث، وبعدها ارجع هنا.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!exact) {
            Text(
                "منبه قيام الليل مش مضمون إنه يشتغل في معاده: إذن المنبهات الدقيقة مقفول. اسمح لترتيلي من الزرار اللي تحت.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().testTag("qiyam_exact_warning")
            )
        }

        AlarmAccessCard()

        Button(
            onClick = { QiyamReminder.test(ctx) },
            modifier = Modifier.fillMaxWidth().testTag("qiyam_try_btn")
        ) { Text("جرّب الصوت والإشعار") }

        Text(
            "الصوت اللي بيشتغل هو تسجيل صوتي: «لا تنسَ قيام الليل يا عبد الله» — مش صوت مولّد.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "الحساب: الثلث الأخير = العشاء + تلتين المدة بين العشاء وفجر اليوم اللي بعده، بنفس مواقيت التطبيق.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "المنبه بيتظبط من جديد لوحده بعد كل مرة، وبعد ريستارت الموبايل أو تحديث التطبيق.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun leftText(at: Long): String {
    val diff = at - System.currentTimeMillis()
    if (diff <= 0) return "الوقت ده عدّى، والمنبه متظبط لليلة الجاية"
    val totalMin = diff / 60_000L
    val h = totalMin / 60
    val m = totalMin % 60
    return "باقي " + (if (h > 0) "$h س $m د" else "$m د")
}
