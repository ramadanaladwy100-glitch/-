package com.example.data.notifications

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** تشخيص شاشة الأذان الكاملة: يسجل كل شرط يمنعها ويعرضه بالعربي. */
object FsDiag {
    private const val PREFS = "tarteeli_fs_diag"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun now() = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    fun record(c: Context, k: String, v: String) {
        try { p(c).edit().putString(k, "${now()} $v").apply() } catch (_: Exception) {}
    }

    fun get(c: Context, k: String): String? = try { p(c).getString(k, null) } catch (_: Exception) { null }

    fun clear(c: Context) { try { p(c).edit().clear().commit() } catch (_: Exception) {} }

    /** يمسح بيانات المحاولة السابقة قبل أذان جديد مع إبقاء حالة الخدمة الدائمة. */
    fun startFreshRun(c: Context) {
        try {
            p(c).edit()
                .remove("receiver")
                .remove("service")
                .remove("service_err")
                .remove("player")
                .remove("notify")
                .remove("direct")
                .remove("fallback")
                .remove("state")
                .remove("late")
                .remove("completed")
                .remove("missed")
                .remove("safety")
                .remove("clip")
                .apply()
        } catch (_: Exception) {}
    }

    fun canDrawOverlays(c: Context): Boolean = try { Settings.canDrawOverlays(c) } catch (_: Throwable) { false }

    /** خلاصة قصيرة: فين المشكلة بالظبط، سطر لكل مرحلة. */
    fun summary(c: Context): String {
        val d = p(c)
        fun g(k: String) = d.getString(k, null) ?: "لم يحدث"
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val sb = StringBuilder()
        sb.appendLine("• التنبيه وصل؟ ${g("receiver")}")
        sb.appendLine("• الخدمة: ${g("service")}" + (d.getString("service_err", null)?.let { " — $it" } ?: ""))
        sb.appendLine("• المشغل: ${g("player")}")
        sb.appendLine("• الإشعار: ${g("notify")}")
        sb.appendLine("• الشاشة الكاملة: ${g("direct")}")
        sb.appendLine("• خطة بديلة: ${g("fallback")}")
        sb.appendLine("• إذن الشاشة الكاملة: ${if (FullScreenAdhan.canUse(c)) "مسموح" else "ممنوع ⚠"}")
        sb.appendLine("• إذن الإشعارات: ${if (nm.areNotificationsEnabled()) "مسموح" else "ممنوع ⚠"}")
        sb.appendLine("• العرض فوق التطبيقات: ${if (canDrawOverlays(c)) "مسموح" else "ممنوع ⚠"}")
        CrashLog.last(c)?.let { sb.appendLine("• آخر خطأ: " + it.take(400)) }
        return sb.toString().trim()
    }

    fun report(c: Context): String {
        val d = p(c)
        fun g(k: String) = d.getString(k, null) ?: "لم تحدث"
        val pm = c.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = c.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val sb = StringBuilder()
        sb.appendLine("1) وصل التنبيه: ${g("receiver")}")
        sb.appendLine("2) حالة الشاشة وقت التنبيه: ${g("state")}")
        sb.appendLine("3) فتح الشاشة مباشرة: ${g("direct")}")
        sb.appendLine("4) الإشعار بملء الشاشة: ${g("notify")}")
        sb.appendLine("--- حالة الموبايل دلوقتي ---")
        sb.appendLine("إذن الشاشة الكاملة: ${if (FullScreenAdhan.canUse(c)) "مسموح" else "ممنوع ⚠"}")
        sb.appendLine("العرض فوق التطبيقات: ${if (canDrawOverlays(c)) "مسموح" else "ممنوع ⚠"}")
        sb.appendLine("الإشعارات مسموحة: ${if (nm.areNotificationsEnabled()) "نعم" else "لا ⚠"}")
        CrashLog.last(c)?.let { sb.appendLine("--- آخر خطأ ---"); sb.appendLine(it.take(1200)) }
        sb.appendLine("الشاشة شغالة: ${if (pm.isInteractive) "نعم" else "لا"} / مقفولة بقفل: ${if (km.isKeyguardLocked) "نعم" else "لا"}")
        return sb.toString().trim()
    }
}
