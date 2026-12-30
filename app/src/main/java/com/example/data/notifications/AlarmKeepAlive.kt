package com.example.data.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.data.local.TarteeliDatabase
import com.example.data.repository.PrayerRepository
import com.example.data.more.TarteeliClockWidgetProvider
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit

/**
 * حارس المنبهات: بيعيد جدولة **كل** المنبهات (الأذان، اللي قبله، الإقامة، الأذكار، الصلاة على النبي،
 * قيام الليل، الورد، رمضان) من غير ما المستخدم يفتح التطبيق.
 * بيشتغل من مكانين: كل ١٥ دقيقة بـWorkManager (بيقعد بعد إعادة التشغيل)، وعند فتح التطبيق.
 * ده اللي بيرجّع المنبهات لو النظام قتل التطبيق أو التطبيق اتحدّث.
 */
object AlarmKeepAlive {
    private const val WORK = "tarteeli_alarm_keepalive"
    private const val PREFS = "tarteeli_alarm_keepalive"
    private const val MIN_GAP_MS = 5 * 60 * 1000L

    fun schedule(c: Context) {
        try {
            val request = PeriodicWorkRequestBuilder<AlarmKeepAliveWorker>(15, TimeUnit.MINUTES)
                .setInitialDelay(1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        } catch (t: Throwable) {
            CrashLog.record(c, "AlarmKeepAlive.schedule", t)
        }
    }

    /** عند فتح التطبيق: إعادة جدولة كاملة، بحد أقصى مرة كل ٥ دقايق. */
    fun rearmSoon(c: Context) {
        val prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last_rearm", 0L) < MIN_GAP_MS) return
        prefs.edit().putLong("last_rearm", now).apply()
        Thread {
            try { fullRearm(c) } catch (t: Throwable) { CrashLog.record(c, "AlarmKeepAlive.rearm", t) }
        }.start()
    }

    /** إعادة جدولة كل حاجة مرة واحدة: المنبهات المحلية + منبهات الصلاة من قاعدة البيانات. */
    fun fullRearm(c: Context, forceReplace: Boolean = false) {
        // أولًا: إنقاذ أي تنبيه حان موعده وتأخر بسبب Doze أو تقييد النظام قبل إعادة الجدولة
        runCatching { AdhanNotificationScheduler.rescueDuePrayerAlarms(c) }
        BootReceiver.rearmLocal(c, forceArm = forceReplace)
        val db = TarteeliDatabase.getDatabase(c)
        val repo = PrayerRepository(db.tarteeliDao())
        val pair = runBlocking {
            val settings = repo.getSettingsOnce()
            settings to repo.loadPrayerTimes(settings)
        }
        AdhanNotificationScheduler.scheduleAll(
            c,
            pair.second,
            pair.first.notificationsEnabled,
            NotificationPrefs.isAzkarRemindersEnabled(c),
            forceReplace = forceReplace
        )
        TarteeliClockWidgetProvider.refreshAll(c)
    }
}

class AlarmKeepAliveWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result = try {
        AlarmKeepAlive.fullRearm(applicationContext)
        Result.success()
    } catch (t: Throwable) {
        CrashLog.record(applicationContext, "AlarmKeepAliveWorker", t)
        Result.retry()
    }
}
