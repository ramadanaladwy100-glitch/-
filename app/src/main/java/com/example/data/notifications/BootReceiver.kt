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
        // إعادة تشغيل الخدمة الدائمة بعد ما النظام/الشركة يقفلوها
        if (action == KeepAliveService.ACTION_RESTART) {
            if (KeepAliveService.isEnabled(context)) KeepAliveService.start(context)
            return
        }
        if (!handles(action)) return
        if (action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED && !SystemAlarm.exactAllowed(context)) return
        val pendingResult = goAsync()
        Thread {
            try {
                // مسار واحد لإعادة الجدولة: نفسه اللي بيشتغل من الحارس كل ١٥ دقيقة ومن فتح التطبيق
                AlarmKeepAlive.fullRearm(context)
                // بعد إعادة التشغيل: نرجّع الخدمة الدائمة لو مفعّلة
                if (KeepAliveService.isEnabled(context)) KeepAliveService.start(context)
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
            runCatching {
                com.example.data.more.WidgetConfigStore.refreshAll(context)
                com.example.data.more.WidgetUpdateReceiver.scheduleNextPrayerTransition(context)
            }
        }
    }
}
