package com.example.data.more

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * مستقبل موحّد لتحديث جميع ويدجت ترتيلي عند:
 * - إعادة تشغيل الهاتف / تحديث التطبيق.
 * - تغيّر الوقت / المنطقة الزمنية / التوقيت الصيفي / التاريخ / اللغة.
 * - تبديل الوضع الليلي/النهاري في النظام (للويدجت المضبوطة على «تلقائي»).
 * - لحظة دخول وقت الصلاة القادمة (بأقل استهلاك للبطارية — بدون Polling).
 */
class WidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_NEXT_PRAYER_TICK,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_CONFIGURATION_CHANGED -> {
                WidgetConfigStore.refreshAll(context)
                scheduleNextPrayerTransition(context)
            }
        }
    }

    companion object {
        const val ACTION_NEXT_PRAYER_TICK = "com.example.action.WIDGET_NEXT_PRAYER_TICK"
        private const val REQ_TRANSITION = 7801

        fun scheduleNextPrayerTransition(context: Context) {
            try {
                val times = WidgetConfigStore.fivePrayers(context)
                val next = WidgetConfigStore.nextPrayerDetails(times) ?: return
                val at = next.second + 2_000L // ثانتين بعد الأذان لضمان انتقال الصلاة القادمة فورًا
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val i = Intent(context, WidgetUpdateReceiver::class.java).setAction(ACTION_NEXT_PRAYER_TICK)
                val pi = PendingIntent.getBroadcast(
                    context,
                    REQ_TRANSITION,
                    i,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                if (Build.VERSION.SDK_INT >= 23) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, at, pi)
                }
            } catch (_: Throwable) {}
        }
    }
}
