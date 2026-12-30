package com.example.data.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.TarteeliDatabase
import com.example.data.model.PrayerSettings
import com.example.data.ramadan.RamadanCalc
import com.example.data.repository.PrayerRepository
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** تشغيل/إيقاف منبه قيام الليل — محفوظ على الموبايل. */
object QiyamPrefs {
    private const val P = "tarteeli_qiyam"
    private fun sp(c: Context) = c.getSharedPreferences(P, Context.MODE_PRIVATE)
    fun on(c: Context) = sp(c).getBoolean("on", false)
    fun setOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("on", v).apply()
}

/**
 * منبه الثلث الأخير من الليل: بيتحسب من عشاء الليلة وفجر اللي بعدها بنفس حساب المواقيت
 * اللي التطبيق بيستخدمه، وبيتظبط على مسار المنبهات الدقيقة. لما يشتغل بيشغّل تسجيل
 * صوتي حقيقي معتمد («لا تنسَ قيام الليل يا عبد الله») — مفيش صوت مولّد.
 */
object QiyamReminder {
    const val ACTION = "com.example.action.QIYAM_ALARM"
    const val CHANNEL = "qiyam_reminders_v1"
    const val KEY = "qiyam"
    private const val REQ = 830
    private const val DAY = 86_400_000L
    private const val NOTIF_ID = 8301

    data class Plan(val ishaAt: Long, val fajrAt: Long, val lastThirdAt: Long)

    fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "قيام الليل", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه في الثلث الأخير من الليل"
                    // الصوت بيشغّله التسجيل نفسه من خدمة الصوت، فالقناة نفسها صامتة
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 400, 200, 400)
                }
            )
        }
    }

    private fun pi(c: Context): PendingIntent {
        val i = Intent(c, QiyamReceiver::class.java).setAction(ACTION)
        return PendingIntent.getBroadcast(c, REQ, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** بداية الثلث الأخير = العشاء + تلتين المدة بين العشاء والفجر اللي بعده. */
    fun lastThird(ishaAt: Long, fajrAt: Long): Long = ishaAt + ((fajrAt - ishaAt) * 2) / 3

    /**
     * موعد الثلث الأخير لليلة واحدة من دقايق الصلاة.
     * دالة نقية عشان تتختبر لوحدها من غير أي حاجة على الجهاز.
     */
    fun nightPlan(dayStart: Long, ishaMinutes: Int, fajrNextMinutes: Int): Plan {
        val ishaAt = dayStart + ishaMinutes * 60_000L
        val fajrAt = dayStart + DAY + fajrNextMinutes * 60_000L
        return Plan(ishaAt, fajrAt, lastThird(ishaAt, fajrAt))
    }

    private fun settings(c: Context): PrayerSettings? = try {
        runBlocking { PrayerRepository(TarteeliDatabase.getDatabase(c).tarteeliDao()).getSettingsOnce() }
    } catch (_: Exception) {
        null
    }

    private fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun planForDay(settings: PrayerSettings, dayStart: Long): Plan? {
        val noon = dayStart + 12 * 3_600_000L
        val tomorrowNoon = startOfDay(dayStart + DAY + 12 * 3_600_000L) + 12 * 3_600_000L
        val ishaMin = RamadanCalc.timesFor(noon, settings)[3]
        val fajrMin = RamadanCalc.timesFor(tomorrowNoon, settings)[1]
        if (ishaMin <= 0 || fajrMin <= 0) return null
        val plan = nightPlan(dayStart, ishaMin, fajrMin)
        return if (plan.fajrAt > plan.ishaAt) plan else null
    }

    /** أقرب موعد جاي للثلث الأخير (الليلة الجاية أو اللي بعدها)، أو null لو المواقيت مش متاحة. */
    fun plan(c: Context, now: Long = System.currentTimeMillis()): Plan? {
        val s = settings(c) ?: return null
        val today = startOfDay(now)
        for (d in -1..2) {
            val dayStart = startOfDay(today + d * DAY + 12 * 3_600_000L)
            val p = planForDay(s, dayStart) ?: continue
            if (p.lastThirdAt > now + 60_000L) return p
        }
        return null
    }

    fun nextFire(c: Context, now: Long = System.currentTimeMillis()): Long? = plan(c, now)?.lastThirdAt

    /** بيتنادى عند فتح التطبيق وبعد أي تغيير أو ريستارت. */
    fun reschedule(c: Context, forceArm: Boolean = false) {
        ensureChannel(c)
        val at = if (QiyamPrefs.on(c)) nextFire(c) else null
        if (at == null) SystemAlarm.cancel(c, KEY, pi(c))
        else SystemAlarm.arm(c, KEY, at, pi(c), skipIfIdentical = !forceArm)
    }

    fun clock(ms: Long): String {
        val f = SimpleDateFormat("h:mm", Locale.US).format(Date(ms))
        val h = Calendar.getInstance().apply { timeInMillis = ms }.get(Calendar.HOUR_OF_DAY)
        return f + " " + if (h < 12) "ص" else "م"
    }

    fun show(c: Context) {
        ensureChannel(c)
        val open = PendingIntent.getActivity(
            c,
            NOTIF_ID,
            Intent(c, MainActivity::class.java).putExtra("open_more", "QIYAM"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = "دخل الثلث الأخير من الليل. قوم صلّي ولو ركعتين، وادعُ لنفسك ولأهلك."
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("قيام الليل")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(c).notify(NOTIF_ID, n)
        } catch (_: SecurityException) {
        }
    }

    /** التسجيل الصوتي المعتمد لمنبه قيام الليل، في خدمة مقدمة عشان يشتغل والتطبيق مقفول. */
    fun playVoice(c: Context) {
        PreVoiceService.start(c, R.raw.qiyam_voice, "قيام الليل")
    }

    fun fire(c: Context) {
        show(c)
        playVoice(c)
    }

    /** زرار التجربة: نفس الإشعار ونفس الصوت، من غير ما يغيّر ميعاد المنبه. */
    fun test(c: Context) {
        ensureChannel(c)
        show(c)
        playVoice(c)
    }
}

class QiyamReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != QiyamReminder.ACTION) return
        if (QiyamPrefs.on(context) && AlarmClock.acceptFire(context, QiyamReminder.KEY)) {
            QiyamReminder.fire(context)
        }
        QiyamReminder.reschedule(context)
    }
}
