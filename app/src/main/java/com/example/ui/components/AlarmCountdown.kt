package com.example.ui.components

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.notifications.AlarmClock
import java.util.Calendar

/**
 * ساعة بتتحرك كل ثانية بس والشاشة ظاهرة قدام المستخدم.
 * أول ما الشاشة تتقفل أو التطبيق يروح ورا، الساعة بتقف خالص،
 * والعد التنازلي بيتحسب من جديد من وقت المنبه المخزّن، فبيفضل صح بعد الرجوع.
 */
@Composable
fun rememberNowTicker(intervalMs: Long = 1000L): Long {
    val owner = LocalLifecycleOwner.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    DisposableEffect(owner) {
        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                now = System.currentTimeMillis()
                handler.postDelayed(this, intervalMs)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    now = System.currentTimeMillis()
                    handler.removeCallbacks(runnable)
                    handler.postDelayed(runnable, intervalMs)
                }
                Lifecycle.Event.ON_PAUSE -> handler.removeCallbacks(runnable)
                else -> {}
            }
        }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            handler.postDelayed(runnable, intervalMs)
        }
        onDispose {
            handler.removeCallbacks(runnable)
            owner.lifecycle.removeObserver(observer)
        }
    }
    return now
}

/** "باقي ٣ س ١٢ د ٥ ث" بالساعات والدقايق والثواني. */
fun formatRemaining(ms: Long): String {
    val total = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    // مسافة غير قابلة للكسر بين الرقم ووحدته: «2 س» ما يتقسموش على سطرين
    val nb = "\u00A0"
    return when {
        h > 0 -> "باقي${nb}$h${nb}س${nb}$m${nb}د${nb}$s${nb}ث"
        m > 0 -> "باقي${nb}$m${nb}د${nb}$s${nb}ث"
        else -> "باقي${nb}$s${nb}ث"
    }
}

/** "آخر مرة" / "آخر مرتين" / "آخر 3 مرات" / "آخر 11 مرة" */
fun missCountLabel(n: Int): String = when {
    n == 1 -> "آخر مرة"
    n == 2 -> "آخر مرتين"
    n in 3..10 -> "آخر $n مرات"
    else -> "آخر $n مرة"
}

/** الساعة بصيغة ١٢ ساعة عربي: "٥:٣٠ ص" -> "5:30 ص" */
fun formatClockTime(ms: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = ms }
    val h24 = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    val mm = if (m < 10) "0$m" else "$m"
    return "$h12:$mm " + if (h24 < 12) "ص" else "م"
}

/**
 * سطر العد التنازلي لعنصر واحد (تذكير أو أذان).
 * الحالة بتتحسب من وقت المنبه المخزّن، مش من عدّاد شغال في الخلفية.
 */
@Composable
fun AlarmCountdownText(
    alarmKey: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: Int = 11,
    onStale: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    val now = rememberNowTicker()
    val at = if (enabled) AlarmClock.get(ctx, alarmKey) else null
    val stale = enabled && at != null && now >= at + AlarmClock.GRACE_MS

    // أول ما نلاحظ إن الموعد فات من غير تنفيذ: نسجّله ونجرّب نعيد الجدولة مرة
    LaunchedEffect(alarmKey, at, stale) {
        if (stale) {
            AlarmClock.noteMiss(ctx, alarmKey)
            onStale?.invoke()
        }
    }

    val text = when {
        !enabled -> "التذكير مقفول"
        at == null -> "مفيش منبه متسجل — افتح التطبيق مرة"
        now >= at -> if (AlarmClock.isMissed(ctx, alarmKey, now)) "⚠ فات! كان المفروض ${formatClockTime(at)}"
                   else "بيتجدول من جديد…"
        else -> formatRemaining(at - now)
    }
    Text(
        text = text,
        modifier = modifier,
        fontSize = fontSize.sp,
        color = if (text.startsWith("⚠")) Color(0xFFFFB300) else color,
        fontWeight = if (text.startsWith("باقي")) FontWeight.SemiBold else FontWeight.Normal
    )
}

/** كارت صغير بيعرض آخر التنبيهات اللي فاتت، وكله محلي. */
@Composable
fun AlarmMissCard(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    val now = rememberNowTicker()
    // نحدّث القائمة لو ظهر فوات جديد والتطبيق شغال
    val misses = remember(tick, now / 15000L) { AlarmClock.misses(ctx) }
    if (misses.isEmpty()) return
    val clipboard = LocalClipboardManager.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFFF3E0),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "⚠ تنبيهات فاتت من غير ما تشتغل",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color(0xFF8D4E00)
            )
            Text("دي ${missCountLabel(misses.size)}. سجّلها التطبيق محليًا على الموبايل، ومفيش تنبيه اشتغل فيهم.", fontSize = 11.sp, color = Color(0xFF8D4E00))
            misses.take(5).forEach { m ->
                val why = AlarmClock.missReason(ctx, m.key)
                Text(
                    "• ${m.label}: كان المفروض ${AlarmClock.stamp(m.scheduledAt)}" +
                        (why?.let { w -> " — $w" } ?: ""),
                    fontSize = 12.sp,
                    color = Color(0xFF5D3A00)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { clipboard.setText(AnnotatedString(AlarmClock.report(ctx))) }) {
                    Text("انسخ التفاصيل", fontSize = 12.sp)
                }
                TextButton(onClick = { tick++ }) { Text("تحديث", fontSize = 12.sp) }
                TextButton(onClick = { AlarmClock.clearLog(ctx); tick++ }) { Text("امسح السجل", fontSize = 12.sp) }
            }
        }
    }
}
