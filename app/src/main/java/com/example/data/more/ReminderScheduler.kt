package com.example.data.more

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.SystemAlarm
import java.util.Calendar

object ReminderScheduler {
    const val ACTION = "com.example.action.MORE_REMINDER"
    const val EXTRA_KIND = "kind"
    const val CHANNEL = "more_reminders_v1"
    private val KINDS = listOf(MoreStore.K_WIRD, MoreStore.K_SLEEP, MoreStore.K_FASTING, MoreStore.K_MORNING, MoreStore.K_EVENING)

    private fun req(kind: String) = 410 + KINDS.indexOf(kind)

    private fun pending(c: Context, kind: String): PendingIntent {
        val i = Intent(c, MoreReminderReceiver::class.java).apply {
            action = ACTION
            putExtra(EXTRA_KIND, kind)
        }
        return PendingIntent.getBroadcast(c, req(kind), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "تذكيرات الورد والصيام والأذكار", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    private fun nextAt(c: Context, kind: String): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, MoreStore.remHour(c, kind))
        cal.set(Calendar.MINUTE, MoreStore.remMinute(c, kind))
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis() + 1000) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /**
     * forceArm=true لما يكون النظام مسح طابور المنبهات (ريستارت/تحديث التطبيق/تغيير وقت):
     * الوقت المخزّن ممكن يطابق الجديد، وSystemAlarm بيتخطى الحجز المتطابق — فبنسجّل من جديد بالإجبار.
     */
    fun rescheduleAll(c: Context, forceArm: Boolean = false) {
        ensureChannel(c)
        for (k in KINDS) {
            val key = AlarmClock.remKey(k)
            if (MoreStore.remEnabled(c, k)) {
                SystemAlarm.arm(c, key, nextAt(c, k), pending(c, k), skipIfIdentical = !forceArm)
            } else {
                SystemAlarm.cancel(c, key, pending(c, k))
            }
        }
    }

    /** Hijri month (0-based) and day for a given calendar */
    private fun hijri(cal: Calendar): Pair<Int, Int> {
        val h = HijriUtils.of(cal)
        return h.month to h.day
    }

    /** Text describing why tomorrow is a recommended fasting day, or null */
    fun fastingReasonFor(cal: Calendar): String? {
        val (month, day) = hijri(cal)
        if (month == 8) return null // Ramadan: obligatory fast already
        if (month == 9 && day == 1) return null // Eid al-Fitr
        if (month == 11 && day in 10..13) return null // Eid al-Adha and tashreeq
        if (day in 13..15) return "من الأيام البيض"
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "يوم الاثنين"
            Calendar.THURSDAY -> "يوم الخميس"
            else -> null
        }
    }

    fun notify(c: Context, id: Int, title: String, text: String, openTab: String? = null) {
        ensureChannel(c)
        val launch = (c.packageManager.getLaunchIntentForPackage(c.packageName)
            ?: Intent(c, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            .apply { if (openTab != null) putExtra("open_tab", openTab) }
        val pi = PendingIntent.getActivity(c, id, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pi)
        try { NotificationManagerCompat.from(c).notify(id, b.build()) } catch (_: SecurityException) {}
    }
}

class MoreReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: return
        if (MoreStore.remEnabled(context, kind) && AlarmClock.acceptFire(context, AlarmClock.remKey(kind))) {
            when (kind) {
                MoreStore.K_WIRD -> ReminderScheduler.notify(context, 421, "وردك اليومي", "لا تنسَ وردك من القرآن اليوم، ولو صفحة واحدة.")
                MoreStore.K_MORNING -> ReminderScheduler.notify(context, 424, "أذكار الصباح", "أصبحنا وأصبح الملك لله. اقرأ أذكار الصباح الآن.", "AZKAR")
                MoreStore.K_EVENING -> ReminderScheduler.notify(context, 425, "أذكار المساء", "أمسينا وأمسى الملك لله. اقرأ أذكار المساء الآن.", "AZKAR")
                MoreStore.K_SLEEP -> ReminderScheduler.notify(context, 422, "أذكار النوم", "اقرأ أذكار النوم: آية الكرسي والمعوذات قبل أن تنام.")
                MoreStore.K_FASTING -> {
                    val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                    val why = ReminderScheduler.fastingReasonFor(tomorrow)
                    if (why != null) ReminderScheduler.notify(context, 423, "غدًا يوم صيام", "غدًا $why. انوِ الصيام من الليلة.")
                }
            }
        }
        ReminderScheduler.rescheduleAll(context)
    }
}
