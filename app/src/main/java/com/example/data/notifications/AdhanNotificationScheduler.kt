package com.example.data.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.model.PrayerTimesData
import java.util.Calendar

object AdhanNotificationScheduler {

    const val CHANNEL_ADHAN = "adhan_alerts"
    const val CHANNEL_AZKAR = "azkar_reminders"
    const val ACTION_ALARM = "com.example.action.PRAYER_ALARM"

    const val EXTRA_KIND = "kind" // "adhan" or "azkar"
    const val EXTRA_TITLE = "title"
    const val EXTRA_BODY = "body"
    const val EXTRA_REQ = "req"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ADHAN) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ADHAN, "تنبيهات الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه عند دخول وقت كل صلاة"
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_AZKAR) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_AZKAR, "تذكير الأذكار", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "تذكير يومي بأذكار الصباح والمساء"
                }
            )
        }
    }

    private fun alarmPendingIntent(context: Context, reqCode: Int, kind: String, title: String, body: String): PendingIntent {
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            action = ACTION_ALARM
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_REQ, reqCode)
        }
        return PendingIntent.getBroadcast(
            context, reqCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun showIntent(context: Context): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextOccurrence(hour24: Int, minute: Int, offsetMinutes: Int = 0): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            add(Calendar.MINUTE, offsetMinutes)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleExact(context: Context, triggerAt: Long, pi: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            // setAlarmClock is exact and does not require SCHEDULE_EXACT_ALARM
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent(context)), pi)
        } catch (e: Exception) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } catch (_: Exception) {
            }
        }
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (req in 100..106) {
            am.cancel(alarmPendingIntent(context, req, "x", "", ""))
        }
    }

    fun scheduleAll(context: Context, times: PrayerTimesData, adhanEnabled: Boolean, azkarEnabled: Boolean) {
        ensureChannels(context)
        cancelAll(context)

        if (adhanEnabled) {
            val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            prayers.forEachIndexed { idx, p ->
                scheduleExact(
                    context,
                    nextOccurrence(p.hour24, p.minute),
                    alarmPendingIntent(
                        context, 100 + idx, "adhan",
                        "حان الآن وقت صلاة ${p.nameArabic}",
                        "تنبيه من تطبيق ترتيلي"
                    )
                )
            }
        }

        if (azkarEnabled) {
            // أذكار الصباح بعد الفجر بقليل، وأذكار المساء بعد العصر بقليل
            scheduleExact(
                context,
                nextOccurrence(times.fajr.hour24, times.fajr.minute, 25),
                alarmPendingIntent(context, 105, "azkar", "أذكار الصباح", "لا تنسَ أذكار الصباح من تطبيق ترتيلي")
            )
            scheduleExact(
                context,
                nextOccurrence(times.asr.hour24, times.asr.minute, 25),
                alarmPendingIntent(context, 106, "azkar", "أذكار المساء", "لا تنسَ أذكار المساء من تطبيق ترتيلي")
            )
        }
    }
}
