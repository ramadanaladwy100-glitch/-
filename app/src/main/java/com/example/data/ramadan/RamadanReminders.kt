package com.example.data.ramadan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.notifications.SystemAlarm
import com.example.data.local.TarteeliDatabase
import com.example.data.repository.PrayerRepository
import kotlinx.coroutines.runBlocking
import java.util.Calendar

/** إعدادات تنبيهات رمضان: تشغيل/إيقاف وعدد الدقايق قبل كل واحد. */
object RamadanPrefs {
    private const val P = "tarteeli_ramadan"

    private fun sp(c: Context) = c.getSharedPreferences(P, Context.MODE_PRIVATE)

    fun iftarOn(c: Context) = sp(c).getBoolean("iftar_on", true)
    fun setIftarOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("iftar_on", v).apply()

    fun iftarBefore(c: Context) = sp(c).getInt("iftar_before", 15)
    fun setIftarBefore(c: Context, v: Int) = sp(c).edit().putInt("iftar_before", v).apply()

    fun suhoorOn(c: Context) = sp(c).getBoolean("suhoor_on", true)
    fun setSuhoorOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("suhoor_on", v).apply()

    fun suhoorBefore(c: Context) = sp(c).getInt("suhoor_before", 30)
    fun setSuhoorBefore(c: Context, v: Int) = sp(c).edit().putInt("suhoor_before", v).apply()

    /** مدفع الإفطار: ١٠ ثواني قبل المغرب و٢٠ دقيقة قبل الفجر. منفصل عن تنبيهات الإفطار/السحور. */
    fun cannonOn(c: Context) = sp(c).getBoolean("cannon_on", true)
    fun setCannonOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("cannon_on", v).apply()

    /** تهنئة رمضان الصوتية بعد مدفع الإفطار */
    fun greetingOn(c: Context) = sp(c).getBoolean("greeting_on", true)
    fun setGreetingOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("greeting_on", v).apply()
}

/**
 * تنبيه قبل الإفطار وتنبيه قبل السحور، كل واحد بمدة يختارها المستخدم.
 * المواعيد بتتحسب من نفس حساب الإمساكية (مغرب اليوم للإفطار، وإمساك اليوم للسحور)،
 * والمنبه بيتظبط مع السماح بالتنفيذ أثناء الخمول، وبعد ما يشتغل
 * بيتظبط لليوم اللي بعده.
 */
object RamadanReminders {

    const val ACTION_IFTAR = "com.example.action.RAMADAN_IFTAR"
    const val ACTION_SUHOOR = "com.example.action.RAMADAN_SUHOOR"
    const val ACTION_CANNON_IFTAR = "com.example.action.RAMADAN_CANNON_IFTAR"
    const val ACTION_CANNON_FAJR = "com.example.action.RAMADAN_CANNON_FAJR"
    const val CHANNEL = "ramadan_reminders_v1"
    private const val REQ_IFTAR = 810
    private const val REQ_SUHOOR = 811
    private const val REQ_CANNON_IFTAR = 812
    private const val REQ_CANNON_FAJR = 813
    private const val DAY = 86_400_000L

    fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "تنبيهات رمضان", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه قبل الإفطار وقبل السحور"
                    enableVibration(true)
                }
            )
        }
    }

    private fun pi(c: Context, iftar: Boolean): PendingIntent {
        val intent = Intent(c, RamadanReminderReceiver::class.java).apply {
            action = if (iftar) ACTION_IFTAR else ACTION_SUHOOR
        }
        return PendingIntent.getBroadcast(
            c, if (iftar) REQ_IFTAR else REQ_SUHOOR, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun alarmKey(iftar: Boolean) = if (iftar) "ramadan_iftar" else "ramadan_suhoor"

    private fun schedule(c: Context, iftar: Boolean, at: Long?, forceArm: Boolean = false) {
        val key = alarmKey(iftar)
        if (at == null) SystemAlarm.cancel(c, key, pi(c, iftar))
        else SystemAlarm.arm(c, key, at, pi(c, iftar), skipIfIdentical = !forceArm)
    }

    /** أول موعد تنبيه جاي (اليوم أو في أيام رمضان الجاية). */
    private fun nextFire(c: Context, iftar: Boolean, now: Long): Long? {
        val settings = try {
            runBlocking {
                PrayerRepository(TarteeliDatabase.getDatabase(c).tarteeliDao()).getSettingsOnce()
            }
        } catch (_: Exception) {
            return null
        }
        val lead = if (iftar) RamadanPrefs.iftarBefore(c) else RamadanPrefs.suhoorBefore(c)
        val base = startOfDay(now)
        for (d in 0..5) {
            val dayStart = base + d * DAY
            val noon = dayStart + 12 * 3_600_000L
            val h = RamadanCalc.hijri(noon)
            if (h.second != 8) continue
            val t = RamadanCalc.timesFor(noon, settings)
            val minutes = (if (iftar) t[2] else t[0]) - lead
            val fire = dayStart + minutes * 60_000L
            if (fire > now + 30_000L) return fire
        }
        return null
    }

    private fun startOfDay(now: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    // ---------- مدفع الإفطار ----------
    /** المدفع بيضرب ١٠ ثواني قبل أذان المغرب و٢٠ دقيقة قبل أذان الفجر (مش بإعدادات التنبيهات). */
    /** احتياطي لو مقدرناش نقرا مدة الملف (المدد الحقيقية ٦.٣١ث + ٦.٥٦ث) */
    const val CANNON_IFTAR_LEAD_MS = 13_000L
    const val CANNON_FAJR_LEAD_MS = 20 * 60_000L
    private const val CANNON_FALLBACK_MS = 6_310L
    private const val GREETING_FALLBACK_MS = 6_560L

    private var cannonMsCache: Long = 0L
    private var greetingMsCache: Long = 0L

    /** مدة ملف صوت حقيقية من الملف نفسه (مش رقم مكتوب في الكود) */
    private fun clipMs(c: Context, resId: Int, fallback: Long): Long = try {
        val afd = c.resources.openRawResourceFd(resId) ?: return fallback
        val retriever = android.media.MediaMetadataRetriever()
        retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        val ms = retriever.extractMetadata(
            android.media.MediaMetadataRetriever.METADATA_KEY_DURATION
        )?.toLongOrNull() ?: fallback
        retriever.release()
        afd.close()
        if (ms in 500L..120_000L) ms else fallback
    } catch (_: Throwable) {
        fallback
    }

    fun cannonMs(c: Context): Long {
        if (cannonMsCache == 0L) cannonMsCache = clipMs(c, R.raw.iftar_cannon, CANNON_FALLBACK_MS)
        return cannonMsCache
    }

    fun greetingMs(c: Context): Long {
        if (greetingMsCache == 0L) greetingMsCache = clipMs(c, R.raw.ramadan_greeting, GREETING_FALLBACK_MS)
        return greetingMsCache
    }

    /**
     * قد إيه قبل المغرب نبدأ: مجموع مدة المدفع + مدة التهنئة (لو التهنئة شغالة)،
     * عشان الاتنين يخلصوا بالظبط مع بداية الأذان. بيتحسب من الملفات نفسها.
     */
    fun iftarLeadMs(c: Context): Long {
        val greeting = if (RamadanPrefs.greetingOn(c)) greetingMs(c) else 0L
        return cannonMs(c) + greeting
    }

    fun cannonKey(iftar: Boolean) = if (iftar) "ramadan_cannon_iftar" else "ramadan_cannon_fajr"

    /**
     * موعد ضرب المدفع لليوم: بداية اليوم + دقايق الصلاة − مدة التقديم.
     * دالة نقية عشان تتختبر لوحدها.
     */
    fun cannonFireFor(
        dayStart: Long,
        maghribMinutes: Int,
        fajrMinutes: Int,
        iftar: Boolean,
        iftarLead: Long = CANNON_IFTAR_LEAD_MS
    ): Long =
        if (iftar) dayStart + maghribMinutes * 60_000L - iftarLead
        else dayStart + fajrMinutes * 60_000L - CANNON_FAJR_LEAD_MS

    private fun cannonPi(c: Context, iftar: Boolean): PendingIntent {
        val intent = Intent(c, RamadanReminderReceiver::class.java).apply {
            action = if (iftar) ACTION_CANNON_IFTAR else ACTION_CANNON_FAJR
        }
        return PendingIntent.getBroadcast(
            c, if (iftar) REQ_CANNON_IFTAR else REQ_CANNON_FAJR, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleCannon(c: Context, iftar: Boolean, at: Long?, forceArm: Boolean = false) {
        val key = cannonKey(iftar)
        if (at == null) SystemAlarm.cancel(c, key, cannonPi(c, iftar))
        else SystemAlarm.arm(c, key, at, cannonPi(c, iftar), skipIfIdentical = !forceArm)
    }

    /** أقرب موعد مدفع جاي في يوم من أيام رمضان. */
    private fun nextCannonFire(c: Context, iftar: Boolean, now: Long): Long? {
        val settings = try {
            runBlocking {
                PrayerRepository(TarteeliDatabase.getDatabase(c).tarteeliDao()).getSettingsOnce()
            }
        } catch (_: Exception) {
            return null
        }
        val base = startOfDay(now)
        for (d in 0..5) {
            val dayStart = base + d * DAY
            val noon = dayStart + 12 * 3_600_000L
            if (RamadanCalc.hijri(noon).second != 8) continue
            val t = RamadanCalc.timesFor(noon, settings)
            val fire = cannonFireFor(dayStart, t[2], t[0], iftar, iftarLeadMs(c))
            if (fire > now + 30_000L) return fire
        }
        return null
    }

    /** بيشغّل صوت المدفع ويطلع إشعار بسيط. */
    fun playCannon(c: Context, iftar: Boolean) {
        ensureChannel(c)
        CannonPlayerService.start(c, iftar)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (iftar) "مدفع الإفطار 🌙" else "مدفع السحور 🌙")
            .setContentText(if (iftar) "المغرب قرّب — فطّر بالهنا" else "الفجر قرّب — قوم اتسحّر")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        try {
            NotificationManagerCompat.from(c).notify(if (iftar) 8121 else 8122, n)
        } catch (_: SecurityException) {
        }
    }

    /** للمراجعة على المحاكي: بتبعت نفس البث اللي المنبه الحقيقي بيبعته. */
    fun testCannon(c: Context, iftar: Boolean) {
        val i = Intent(c, RamadanReminderReceiver::class.java).apply {
            action = if (iftar) ACTION_CANNON_IFTAR else ACTION_CANNON_FAJR
        }
        c.sendBroadcast(i)
    }

    /** بيتنادى عند فتح التطبيق وبعد أي تغيير في الإعدادات. */
    fun reschedule(c: Context, forceArm: Boolean = false) {
        ensureChannel(c)
        val now = System.currentTimeMillis()
        schedule(c, true, if (RamadanPrefs.iftarOn(c)) nextFire(c, true, now) else null, forceArm)
        schedule(c, false, if (RamadanPrefs.suhoorOn(c)) nextFire(c, false, now) else null, forceArm)
        val cannon = RamadanPrefs.cannonOn(c)
        scheduleCannon(c, true, if (cannon) nextCannonFire(c, true, now) else null, forceArm)
        scheduleCannon(c, false, if (cannon) nextCannonFire(c, false, now) else null, forceArm)
    }

    fun show(c: Context, iftar: Boolean) {
        ensureChannel(c)
        val lead = if (iftar) RamadanPrefs.iftarBefore(c) else RamadanPrefs.suhoorBefore(c)
        val title = if (iftar) "الإفطار بعد $lead دقيقة" else "السحور بعده $lead دقيقة"
        val body = if (iftar) "جهّز فطورك، المغرب قريب 🌙" else "قوم اتسحّر قبل الإمساك 🌙"
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        try {
            NotificationManagerCompat.from(c).notify(if (iftar) 8101 else 8102, n)
        } catch (_: SecurityException) {
        }
    }
}
