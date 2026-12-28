package com.example.data.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R

/**
 * يشغّل تسجيل "صلاة X بعد قليل" في خدمة مقدمة مع WakeLock وقناة مضمونة
 * واحترام قناة المنبه (STREAM_ALARM) حتى لا يتأخر أو يُكتم عند قفل الشاشة.
 */
class PreVoiceService : Service() {
    private var mp: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile private var stopped = false
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            handleStart(intent)
        } catch (t: Throwable) {
            CrashLog.record(this, "service/prevoice", t)
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "استثناء في تنبيه قبل الصلاة: ${t.javaClass.simpleName}")
            releaseWakeLock()
            try { stopSelf() } catch (_: Throwable) {}
            START_NOT_STICKY
        }
    }

    private fun fgsChannel(): String {
        if (Build.VERSION.SDK_INT < 26) return AdhanPlayerService.FGS_CHANNEL
        val nm = getSystemService(NotificationManager::class.java)
        for (id in listOf(AdhanPlayerService.FGS_CHANNEL, AdhanPlayerService.FGS_CHANNEL + "_b", AdhanPlayerService.FGS_CHANNEL + "_c")) {
            val existing = nm.getNotificationChannel(id)
            if (existing == null) {
                nm.createNotificationChannel(
                    NotificationChannel(id, "تشغيل الأذان في الخلفية", NotificationManager.IMPORTANCE_LOW).apply {
                        description = "إشعار ثابت بيخلي الأذان وتنبيهات الصلاة تشتغل والتطبيق مقفول"
                        setSound(null, null)
                        enableVibration(false)
                    }
                )
                return id
            }
            if (existing.importance != NotificationManager.IMPORTANCE_NONE) return id
        }
        return AdhanPlayerService.FGS_CHANNEL
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tarteeli:prevoice")?.apply {
                    setReferenceCounted(false)
                    acquire(60_000L)
                }
            }
        } catch (_: Throwable) {}
    }

    private fun releaseWakeLock() {
        try { wakeLock?.let { if (it.isHeld) it.release() } } catch (_: Throwable) {}
        wakeLock = null
    }

    private fun handleStart(intent: Intent?): Int {
        stopped = false
        val res = intent?.getIntExtra(EXTRA_RES, 0) ?: 0
        if (res == 0) { stopSelf(); return START_NOT_STICKY }
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "الصلاة بعد قليل"
        acquireWakeLock()

        val n: Notification = NotificationCompat.Builder(this, fgsChannel())
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) ServiceCompat.startForeground(this, NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(NOTIF_ID, n)
        } catch (e: Exception) {
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "فشل startForeground لتنبيه قبل الصلاة: ${e.javaClass.simpleName}")
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            mp?.release()
            val p = MediaPlayer()
            mp = p
            resources.openRawResourceFd(res)?.use { afd ->
                p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } ?: run { releaseWakeLock(); stopSelf(); return START_NOT_STICKY }

            val useAlarm = NotificationPrefs.useAlarmStream(this)
            val usage = if (useAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val stream = if (useAlarm) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC
            val volPct = am?.let { (it.getStreamVolume(stream) * 100 / it.getStreamMaxVolume(stream).coerceAtLeast(1)).coerceIn(0, 100) } ?: 100

            MediaFocus.acquire(this, AudioAttributes.CONTENT_TYPE_SPEECH)
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val vol = NotificationPrefs.adhanVolume(this)
            p.setVolume(vol, vol)
            p.setOnCompletionListener {
                AdhanEventLog.record(this, AdhanEventLog.STAGE_AUDIO_COMPLETED, "pre_prayer", "انتهى تنبيه $title بنجاح")
                try { it.release() } catch (_: Exception) {}
                mp = null
                MediaFocus.abandon(this)
                releaseWakeLock()
                stopSelf()
            }
            p.setOnErrorListener { m, what, extra ->
                AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "خطأ صوت تنبيه قبل الصلاة ($what/$extra)")
                try { m.release() } catch (_: Exception) {}
                mp = null
                MediaFocus.abandon(this)
                releaseWakeLock()
                stopSelf()
                true
            }
            p.setOnPreparedListener { ready ->
                if (stopped) {
                    try { ready.release() } catch (_: Exception) {}
                    releaseWakeLock()
                } else {
                    try {
                        ready.start()
                        AdhanEventLog.record(
                            this,
                            AdhanEventLog.STAGE_AUDIO_STARTED,
                            "pre_prayer",
                            "بدأ تنبيه $title • " + (if (useAlarm) "قناة المنبه ($volPct%)" else "قناة الوسائط ($volPct%)")
                        )
                    } catch (e: Exception) {
                        AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "فشل بدء صوت قبل الصلاة: ${e.javaClass.simpleName}")
                        MediaFocus.abandon(this)
                        releaseWakeLock()
                        stopSelf()
                    }
                }
            }
            p.prepareAsync()
        } catch (e: Exception) {
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "فشل تحضير صوت قبل الصلاة: ${e.javaClass.simpleName}")
            MediaFocus.abandon(this)
            releaseWakeLock()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopped = true
        try { mp?.release() } catch (_: Exception) {}
        mp = null
        MediaFocus.abandon(this)
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        private const val NOTIF_ID = 7302
        const val EXTRA_RES = "res"
        const val EXTRA_TITLE = "title"
        fun start(context: Context, res: Int, title: String? = null): Boolean = try {
            val i = Intent(context, PreVoiceService::class.java).putExtra(EXTRA_RES, res)
            if (title != null) i.putExtra(EXTRA_TITLE, title)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            true
        } catch (_: Exception) { false }
    }
}
