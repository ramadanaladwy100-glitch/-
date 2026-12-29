package com.example.data.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R

/**
 * خدمة مقدمة دائمة: بتحافظ على عملية التطبيق حية عشان المنبه يلاقي حاجة تشغّله
 * حتى لو النظام أو الشركة المصنعة حاولوا يوقفوا التطبيق.
 *
 * قواعدها: مفيش wake locks، مفيش polling، مفيش أي شغل دوري — مجرد إنها موجودة.
 * الإشعار بتاعها هادي (IMPORTANCE_LOW، بدون صوت) وثابت مش بيتشال.
 */
class KeepAliveService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false
    @Volatile private var lastRescueCheckMs = 0L

    private val watchdogRunnable = Runnable {
        checkDueAlarmsAsync()
        scheduleNextWatchdogTick()
    }

    private val screenTickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            checkDueAlarmsAsync()
            scheduleNextWatchdogTick()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(K_ENABLED, true)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return try {
            goForeground()
            registerWatchdogReceiver()
            checkDueAlarmsAsync()
            scheduleNextWatchdogTick()
            prefs.edit()
                .putLong(K_STARTED_AT, System.currentTimeMillis())
                .putBoolean(K_RUNNING, true)
                .apply()
            FsDiag.record(this, "keepalive", "شغالة مع حارس الإنقاذ")
            START_STICKY
        } catch (t: Throwable) {
            FsDiag.record(this, "keepalive", "فشل التشغيل: ${t.javaClass.simpleName}: ${(t.message ?: "").take(100)}")
            CrashLog.record(this, "KeepAliveService", t)
            stopSelf()
            START_NOT_STICKY
        }
    }

    private fun registerWatchdogReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(this, screenTickReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
        }
    }

    private fun unregisterWatchdogReceiver() {
        if (!receiverRegistered) return
        runCatching { unregisterReceiver(screenTickReceiver) }
        receiverRegistered = false
    }

    private fun checkDueAlarmsAsync() {
        val now = System.currentTimeMillis()
        if (now - lastRescueCheckMs < 15_000L) return
        lastRescueCheckMs = now
        val app = applicationContext
        Thread {
            runCatching {
                AdhanNotificationScheduler.rescueDuePrayerAlarms(app)
            }
        }.start()
    }

    /** بدون WakeLock أو polling مكثف: نضبط فحصًا واحدًا بعد أقرب منبه بـ 20 ثانية كشبكة أمان داخل العملية. */
    private fun scheduleNextWatchdogTick() {
        handler.removeCallbacks(watchdogRunnable)
        val now = System.currentTimeMillis()
        val keys = (100..116).map { AlarmClock.prayerKey(it) }
        val nextAt = AlarmClock.nextPendingAlarmAt(this, keys, now) ?: return
        val delayMs = ((nextAt + 20_000L) - now).coerceIn(20_000L, 30 * 60_000L)
        handler.postDelayed(watchdogRunnable, delayMs)
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = channelId(nm)
        val open = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ترتيلي شغال")
            .setContentText("الأذان هيشتغل في ميعاده حتى لو التطبيق مقفول")
            .setContentIntent(pi)
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(this, NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    /** قناة هادية ومضمونة، ولو المستخدم قفلها بنعمل قناة بديلة. */
    private fun channelId(nm: NotificationManager): String {
        if (Build.VERSION.SDK_INT < 26) return CHANNEL
        for (id in listOf(CHANNEL, CHANNEL + "_b", CHANNEL + "_c")) {
            val existing = nm.getNotificationChannel(id)
            if (existing == null) {
                nm.createNotificationChannel(
                    NotificationChannel(id, "ترتيلي شغال في الخلفية", NotificationManager.IMPORTANCE_LOW).apply {
                        description = "إشعار ثابت بيضمن إن الأذان يشتغل في ميعاده"
                        setSound(null, null)
                        enableVibration(false)
                        setShowBadge(false)
                    }
                )
                return id
            }
            if (existing.importance != NotificationManager.IMPORTANCE_NONE) return id
        }
        return CHANNEL
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        recordKill("اتشالت من قايمة التطبيقات")
        scheduleRestart(this)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        handler.removeCallbacks(watchdogRunnable)
        unregisterWatchdogReceiver()
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_RUNNING, false).apply()
        recordKill("اتقتلت")
        if (getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_ENABLED, true)) scheduleRestart(this)
        super.onDestroy()
    }

    private fun recordKill(why: String) {
        try {
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(K_LAST_KILL, System.currentTimeMillis()).apply()
            FsDiag.record(this, "keepalive", "وقفت: $why")
        } catch (_: Exception) {}
    }

    companion object {
        const val CHANNEL = "tarteeli_keepalive_v1"
        const val NOTIF_ID = 9100
        const val PREFS = "tarteeli_keepalive"
        const val K_ENABLED = "enabled"
        const val K_RUNNING = "running"
        const val K_STARTED_AT = "started_at"
        const val K_LAST_KILL = "last_kill"
        const val ACTION_RESTART = "com.example.action.KEEPALIVE_RESTART"

        fun isEnabled(c: Context): Boolean =
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_ENABLED, true)

        fun setEnabled(c: Context, on: Boolean) {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_ENABLED, on).apply()
            if (on) start(c) else stop(c)
        }

        fun start(c: Context): Boolean = try {
            ContextCompat.startForegroundService(c, Intent(c, KeepAliveService::class.java))
            true
        } catch (t: Throwable) {
            FsDiag.record(c, "keepalive", "تعذر التشغيل: ${t.javaClass.simpleName}")
            false
        }

        fun stop(c: Context) {
            try { c.stopService(Intent(c, KeepAliveService::class.java)) } catch (_: Throwable) {}
        }

        /** إعادة تشغيل سريعة من غير أي polling: منبه واحد بعد ثواني. */
        fun scheduleRestart(c: Context) {
            try {
                val intent = Intent(c, BootReceiver::class.java).setAction(ACTION_RESTART)
                val pi = PendingIntent.getBroadcast(
                    c, 9911, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val am = c.getSystemService(AlarmManager::class.java)
                val at = System.currentTimeMillis() + 5_000L
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
            } catch (_: Throwable) {}
        }
    }
}
