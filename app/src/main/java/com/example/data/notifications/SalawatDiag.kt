package com.example.data.notifications

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** يسجّل كل مرحلة من مراحل تذكير الصلاة على النبي ليعرف المستخدم أين يتوقف الصوت. */
object SalawatDiag {
    private const val PREFS = "tarteeli_salawat_diag"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun now() = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    fun record(c: Context, stage: String, value: String) {
        try { p(c).edit().putString(stage, "${now()} $value").apply() } catch (_: Exception) {}
    }

    fun clear(c: Context) { try { p(c).edit().clear().commit() } catch (_: Exception) {} }

    fun report(c: Context): String {
        val d = p(c)
        fun g(k: String) = d.getString(k, null) ?: "لم تحدث"
        val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
        val alarmMax = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val dnd = when (nm.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_ALL -> "مغلق"
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> "منبهات فقط"
            else -> "مفعّل (قد يمنع الصوت)"
        }
        val sb = StringBuilder()
        sb.appendLine("1) وصل التنبيه للتطبيق: ${g("receiver")}")
        sb.appendLine("2) الإشعار: ${g("notify")}")
        sb.appendLine("   التسجيل: ${g("clip")}")
        sb.appendLine("3) تشغيل خدمة الصوت: ${g("service_start")}")
        sb.appendLine("4) الخدمة اشتغلت: ${g("fg")}")
        sb.appendLine("5) المشغّل: ${g("player")}")
        sb.appendLine("--- حالة الموبايل ---")
        sb.appendLine("صوت المنبه: $alarmVol من $alarmMax" + if (alarmVol == 0) "  ⚠ صفر" else "")
        sb.appendLine("الإشعارات مسموحة: ${if (nm.areNotificationsEnabled()) "نعم" else "لا ⚠"}")
        sb.appendLine("عدم الإزعاج: $dnd")
        sb.appendLine("التذكير الدوري مجدول: ${if (SalawatScheduler.isScheduled(c)) "نعم، الجاي ${g("next")}" else "لا"}")
        return sb.toString().trim()
    }
}
