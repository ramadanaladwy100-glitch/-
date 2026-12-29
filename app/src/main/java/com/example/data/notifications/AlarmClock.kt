package com.example.data.notifications

import android.content.Context
import android.content.Intent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * بيسجّل وقت كل تنبيه اتجدول فعلاً (وقت المنبه نفسه)، والوقت اللي التنبيه وصل فيه فعلاً.
 * لما الموعد يعدّي ومفيش أثر إن التنبيه اشتغل، نعتبره فايت ونسجّله في سجل قصير محلي
 * عشان المستخدم يشوف المشكلة بدل ما يخمّنها. كله على الموبايل: مفيش نت ولا إرسال.
 */
object AlarmClock {
    private const val PREFS = "tarteeli_alarm_clock_v1"
    private const val KEY_LOG = "miss_log"
    private const val MAX_LOG = 8

    /** مهلة قصيرة لحساب علامة (متأخر X دقيقة) في العنوان. */
    const val GRACE_MS = 3 * 60 * 1000L

    /** مهلة الأذان وقيام الليل: الموبايل نايم في Doze والأفضل يشتغل متأخر عن إنه يسكت. */
    const val ADHAN_GRACE_MS = 45 * 60 * 1000L

    /** مهلة الإقامة: لو اتأخرت بسبب تقييد النظام خلال 20 دقيقة تشتغل بدل ما تضيع. */
    const val IQAMA_GRACE_MS = 20 * 60 * 1000L

    /** مهلة التنبيه قبل الصلاة: تشتغل طالما الأذان نفسه لسه ما جاش (حتى 15 دقيقة). */
    const val PRE_GRACE_MS = 15 * 60 * 1000L

    /** مهلة الأذكار والتذكيرات اليومية: صالحة حتى ساعة كاملة بعد موعدها. */
    const val REMINDER_GRACE_MS = 60 * 60 * 1000L

    fun graceFor(key: String): Long = when {
        key.startsWith("adhan_") -> ADHAN_GRACE_MS
        key == "qiyam" -> ADHAN_GRACE_MS
        key == "prayer_105" || key == "prayer_106" -> REMINDER_GRACE_MS
        key.startsWith("prayer_") -> {
            val req = key.removePrefix("prayer_").toIntOrNull() ?: -1
            when (req) {
                in 107..111 -> PRE_GRACE_MS
                in 112..116 -> IQAMA_GRACE_MS
                else -> REMINDER_GRACE_MS
            }
        }
        key.startsWith("rem_") || key == K_SALAWAT || key.startsWith("ramadan_") -> REMINDER_GRACE_MS
        else -> GRACE_MS
    }

    /** قد إيه اتأخر التنبيه عن معاده الحقيقي (٠ لو في معاده أو مش متسجل). */
    fun latenessMs(c: Context, key: String, now: Long = System.currentTimeMillis()): Long {
        val at = get(c, key) ?: return 0L
        return (now - at).coerceAtLeast(0L)
    }

    /** لو التنبيه وصل قبل معاده بأكتر من كده، مش بنحسبه تنفيذ للموعد الحالي. */
    private const val FIRE_TOLERANCE_MS = 90 * 1000L

    const val K_SALAWAT = "salawat"
    fun remKey(kind: String) = "rem_$kind"
    fun adhanKey(idx: Int) = "adhan_$idx"
    fun prayerKey(req: Int) = if (req in 100..104) adhanKey(req - 100) else "prayer_$req"

    private val LABELS = mapOf(
        "rem_azkar_morning" to "أذكار الصباح",
        "rem_azkar_evening" to "أذكار المساء",
        "rem_wird" to "الورد اليومي",
        "rem_sleep" to "أذكار النوم",
        "rem_fasting" to "تذكير الصيام",
        "salawat" to "الصلاة على النبي",
        "qiyam" to "قيام الليل",
        "adhan_0" to "أذان الفجر",
        "adhan_1" to "أذان الظهر",
        "adhan_2" to "أذان العصر",
        "adhan_3" to "أذان المغرب",
        "adhan_4" to "أذان العشاء",
        "prayer_105" to "أذكار الصباح بعد الفجر",
        "prayer_106" to "أذكار المساء بعد العصر",
        "ramadan_iftar" to "تنبيه الإفطار",
        "ramadan_suhoor" to "تنبيه السحور",
        "adhan_test" to "اختبار الأذان",
        "iqama_test" to "اختبار الإقامة",
        "salawat_test" to "اختبار الصلاة على النبي"
    )

    val ALL_KEYS: List<String> = listOf(
        "rem_azkar_morning", "rem_azkar_evening", "rem_wird", "rem_sleep", "rem_fasting", "salawat", "qiyam",
        "adhan_0", "adhan_1", "adhan_2", "adhan_3", "adhan_4"
    )

    fun label(key: String): String {
        val req = key.removePrefix("prayer_").toIntOrNull() ?: -1
        val prayers = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
        return LABELS[key] ?: when (req) {
            in 107..111 -> "تنبيه قبل ${prayers[req - 107]}"
            in 112..116 -> "إقامة ${prayers[req - 112]}"
            else -> "تنبيه"
        }
    }

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** منبه اتجدول: نسجّل الموعد ونمسح أي أثر تنفيذ أو وصول قديم. */
    fun set(c: Context, key: String, at: Long) {
        try { p(c).edit().putLong("t_$key", at).remove("f_$key").remove("a_$key").apply() } catch (_: Exception) {}
    }

    /** مفيش منبه مجدول لهذا العنصر. */
    fun clear(c: Context, key: String) {
        try { p(c).edit().remove("t_$key").remove("f_$key").remove("a_$key").apply() } catch (_: Exception) {}
    }

    fun get(c: Context, key: String): Long? = try {
        val d = p(c)
        if (d.contains("t_$key")) d.getLong("t_$key", 0L) else null
    } catch (_: Exception) { null }

    fun firedAt(c: Context, key: String): Long? = try {
        val d = p(c)
        if (d.contains("f_$key")) d.getLong("f_$key", 0L) else null
    } catch (_: Exception) { null }

    /** Reject a stale queued broadcast after an alarm was replaced, or report one delivered too late. */
    @Synchronized
    fun acceptFire(c: Context, key: String, now: Long = System.currentTimeMillis()): Boolean {
        val at = get(c, key) ?: return true // Legacy PendingIntent from a build before this alarm was tracked.
        if (now < at - FIRE_TOLERANCE_MS) return false
        if (now >= at + graceFor(key)) {
            noteMiss(c, key, replacing = true)
            return false
        }
        if ((firedAt(c, key) ?: 0L) >= at - FIRE_TOLERANCE_MS) return false
        markFired(c, key)
        return true
    }

    /** المنبه ده اشتغل خلاص للموعد الحالي؟ (بيمنع منبه الأمان إنه يشغّل صوت تاني) */
    fun alreadyFired(c: Context, key: String): Boolean {
        val at = get(c, key) ?: return false
        val fired = firedAt(c, key) ?: return false
        return fired >= at - FIRE_TOLERANCE_MS
    }

    /** التنبيه وصل فعلاً: نسجّل الوقت ونشيل أي سجل فوات لنفس الموعد. */
    @Synchronized
    fun markFired(c: Context, key: String) {
        try {
            val at = get(c, key)
            val d = p(c)
            val e = d.edit().putLong("f_$key", System.currentTimeMillis())
            if (at != null) {
                val token = missToken(key, at)
                val kept = (d.getString(KEY_LOG, "") ?: "").split('\n')
                    .filter { it.isNotBlank() && !it.startsWith(token) }
                e.putString(KEY_LOG, kept.joinToString("\n"))
            }
            e.apply()
        } catch (_: Exception) {}
    }

    private fun missToken(key: String, at: Long) = "$key|$at|"

    fun isMissed(c: Context, key: String, now: Long = System.currentTimeMillis()): Boolean {
        val at = get(c, key) ?: return false
        if (now < at + graceFor(key)) return false
        val fired = firedAt(c, key) ?: return true
        return fired < at - FIRE_TOLERANCE_MS
    }

    /** المنبهات المستحقة اللي فات موعدها ولم تُسلّم بعد ولسه جوه مهلتها — للإنقاذ الفوري. */
    fun dueUndeliveredKeys(c: Context, keys: Collection<String>, now: Long = System.currentTimeMillis()): List<String> =
        keys.filter { key ->
            val at = get(c, key) ?: return@filter false
            now >= at && now < at + graceFor(key) && !alreadyFired(c, key)
        }

    /** أقرب موعد منبه مستقبلي لم يُنفذ بعد. */
    fun nextPendingAlarmAt(c: Context, keys: Collection<String>, now: Long = System.currentTimeMillis()): Long? =
        keys.mapNotNull { key ->
            val at = get(c, key) ?: return@mapNotNull null
            if (alreadyFired(c, key)) null else at.takeIf { it >= now - 60_000L }
        }.minOrNull()

    /** يسجّل الفوات مرة واحدة لكل موعد، بدون تكرار. */
    @Synchronized
    fun noteMiss(c: Context, key: String, replacing: Boolean = false) {
        try {
            val at = get(c, key) ?: return
            val now = System.currentTimeMillis()
            if (!isMissed(c, key, now) && !(replacing && at <= now && (firedAt(c, key) ?: 0L) < at - FIRE_TOLERANCE_MS)) return
            val d = p(c)
            val old = d.getString(KEY_LOG, "") ?: ""
            val token = missToken(key, at)
            if (old.split('\n').any { it.startsWith(token) }) return
            val line = "$token$now"
            val lines = (listOf(line) + old.split('\n').filter { it.isNotBlank() }).take(MAX_LOG)
            d.edit().putString(KEY_LOG, lines.joinToString("\n")).apply()
            publishMisses(c)
        } catch (_: Exception) {}
    }

    private const val MISSES_CHANNEL = "missed_reminders_v1"
    private const val MISSES_NOTIFICATION = 8200

    /** Retry after notification access is granted. No sound, no late Adhan playback. */
    @Synchronized
    /** سبب فوات التنبيه لو معروف، عشان يظهر على الشاشة مش يتخمّن. */
    fun missReason(c: Context, key: String): String? = when (ApiDiag.mode(c, key)) {
        "inexact" -> "المنبه كان غير دقيق (إذن المنبهات مقفول)"
        "exact_idle" -> "منبه دقيق بس النظام أجّله (Doze)"
        null -> "مفيش منبه مسجّل في النظام"
        else -> null
    }

    fun publishMisses(c: Context) {
        val recent = misses(c)
        if (recent.isEmpty()) return
        val newest = recent.first()
        val token = missToken(newest.key, newest.scheduledAt)
        val prefs = p(c)
        if (prefs.getString("last_posted_miss", null) == token) return
        val nm = c.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(MISSES_CHANNEL, "التنبيهات الفايتة", NotificationManager.IMPORTANCE_LOW))
        if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(MISSES_CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return
        val open = PendingIntent.getActivity(c, MISSES_NOTIFICATION, Intent(c, MainActivity::class.java).putExtra("open_tab", "ADHAN"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val body = recent.joinToString("\n") {
            val why = missReason(c, it.key)
            "${it.label} • ${stamp(it.scheduledAt)}" + (why?.let { w -> " — $w" } ?: "")
        }
        val notification = NotificationCompat.Builder(c, MISSES_CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher).setContentTitle("تنبيه فات: ${newest.label}")
            .setContentText("كان المفروض ${stamp(newest.scheduledAt)}")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setSilent(true)
            .setContentIntent(open).setAutoCancel(true).build()
        try {
            nm.notify(MISSES_NOTIFICATION, notification)
            prefs.edit().putString("last_posted_miss", token).apply()
        } catch (_: SecurityException) { /* Keep it in history for retry if permission is granted. */ }
    }

    data class MissLine(val key: String, val label: String, val scheduledAt: Long, val detectedAt: Long)

    /** آخر الفوات، الأحدث الأول. */
    fun misses(c: Context): List<MissLine> {
        val raw = try { p(c).getString(KEY_LOG, "") ?: "" } catch (_: Exception) { "" }
        return raw.split('\n').filter { it.isNotBlank() }.mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 3) null else {
                val key = parts[0]
                val at = parts[1].toLongOrNull() ?: return@mapNotNull null
                val det = parts[2].toLongOrNull() ?: return@mapNotNull null
                MissLine(key, label(key), at, det)
            }
        }
    }

    fun clearLog(c: Context) {
        try { p(c).edit().remove(KEY_LOG).apply() } catch (_: Exception) {}
    }

    fun stamp(ms: Long): String = SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(ms))

    /**
     * سبب فوات التنبيه بالدليل من السجل المحلي، مش تخمين:
     * - لو المستقبل سجّل وصول للتنبيه ده → التنبيه وصل، والمشكلة بعد الاستقبال.
     * - لو مفيش وصول وأسلوب الحجز كان دقيق (alarmclock/exact_idle) → النظام ما وصّلوش.
     * - لو الأسلوب غير دقيق → إذن المنبهات الدقيقة مقفول.
     * - لو مفيش أسلوب مسجّل → المنبه مش مسجل في النظام أصلاً.
     */
    /** وقت وصول التنبيه للمستقبل فعلاً (مللي ثانية) — بيسجله AdhanReceiver أول ما يشتغل. */
    fun markArrived(c: Context, key: String, at: Long = System.currentTimeMillis(), preserveIfFired: Boolean = true) {
        try {
            if (preserveIfFired && alreadyFired(c, key)) return
            p(c).edit().putLong("a_$key", at).apply()
        } catch (_: Exception) {}
    }

    fun arrivedAt(c: Context, key: String): Long? = try {
        val d = p(c)
        if (d.contains("a_$key")) d.getLong("a_$key", 0L) else null
    } catch (_: Exception) { null }

    fun missReasonText(c: Context, key: String, scheduledAt: Long): String {
        val arrivedAt = arrivedAt(c, key)
        val mode = ApiDiag.mode(c, key)
        return when {
            arrivedAt != null && arrivedAt >= scheduledAt - FIRE_TOLERANCE_MS ->
                "وصل للمستقبل ${stamp(arrivedAt)} والمشكلة بعد كده"
            mode == "inexact" -> "إذن المنبهات الدقيقة مقفول، فالتنبيه كان غير دقيق"
            mode == "exact_idle" || mode == "alarmclock" -> "النظام ما وصّلش التنبيه (Doze أو تقييد من الشركة المصنعة)"
            mode == null -> "المنبه مش مسجل في النظام"
            else -> "غير معروف (طريقة الحجز: $mode)"
        }
    }

    /** تقرير نصي يقرأه المستخدم أو يبعته لنا. */
    fun report(c: Context): String {
        val sb = StringBuilder()
        val list = misses(c)
        if (list.isEmpty()) {
            sb.appendLine("مفيش تنبيهات فاتت مسجلة.")
        } else {
            sb.appendLine("تنبيهات فاتت من غير ما تشتغل (${list.size}):")
            list.forEach {
                sb.appendLine(
                    "• ${it.label}: كان المفروض يشتغل ${stamp(it.scheduledAt)} — اتكشف ${stamp(it.detectedAt)}" +
                        " — السبب: ${missReasonText(c, it.key, it.scheduledAt)}"
                )
            }
        }
        sb.appendLine("--- المواعيد المسجلة دلوقتي ---")
        ALL_KEYS.forEach { k ->
            val at = get(c, k)
            sb.appendLine("${label(k)}: " + (at?.let { stamp(it) } ?: "مفيش منبه متسجل"))
        }
        return sb.toString().trim()
    }
}
