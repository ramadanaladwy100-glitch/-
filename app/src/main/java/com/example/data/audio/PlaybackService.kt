package com.example.data.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R

/**
 * خدمة تشغيل في المقدمة: بتخلّي الصوت (القرّاء، الإذاعات، السورة المحمّلة)
 * شغّال لما المستخدم يخرج من التطبيق أو يقفل الشاشة، وبتحطّ إشعار فيه
 * زرار إيقاف مؤقت/تشغيل وزرار إيقاف.
 *
 * اللاعب نفسه بيفضل جوه العملية (AppAudioManager أو مشغّل المصحف)، والخدمة
 * بتحافظ على العملية حيّة وبتمسك WakeLock و WifiLock، وأزرار الإشعار
 * بتنادي على اللاعب الشغّال حاليًا.
 */
class PlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "tarteeli_playback_v1"
        const val NOTIF_ID = 2201

        private const val ACTION_UPDATE = "com.example.action.PB_UPDATE"
        private const val ACTION_TOGGLE = "com.example.action.PB_TOGGLE"
        private const val ACTION_STOP = "com.example.action.PB_STOP"
        private const val ACTION_DISMISS = "com.example.action.PB_DISMISS"

        private const val EXTRA_TITLE = "pb_title"
        private const val EXTRA_SUBTITLE = "pb_subtitle"
        private const val EXTRA_PLAYING = "pb_playing"

        /** اللاعب الشغّال حاليًا: بيتسجّل من اللي بادئ التشغيل */
        @Volatile
        var onToggle: (() -> Unit)? = null

        @Volatile
        var onStop: (() -> Unit)? = null

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        private var lastTitle: String = ""

        @Volatile
        private var lastSubtitle: String = ""

        @Volatile
        private var lastPlaying: Boolean = true

        /** يبدأ الخدمة أو بيحدّث الإشعار لو شغّالة */
        fun start(
            context: Context,
            title: String,
            subtitle: String,
            playing: Boolean,
            toggle: (() -> Unit)? = null,
            stop: (() -> Unit)? = null
        ) {
            if (toggle != null) onToggle = toggle
            if (stop != null) onStop = stop
            lastTitle = title
            lastSubtitle = subtitle
            lastPlaying = playing
            val i = Intent(context, PlaybackService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_PLAYING, playing)
            }
            try {
                ContextCompat.startForegroundService(context, i)
            } catch (e: Exception) {
                // أندرويد ١٢+ بيرفض تشغيل خدمة مقدمة من الخلفية في حالات نادرة
                e.printStackTrace()
            }
        }

        /** تحديث الإشعار من غير ما نغيّر اللاعب المسجّل */
        fun update(context: Context, title: String, subtitle: String, playing: Boolean) {
            lastTitle = title
            lastSubtitle = subtitle
            lastPlaying = playing
            val i = Intent(context, PlaybackService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_PLAYING, playing)
            }
            try {
                ContextCompat.startForegroundService(context, i)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        /** إغلاق الخدمة من غير ما ننادي على اللاعب (اللاعب اتوقف خلاص) */
        fun stop(context: Context) {
            onToggle = null
            onStop = null
            try {
                context.startService(
                    Intent(context, PlaybackService::class.java).setAction(ACTION_DISMISS)
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_DISMISS -> {
                releaseLocks()
                isRunning = false
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE -> {
                try {
                    onToggle?.invoke()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                lastPlaying = !lastPlaying
            }
            ACTION_STOP -> {
                try {
                    onStop?.invoke()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                releaseLocks()
                isRunning = false
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                intent?.getStringExtra(EXTRA_TITLE)?.let { lastTitle = it }
                intent?.getStringExtra(EXTRA_SUBTITLE)?.let { lastSubtitle = it }
                if (intent?.hasExtra(EXTRA_PLAYING) == true) {
                    lastPlaying = intent.getBooleanExtra(EXTRA_PLAYING, true)
                }
            }
        }

        ensureChannel()
        acquireLocks()
        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ServiceCompat.startForeground(
                    this, NOTIF_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
            isRunning = true
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseLocks()
        isRunning = false
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "تشغيل الصوت في الخلفية",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "إشعار بيخلّي التلاوة والإذاعة شغّالة لما تخرج من التطبيق"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val toggleIntent = PendingIntent.getService(
            this, 1,
            Intent(this, PlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, PlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val contentPi = if (launch != null) {
            PendingIntent.getActivity(
                this, 3, launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else null

        val title = lastTitle.ifBlank { "تطبيق تَراتيل" }
        val subtitle = lastSubtitle.ifBlank { "تشغيل الصوت" }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentPi)
            .addAction(0, if (lastPlaying) "إيقاف مؤقت" else "تشغيل", toggleIntent)
            .addAction(0, "إيقاف", stopIntent)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(lastPlaying)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun acquireLocks() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tarteeli:playback")?.apply {
                    setReferenceCounted(false)
                    acquire(60 * 60 * 1000L)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                val mode = WifiManager.WIFI_MODE_FULL_HIGH_PERF
                wifiLock = wm?.createWifiLock(mode, "tarteeli:playback")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun releaseLocks() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
        try {
            wifiLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wifiLock = null
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
