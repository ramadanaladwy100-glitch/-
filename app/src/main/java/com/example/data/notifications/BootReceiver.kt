package com.example.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.TarteeliDatabase
import com.example.data.repository.PrayerRepository
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // بعد كل تحديث للتطبيق النظام بيلغي المنبهات، وكذلك بعد تغيير الوقت أو التوقيت
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return
        try { SalawatScheduler.reschedule(context) } catch (_: Exception) {}
        try { com.example.data.more.ReminderScheduler.rescheduleAll(context) } catch (_: Exception) {}
        val pendingResult = goAsync()
        Thread {
            try {
                val db = TarteeliDatabase.getDatabase(context)
                val repo = PrayerRepository(db.tarteeliDao())
                val pair = runBlocking {
                    val settings = repo.getSettingsOnce()
                    val times = repo.loadPrayerTimes(settings)
                    settings to times
                }
                AdhanNotificationScheduler.scheduleAll(
                    context,
                    pair.second,
                    pair.first.notificationsEnabled,
                    NotificationPrefs.isAzkarRemindersEnabled(context)
                )
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
