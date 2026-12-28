package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.ApiDiag
import com.example.data.notifications.FsDiag
import com.example.data.notifications.QiyamPrefs
import com.example.data.notifications.QiyamReminder
import com.example.data.notifications.SalawatPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * «تشخيص التنبيهات»: كل اللي محتاجينه عشان نعرف التنبيه فات ليه — في شاشة واحدة
 * ينسخها المستخدم ويبعتها. مفيش تخمين: كل سطر وراه سجل من الجهاز نفسه.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmDiagScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var report by remember { mutableStateOf("") }

    fun stamp(ms: Long) = SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(ms))

    fun build(): String {
        val sb = StringBuilder()
        sb.appendLine(AlarmClock.report(context))
        sb.appendLine()
        sb.appendLine("--- حالة التنبيهات ---")
        for (key in AlarmClock.ALL_KEYS) {
            val at = AlarmClock.get(context, key)
            val mode = ApiDiag.mode(context, key) ?: "غير مسجل"
            sb.appendLine("• ${AlarmClock.label(key)}: " + (at?.let { "${stamp(it)} ($mode)" } ?: "مفيش منبه متسجل"))
        }
        sb.appendLine("• الصلاة على النبي: " + if (SalawatPrefs.isEnabled(context)) {
            val at = SalawatPrefs.nextAt(context)
            if (at > 0) "شغالة — الموعد ${stamp(at)}" else "شغالة بس مفيش موعد"
        } else "مقفولة من إعداداتها")
        sb.appendLine("• قيام الليل: " + if (QiyamPrefs.on(context)) {
            val at = QiyamReminder.nextFire(context)
            if (at != null) "شغال — الموعد ${stamp(at)}" else "شغال بس مفيش موعد"
        } else "مقفول من إعداداته")
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val exempt = power?.isIgnoringBatteryOptimizations(context.packageName) == true
        sb.appendLine("• استثناء البطارية: " + if (exempt) "مستثنى ✔" else "مش مستثنى ⚠ (ده اللي بيقتل التنبيه والتطبيق مقفول)")
        sb.appendLine("• الجهاز: ${Build.MANUFACTURER} ${Build.MODEL} — أندرويد ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        // هل فيه منبه مسجل في النظام فعلاً؟ ده اللي بيقول لو المنبه اتشال من AlarmManager
        val next = try {
            context.getSystemService(android.app.AlarmManager::class.java).nextAlarmClock
        } catch (_: Throwable) { null }
        if (next != null) {
            val t = next.triggerTime
            val owner = next.showIntent?.creatorPackage ?: "غير معروف"
            val mine = AlarmClock.ALL_KEYS.firstOrNull { AlarmClock.get(context, it) == t }
            sb.appendLine("• المنبه الجاي في النظام: ${stamp(t)} — المصدر: $owner" +
                (mine?.let { " — ده ${AlarmClock.label(it)}" } ?: " — مش من منبهات ترتيلي المسجلة"))
        } else {
            sb.appendLine("• المنبه الجاي في النظام: مفيش ⚠ — يعني النظام مش شايف أي منبه مسجل دلوقتي")
        }
        val ka = context.getSharedPreferences(com.example.data.notifications.KeepAliveService.PREFS, Context.MODE_PRIVATE)
        val kaOn = ka.getBoolean(com.example.data.notifications.KeepAliveService.K_ENABLED, true)
        val kaRunning = ka.getBoolean(com.example.data.notifications.KeepAliveService.K_RUNNING, false)
        val kaStart = ka.getLong(com.example.data.notifications.KeepAliveService.K_STARTED_AT, 0L)
        val kaKill = ka.getLong(com.example.data.notifications.KeepAliveService.K_LAST_KILL, 0L)
        sb.appendLine("• الخدمة الدائمة: " + when {
            !kaOn -> "مقفولة من الإعدادات"
            kaRunning -> "شغالة من ${stamp(kaStart)}"
            else -> "متوقفة ⚠" + if (kaKill > 0) " (آخر مرة وقفت ${stamp(kaKill)})" else ""
        })
        val r = com.example.data.notifications.OemPowerHelper.inspect(context)
        sb.appendLine("• الشركة المصنعة: ${r.oemLabel}")
        sb.appendLine("• قناة الصوت: " + if (r.useAlarmStream) "قناة المنبه (STREAM_ALARM ${r.alarmVolumePct}%)" else "قناة الوسائط (STREAM_MUSIC ${r.mediaVolumePct}%)")
        sb.appendLine("• إذن المنبهات الدقيقة: " + if (r.exactAlarmAllowed) "مسموح ✔" else "مقفول ⚠")
        sb.appendLine("• إذن الإشعارات: " + if (r.notificationsEnabled) "مسموح ✔" else "مقفول ⚠")
        sb.appendLine("• إذن الشاشة الكاملة: " + if (r.fullScreenAllowed) "مسموح ✔" else "مقفول ⚠")
        r.volumeWarning?.let { sb.appendLine("• تحذير الصوت: $it") }
        sb.appendLine()
        sb.appendLine("--- سجل دورة حياة الأذان (آخر الأحداث) ---")
        sb.appendLine(com.example.data.notifications.AdhanEventLog.report(context, 15))
        sb.appendLine()
        sb.appendLine("--- مسار الأذان (آخر محاولة) ---")
        sb.appendLine(FsDiag.summary(context))
        return sb.toString().trim()
    }

    LaunchedEffect(Unit) { report = build() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تشخيص التنبيهات", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "رجوع") }
                }
            )
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 14.dp)
                .verticalScroll(rememberScrollState())
                .testTag("alarm_diag_screen")
        ) {
            Text(
                "التقرير ده من سجل الجهاز نفسه. انسخه وابعته زي ما هو.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("تشخيص التنبيهات", report))
                        Toast.makeText(context, "اتنسخ", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("alarm_diag_copy")
                ) {
                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("انسخ التقرير")
                }
                OutlinedButton(
                    onClick = {
                        AlarmClock.clearLog(context)
                        FsDiag.clear(context)
                        com.example.data.notifications.AdhanEventLog.clear(context)
                        report = build()
                    },
                    modifier = Modifier.testTag("alarm_diag_clear")
                ) {
                    Icon(Icons.Default.DeleteSweep, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("امسح السجل")
                }
            }
            val powerSvc = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val exemptNow = powerSvc?.isIgnoringBatteryOptimizations(context.packageName) == true
            if (!exemptNow) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                            .setData(android.net.Uri.parse("package:" + context.packageName))
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("alarm_diag_battery")
                ) { Text("اسمح للتطبيق يشتغل في الخلفية (استثناء البطارية)") }
                Text(
                    "من غير الاستثناء ده أندرويد بيقفل التطبيق قبل الأذان، فالتنبيه ما بيجيش.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = report,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(10.dp).testTag("alarm_diag_report")
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
