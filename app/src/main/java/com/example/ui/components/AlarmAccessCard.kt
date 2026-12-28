package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.SystemAlarm

@Composable
fun AlarmAccessCard(modifier: Modifier = Modifier) {
    val c = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val prefs = remember(c) { c.getSharedPreferences("tarteeli_alarm_access_ui", Context.MODE_PRIVATE) }
    val errors = remember(c) { c.getSharedPreferences(SystemAlarm.PREFS, Context.MODE_PRIVATE) }
    val power = remember(c) { c.getSystemService(PowerManager::class.java) }
    val pkg = Uri.fromParts("package", c.packageName, null)
    var exact by remember(c) { mutableStateOf(SystemAlarm.exactAllowed(c)) }
    var battery by remember(c) { mutableStateOf(power.isIgnoringBatteryOptimizations(c.packageName)) }
    var notifications by remember(c) { mutableStateOf(NotificationManagerCompat.from(c).areNotificationsEnabled()) }
    var issues by remember(c) { mutableStateOf(SystemAlarm.issues(c)) }
    var nextAlarm by remember(c) { mutableStateOf(nextAlarmLabel(c)) }
    var settingsError by remember { mutableStateOf(false) }
    DisposableEffect(lifecycle, c) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exact = SystemAlarm.exactAllowed(c)
                battery = power.isIgnoringBatteryOptimizations(c.packageName)
                notifications = NotificationManagerCompat.from(c).areNotificationsEnabled()
                issues = SystemAlarm.issues(c)
                nextAlarm = nextAlarmLabel(c)
            }
        }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> issues = SystemAlarm.issues(c) }
        lifecycle.addObserver(observer)
        errors.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            lifecycle.removeObserver(observer)
            errors.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    fun launch(intent: Intent): Boolean = runCatching { c.startActivity(intent) }.isSuccess
    // الكارت مش بيظهر غير لما يكون فيه حاجة ناقصة فعلاً
    // الكارت بيظهر كمان لو مفيش أي منبه مسجل في النظام — ده أوضح دليل إن المنبهات اتشالت
    if (exact && battery && notifications && issues.isEmpty() && nextAlarm != null) return
    val oemText = (Build.MANUFACTURER + " " + Build.MODEL).lowercase()
    val transsion = listOf("itel", "tecno", "infinix", "transsion").any { oemText.contains(it) }
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
    Surface(modifier.fillMaxWidth().testTag("alarm_access_card"), shape = MaterialTheme.shapes.medium, tonalElevation = 2.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("إعدادات تشغيل التنبيهات", fontWeight = FontWeight.Bold)
            Text(
                "الأذان مش هيشتغل والتطبيق مقفول غير لما تدّي التطبيق الصلاحيتين دول.",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("alarm_card_warning")
            )
            if (Build.VERSION.SDK_INT >= 31 && !exact) {
                Text("إذن المنبهات الدقيقة مقفول. الأذان والأذكار ممكن يتأخروا لحد ما تسمح لترتيلي من إعدادات المنبهات والتذكيرات.")
                OutlinedButton(onClick = {
                    settingsError = !launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg))
                }, modifier = Modifier.testTag("exact_alarm_btn")) { Text("السماح بالمنبهات الدقيقة") }
            }
            if (!battery) {
                Text("ترتيلي مش مستثنى من توفير البطارية. لو جهازك بيأخّر التنبيهات وإنت قافل الشاشة، جرّب السماح للتطبيق بالعمل في الخلفية.")
                OutlinedButton(onClick = {
                    val requested = prefs.getBoolean("battery_requested", false)
                    val opened = !requested && launch(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg))
                    if (opened) prefs.edit().putBoolean("battery_requested", true).apply()
                    settingsError = !opened && !launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }, modifier = Modifier.testTag("battery_exemption_btn")) { Text("إعدادات توفير البطارية") }
            }
            if (!notifications) {
                Text("إشعارات ترتيلي مقفولة؛ التنبيهات الفايتة هتفضل في السجل، لكن مش هتظهر كإشعارات.")
                OutlinedButton(onClick = {
                    settingsError = !launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName))
                }) { Text("فتح إعدادات الإشعارات") }
            }
            if (transsion) {
                Text("خطوات زيادة على ${Build.MANUFACTURER} ${Build.MODEL}:", fontWeight = FontWeight.Bold)
                Text("١. الإعدادات ← التطبيقات ← ترتيلي ← التوفير في البطارية ← «بدون قيود».")
                Text("٢. نفس الشاشة ← التشغيل التلقائي (Auto-start) ← شغّله.")
                Text("٣. من شاشة التطبيقات المفتوحة: اسحب كارت ترتيلي لتحت واضغط القفل 🔒 عشان النظام ما يقفلهوش.")
                Text("٤. الإعدادات ← البطارية ← Power Marathon (أو Ultra Power Saving) ← استثني ترتيلي.")
                Text("٥. لو فيه App Freezer أو Phone Master: شيل ترتيلي من قايمة التجميد.")
                OutlinedButton(
                    onClick = {
                        settingsError = !com.example.data.notifications.OemPowerHelper.openAutoStartSettings(c)
                    },
                    modifier = Modifier.testTag("alarm_card_oem_autostart")
                ) { Text("فتح إعدادات التشغيل التلقائي") }
                OutlinedButton(
                    onClick = { settingsError = !launch(details) },
                    modifier = Modifier.testTag("alarm_card_oem_settings")
                ) { Text("افتح إعدادات تطبيق ترتيلي") }
            }
            Text(
                text = nextAlarm?.let { "المنبه الجاي في النظام: $it" }
                    ?: "مفيش أي منبه مسجل في النظام دلوقتي ⚠",
                fontWeight = FontWeight.SemiBold,
                color = if (nextAlarm == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("alarm_card_next")
            )
            issues.filterValues { !it.contains("ممكن يتأخر") }.forEach { (key, error) ->
                Text("${AlarmClock.label(key)}: $error", color = MaterialTheme.colorScheme.error)
            }
            if (settingsError) Text("تعذّر فتح الإعدادات. افتح إعدادات تطبيق ترتيلي من موبايلك.", color = MaterialTheme.colorScheme.error)
        }
    }
}

/** «المنبه الجاي في النظام» من AlarmManager — دليل إن المنبه مسجل فعلاً، مش مجرد رقم في التطبيق. */
private fun nextAlarmLabel(c: Context): String? {
    val next = try {
        c.getSystemService(android.app.AlarmManager::class.java).nextAlarmClock
    } catch (_: Throwable) { null } ?: return null
    val at = next.triggerTime
    val stamp = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.US).format(java.util.Date(at))
    val mine = AlarmClock.ALL_KEYS.firstOrNull { AlarmClock.get(c, it) == at }
    return if (mine != null) "$stamp — ${AlarmClock.label(mine)}" else stamp
}
