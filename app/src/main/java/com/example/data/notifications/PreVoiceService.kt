package com.example.data.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R
import java.io.File

/**
 * يشغّل تنبيه ما قبل الصلاة ("صلاة X بعد قليل" أو نغمة النظام أو ملفاً مخصصاً)
 * في خدمة مقدمة مع WakeLock، ورفع/إعادة مؤقت لمستوى الصوت عبر [VolumeBoostManager]،
 * ومطابقة AudioFocus للقناة النشطة دون تداخل مع الأذان.
 */
class PreVoiceService : Service() {
    private var mp: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile private var stopped = false
    @Volatile private var volumeBoostToken: Long = 0L
    @Volatile private var activeKey: String? = null
    @Volatile private var activeStartedAtMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        runCatching { VolumeBoostManager.restorePendingIfAny(this) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            handleStart(intent)
        } catch (t: Throwable) {
            CrashLog.record(this, "service/prevoice", t)
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "استثناء في تنبيه قبل الصلاة: ${t.javaClass.simpleName}")
            stopPlayback()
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

    private fun restoreVolumeBoost() {
        val tok = volumeBoostToken
        volumeBoostToken = 0L
        if (tok != 0L) {
            runCatching { VolumeBoostManager.restore(this, tok) }
        }
    }

    private fun stopPlayback() {
        stopped = true
        activeKey = null
        restoreVolumeBoost()
        MediaFocus.abandon(this)
        try { mp?.let { if (it.isPlaying) it.stop(); it.release() } } catch (_: Exception) {}
        mp = null
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        releaseWakeLock()
        runCatching { stopSelf() }
    }

    private fun handleStart(intent: Intent?): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            return START_NOT_STICKY
        }
        val res = intent?.getIntExtra(EXTRA_RES, 0) ?: 0
        val customPath = intent?.getStringExtra(EXTRA_CUSTOM_PATH)
        val useSystemTone = intent?.getBooleanExtra(EXTRA_USE_SYSTEM_TONE, false) == true
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "الصلاة بعد قليل"
        val dedupKey = "$title|${customPath ?: res}|$useSystemTone"
        val now = System.currentTimeMillis()
        if (!stopped && mp != null && activeKey == dedupKey && now - activeStartedAtMs < 60_000L) {
            AdhanEventLog.record(this, AdhanEventLog.STAGE_DEDUP_SKIPPED, "pre_prayer", "تم تجاهل طلب مكرر لتنبيه $title")
            return START_NOT_STICKY
        }

        if (res == 0 && customPath.isNullOrBlank() && !useSystemTone) {
            stopSelf()
            return START_NOT_STICKY
        }

        stopped = false
        activeKey = dedupKey
        activeStartedAtMs = now
        acquireWakeLock()

        val n: Notification = NotificationCompat.Builder(this, fgsChannel())
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ServiceCompat.startForeground(this, NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIF_ID, n)
            }
        } catch (e: Exception) {
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "فشل startForeground لتنبيه قبل الصلاة: ${e.javaClass.simpleName}")
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            restoreVolumeBoost()
            try { mp?.release() } catch (_: Exception) {}
            val p = MediaPlayer()
            mp = p

            val customFile = customPath?.let { File(it) }?.takeIf { it.isFile && it.length() > 1000 }
            when {
                customFile != null -> p.setDataSource(customFile.absolutePath)
                useSystemTone -> p.setDataSource(
                    this,
                    Settings.System.DEFAULT_NOTIFICATION_URI ?: Settings.System.DEFAULT_ALARM_ALERT_URI
                )
                res != 0 -> resources.openRawResourceFd(res)?.use { afd ->
                    p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } ?: run {
                    stopPlayback()
                    return START_NOT_STICKY
                }
                else -> p.setDataSource(this, Settings.System.DEFAULT_NOTIFICATION_URI)
            }

            val useAlarm = NotificationPrefs.useAlarmStream(this)
            val usage = if (useAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
            MediaFocus.acquire(
                context = this,
                contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
                useAlarmStream = useAlarm,
                duckOnly = true
            )
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val vol = NotificationPrefs.prePrayerVolume(this)
            p.setOnCompletionListener {
                AdhanEventLog.record(this, AdhanEventLog.STAGE_AUDIO_COMPLETED, "pre_prayer", "انتهى تنبيه $title بنجاح")
                stopPlayback()
            }
            p.setOnErrorListener { _, what, extra ->
                AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "خطأ صوت تنبيه قبل الصلاة ($what/$extra)")
                stopPlayback()
                true
            }
            p.setOnPreparedListener { ready ->
                if (stopped) {
                    try { ready.release() } catch (_: Exception) {}
                    restoreVolumeBoost()
                    releaseWakeLock()
                } else {
                    try {
                        val boostRes = VolumeBoostManager.boostFor(this@PreVoiceService, useAlarm, vol)
                        volumeBoostToken = boostRes.token
                        val effectiveVol = if (boostRes.applied) 1f else vol.coerceIn(0f, 1f)
                        ready.setVolume(effectiveVol, effectiveVol)
                        ready.start()
                        val boostNote = if (boostRes.applied) " • رُفع مؤقتاً ${boostRes.previousPct}%→${boostRes.activePct}%" else ""
                        val warnNote = boostRes.warning?.let { " ⚠ $it" } ?: ""
                        AdhanEventLog.record(
                            this,
                            AdhanEventLog.STAGE_AUDIO_STARTED,
                            "pre_prayer",
                            "بدأ تنبيه $title • ${boostRes.streamName} (${boostRes.activePct}%)$boostNote$warnNote"
                        )
                    } catch (e: Exception) {
                        AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "فشل بدء صوت قبل الصلاة: ${e.javaClass.simpleName}")
                        stopPlayback()
                    }
                }
            }
            p.prepareAsync()
        } catch (e: Exception) {
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, "pre_prayer", "فشل تحضير صوت قبل الصلاة: ${e.javaClass.simpleName}")
            stopPlayback()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopped = true
        restoreVolumeBoost()
        try { mp?.release() } catch (_: Exception) {}
        mp = null
        MediaFocus.abandon(this)
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        private const val NOTIF_ID = 7302
        const val ACTION_STOP = "com.example.action.STOP_PRE_VOICE"
        const val EXTRA_RES = "res"
        const val EXTRA_TITLE = "title"
        const val EXTRA_CUSTOM_PATH = "custom_path"
        const val EXTRA_USE_SYSTEM_TONE = "use_system_tone"

        fun start(
            context: Context,
            res: Int = 0,
            title: String? = null,
            customPath: String? = null,
            useSystemTone: Boolean = false
        ): Boolean = try {
            val i = Intent(context, PreVoiceService::class.java)
                .putExtra(EXTRA_RES, res)
                .putExtra(EXTRA_USE_SYSTEM_TONE, useSystemTone)
            if (title != null) i.putExtra(EXTRA_TITLE, title)
            if (!customPath.isNullOrBlank()) i.putExtra(EXTRA_CUSTOM_PATH, customPath)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            true
        } catch (_: Exception) { false }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, PreVoiceService::class.java))
            }
        }
    }
}
