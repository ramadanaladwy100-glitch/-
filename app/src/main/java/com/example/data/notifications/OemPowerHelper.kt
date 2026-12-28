package com.example.data.notifications

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * فحص جاهزية الجهاز والشركات المصنعة (خاصة itel / TECNO / Infinix / Transsion)
 * مع خطوات دقيقة وفتح شاشات الإعدادات المناسبة بأمان.
 */
object OemPowerHelper {

    data class ReadinessStatus(
        val exactAlarmAllowed: Boolean,
        val notificationsEnabled: Boolean,
        val batteryExempt: Boolean,
        val fullScreenAllowed: Boolean,
        val alarmVolumePct: Int,
        val mediaVolumePct: Int,
        val useAlarmStream: Boolean,
        val isTranssion: Boolean,
        val oemLabel: String
    ) {
        val hasCriticalBlocker: Boolean
            get() = !notificationsEnabled || !exactAlarmAllowed || !batteryExempt

        val volumeWarning: String?
            get() = when {
                useAlarmStream && alarmVolumePct == 0 -> "صوت المنبه في النظام مكتوم (0%) — ارفع صوت المنبه حتى يُسمع الأذان."
                !useAlarmStream && mediaVolumePct == 0 -> "صوت الوسائط في النظام مكتوم (0%) — ارفع الصوت أو فعّل قناة المنبه."
                else -> null
            }

        fun summaryIssues(): List<String> = buildList {
            if (!notificationsEnabled) add("إشعارات التطبيق متوقفة.")
            if (!exactAlarmAllowed) add("إذن المنبهات الدقيقة غير مفعّل (قد يتأخر الأذان في وضع السكون).")
            if (!batteryExempt) add("التطبيق خاضع لتحسين البطارية (قد يوقفه النظام أثناء قفل الشاشة).")
            volumeWarning?.let { add(it) }
        }
    }

    fun isTranssionDevice(): Boolean {
        val text = "${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL}".lowercase()
        return listOf("itel", "tecno", "infinix", "transsion").any { text.contains(it) }
    }

    fun oemName(): String {
        val text = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return when {
            text.contains("itel") -> "itel (Transsion)"
            text.contains("tecno") -> "TECNO (HiOS)"
            text.contains("infinix") -> "Infinix (XOS)"
            text.contains("transsion") -> "Transsion"
            text.contains("xiaomi") || text.contains("redmi") || text.contains("poco") -> "Xiaomi / MIUI / HyperOS"
            text.contains("oppo") || text.contains("realme") || text.contains("oneplus") -> "OPPO / Realme / OnePlus"
            text.contains("vivo") || text.contains("iqoo") -> "vivo / iQOO"
            text.contains("samsung") -> "Samsung"
            text.contains("huawei") || text.contains("honor") -> "Huawei / Honor"
            else -> "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        }
    }

    fun inspect(c: Context): ReadinessStatus {
        val pm = c.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val am = c.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val alarmPct = am?.let {
            val max = it.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            (it.getStreamVolume(AudioManager.STREAM_ALARM) * 100 / max).coerceIn(0, 100)
        } ?: 100
        val mediaPct = am?.let {
            val max = it.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            (it.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max).coerceIn(0, 100)
        } ?: 100
        return ReadinessStatus(
            exactAlarmAllowed = SystemAlarm.exactAllowed(c),
            notificationsEnabled = NotificationManagerCompat.from(c).areNotificationsEnabled(),
            batteryExempt = pm?.isIgnoringBatteryOptimizations(c.packageName) == true,
            fullScreenAllowed = FullScreenAdhan.canUse(c),
            alarmVolumePct = alarmPct,
            mediaVolumePct = mediaPct,
            useAlarmStream = NotificationPrefs.useAlarmStream(c),
            isTranssion = isTranssionDevice(),
            oemLabel = oemName()
        )
    }

    fun instructions(): List<String> {
        val text = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return when {
            isTranssionDevice() -> listOf(
                "الإعدادات ← التطبيقات ← ترتيلي ← البطارية ← اختر «بدون قيود» (Unrestricted).",
                "الإعدادات ← إدارة التطبيقات / Phone Master ← التشغيل التلقائي (Auto-start) ← فعّل «ترتيلي».",
                "من شاشة التطبيقات المفتوحة (Recents): اسحب بطاقة ترتيلي للأسفل واضغط رمز القفل لمنع إغلاقه.",
                "الإعدادات ← البطارية ← Power Marathon أو Battery Saver ← استثنِ ترتيلي من التوفير.",
                "افتح تطبيق Phone Master ← أزل «ترتيلي» من قائمة التجميد (App Freezer) والتنظيف التلقائي."
            )
            text.contains("xiaomi") || text.contains("redmi") || text.contains("poco") -> listOf(
                "معلومات التطبيق ← التشغيل التلقائي (Autostart) ← مفعّل.",
                "معلومات التطبيق ← موفر البطارية ← «بلا قيود» (No restrictions).",
                "اقفل التطبيق في شاشة التطبيقات الأخيرة."
            )
            text.contains("samsung") -> listOf(
                "الإعدادات ← التطبيقات ← ترتيلي ← البطارية ← «غير مقيد» (Unrestricted).",
                "العناية بالجهاز ← البطارية ← حدود استخدام الخلفية ← أضف ترتيلي إلى «التطبيقات غير الموضوعة في وضع السكون»."
            )
            text.contains("oppo") || text.contains("realme") || text.contains("oneplus") -> listOf(
                "معلومات التطبيق ← استخدام البطارية ← اسمح بالنشاط في الخلفية والتشغيل التلقائي.",
                "اقفل التطبيق في شاشة التطبيقات الأخيرة."
            )
            text.contains("vivo") || text.contains("iqoo") -> listOf(
                "معلومات التطبيق ← البطارية ← «استهلاك طاقة مرتفع في الخلفية».",
                "مدير الهاتف ← إدارة التشغيل التلقائي ← فعّل ترتيلي."
            )
            else -> listOf(
                "الإعدادات ← التطبيقات ← ترتيلي ← البطارية ← اختر «بدون قيود» (Unrestricted).",
                "تأكد من السماح بإذن المنبهات الدقيقة والإشعارات وعدم تقييد التطبيق في الخلفية."
            )
        }
    }

    fun openAutoStartSettings(c: Context): Boolean {
        val candidates = listOf(
            // Transsion / itel / Tecno / Infinix (Phone Master / HiOS / XOS / itel OS)
            Intent().setComponent(ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")),
            Intent().setComponent(ComponentName("com.transsion.phonemanager", "com.transsion.phonemanager.module.autostart.AutoStartActivity")),
            Intent().setComponent(ComponentName("com.itel.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")),
            // Xiaomi
            Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
            // Oppo / Realme / ColorOS
            Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity")),
            // Vivo
            Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
            // Huawei
            Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"))
        )
        for (i in candidates) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { c.startActivity(i) }.isSuccess) return true
        }
        return openAppDetails(c)
    }

    fun openBatteryOptimization(c: Context): Boolean {
        val pkg = Uri.fromParts("package", c.packageName, null)
        return runCatching {
            c.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess || runCatching {
            c.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess || openAppDetails(c)
    }

    fun openExactAlarmSettings(c: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return openAppDetails(c)
        val pkg = Uri.fromParts("package", c.packageName, null)
        return runCatching {
            c.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess || openAppDetails(c)
    }

    fun openNotificationSettings(c: Context): Boolean {
        return runCatching {
            c.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess || openAppDetails(c)
    }

    fun openAppDetails(c: Context): Boolean {
        val pkg = Uri.fromParts("package", c.packageName, null)
        return runCatching {
            c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }
}
