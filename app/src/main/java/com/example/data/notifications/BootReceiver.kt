package com.example.data.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.util.Log
import android.content.Context
import android.content.Intent
import com.example.data.local.TarteeliDatabase
import com.example.data.repository.PrayerRepository
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // بعد كل تحديث للتطبيق النظام بيلغي المنبهات، وكذلك بعد تغيير الوقت أو التوقيت
        val action = intent.action
        if (!handles(action)) return
        if (action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED && !SystemAlarm.exactAllowed(context)) return
        val pendingResult = goAsync()
        Thread {
            try {
                rearmLocal(context)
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
                // بعد الريستارت أو تحديث التطبيق: ويدجت «ساعة ترتيلي» يتحدّث ويرجّع منبّه التحديث
                com.example.data.more.TarteeliClockWidgetProvider.refreshAll(context)
            } catch (e: Exception) {
                Log.w("TarteeliAlarm", "Could not refresh prayer alarms after $action", e)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    companion object {
        internal fun handles(action: String?): Boolean = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED || action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED || action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED

        internal fun rearmLocal(context: Context) {
            listOf<(Context) -> Unit>(
                { SalawatScheduler.reschedule(it) },
                { com.example.data.more.ReminderScheduler.rescheduleAll(it) },
                { com.example.data.ramadan.RamadanReminders.reschedule(it) },
                { QiyamReminder.reschedule(it) }
            ).forEach { schedule ->
                try { schedule(context) } catch (e: Exception) {
                    Log.w("TarteeliAlarm", "Could not refresh a reminder group", e)
                }
            }
            AlarmClock.publishMisses(context)
        }
    }
}
