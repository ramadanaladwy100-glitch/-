package com.example.data.ramadan

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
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
}

/**
 * تنبيه قبل الإفطار وتنبيه قبل السحور، كل واحد بمدة يختارها المستخدم.
 * المواعيد بتتحسب من نفس حساب الإمساكية (مغرب اليوم للإفطار، وإمساك اليوم للسحور)،
 * والمنبه بيتظبط بـ setAlarmClock عشان يشتغل في وضع النوم العميق، وبعد ما يشتغل
 * بيتظبط لليوم اللي بعده.
 */
object RamadanReminders {

    const val ACTION_IFTAR = "com.example.action.RAMADAN_IFTAR"
    const val ACTION_SUHOOR = "com.example.action.RAMADAN_SUHOOR"
    const val CHANNEL = "ramadan_reminders_v1"
    private const val REQ_IFTAR = 810
    private const val REQ_SUHOOR = 811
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

    private fun schedule(c: Context, iftar: Boolean, at: Long?) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val p = pi(c, iftar)
        if (at == null) {
            am.cancel(p)
            return
        }
        try {
            val show = PendingIntent.getActivity(
                c, (if (iftar) REQ_IFTAR else REQ_SUHOOR) + 100,
                c.packageManager.getLaunchIntentForPackage(c.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), p)
        } catch (_: Exception) {
        }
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

    /** بيتنادى عند فتح التطبيق وبعد أي تغيير في الإعدادات. */
    fun reschedule(c: Context) {
        ensureChannel(c)
        val now = System.currentTimeMillis()
        schedule(c, true, if (RamadanPrefs.iftarOn(c)) nextFire(c, true, now) else null)
        schedule(c, false, if (RamadanPrefs.suhoorOn(c)) nextFire(c, false, now) else null)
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
