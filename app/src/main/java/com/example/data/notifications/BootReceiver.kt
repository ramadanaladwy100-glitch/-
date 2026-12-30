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
                // الريستارت كمان بيفضّي طابور المنبهات في النظام، زي تغيير الوقت وتحديث التطبيق.
                val forceReplace = action == Intent.ACTION_BOOT_COMPLETED ||
                    action == ACTION_QUICKBOOT || action == ACTION_HTC_QUICKBOOT ||
                    action == Intent.ACTION_TIME_CHANGED ||
                    action == Intent.ACTION_TIMEZONE_CHANGED ||
                    action == Intent.ACTION_MY_PACKAGE_REPLACED ||
                    action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
                AdhanEventLog.record(
                    context,
                    AdhanEventLog.STAGE_SYSTEM,
                    "",
                    "إعادة جدولة التنبيهات بعد: $action"
                )
                AlarmKeepAlive.fullRearm(context, forceReplace = forceReplace)
                if (KeepAliveService.isEnabled(context)) {
                    runCatching { KeepAliveService.start(context) }
                }
            } catch (e: Exception) {
                Log.w("TarteeliAlarm", "Could not refresh prayer alarms after $action", e)
                AdhanEventLog.record(context, AdhanEventLog.STAGE_FAILED, "", "فشل إعادة الجدولة بعد $action: ${e.javaClass.simpleName}")
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    companion object {
        internal const val ACTION_QUICKBOOT = "android.intent.action.QUICKBOOT_POWERON"
        internal const val ACTION_HTC_QUICKBOOT = "com.htc.intent.action.QUICKBOOT_POWERON"

        internal fun handles(action: String?): Boolean = action == Intent.ACTION_BOOT_COMPLETED ||
            action == ACTION_QUICKBOOT || action == ACTION_HTC_QUICKBOOT ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED || action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED || action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED

        /**
         * forceArm=true يعني النظام مسح طابور المنبهات (ريستارت/تحديث/تغيير وقت/إذن):
         * لازم نسجّل من جديد بالإجبار، لأن SystemAlarm بيتخطى حجز نفس الموعد المتطابق.
         */
        internal fun rearmLocal(context: Context, forceArm: Boolean = true) {
            listOf<(Context) -> Unit>(
                { SalawatScheduler.reschedule(it, forceArm = forceArm) },
                { com.example.data.more.ReminderScheduler.rescheduleAll(it, forceArm = forceArm) },
                { com.example.data.ramadan.RamadanReminders.reschedule(it, forceArm = forceArm) },
                { QiyamReminder.reschedule(it, forceArm = forceArm) }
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
