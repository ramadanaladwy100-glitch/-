package com.example.data.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R
import java.util.concurrent.Executors

/**
 * يشغّل الأذان كاملاً في المقدمة عند دخول وقت الصلاة.
 * صوت الإشعار نفسه يحمل الأذان أيضاً، وهذه الخدمة احتياط إضافي للأجهزة
 * التي تقصّ صوت الإشعار الطويل.
 *
 * كل شغل المشغل بقى على ثريد خلفي: prepare() المتزامن كان بيتنفذ على المين ثريد
 * فيجمّد واجهة التطبيق كلها (الضغط على "صل الآن" كان بيتعلق).
 */
class AdhanPlayerService : Service() {

    @Volatile private var mediaPlayer: MediaPlayer? = null
    @Volatile private var stopped = false
    @Volatile private var prayerIndex: Int = -1
    private val worker = Executors.newSingleThreadExecutor()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            return START_NOT_STICKY
        }
        stopped = false

        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, AdhanPlayerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val contentPi = PendingIntent.getActivity(
            this, 0, launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val iqama = intent?.getBooleanExtra(EXTRA_IQAMA, false) == true
        prayerIndex = intent?.getIntExtra(EXTRA_PRAYER_INDEX, -1) ?: -1
        AdhanNotificationScheduler.ensureChannels(this)
        val notifChannel = if (iqama) AdhanNotificationScheduler.CHANNEL_IQAMA_SILENT else NotificationPrefs.voiceChannelFor(this, prayerIndex)
        val notification: Notification = NotificationCompat.Builder(this, notifChannel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (iqama) "الإقامة" else "الأذان")
            .setContentText(if (iqama) "حيّ على الصلاة، حيّ على الفلاح" else "حان الآن وقت الصلاة")
            .setContentIntent(contentPi)
            .addAction(0, "إيقاف الأذان", stopIntent)
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ServiceCompat.startForeground(
                    this, NOTIF_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (e: Exception) {
            // لو تعذر تشغيل الخدمة يبقى صوت الإشعار هو الأساس
            if (iqama) IqamaDiag.record(this, "fg", "فشل startForeground: ${e.javaClass.simpleName} ${e.message}")
            stopSelf()
            return START_NOT_STICKY
        }
        if (iqama) IqamaDiag.record(this, "fg", "ok")

        // مفيش أي شغل للمشغل على المين ثريد
        try {
            worker.execute { prepareAndPlay(iqama) }
        } catch (e: Exception) {
            if (iqama) IqamaDiag.record(this, "player", "فشل الطابور: ${e.javaClass.simpleName}")
            stopPlayback()
        }

        return START_NOT_STICKY
    }

    private fun prepareAndPlay(iqama: Boolean) {
        try {
            if (stopped) return
            releasePlayer()
            // صوت الأذان على ستريم الميديا بمستوى كامل (كان USAGE_ALARM فكان بيطلع واطي)
            MediaFocus.acquire(this, AudioAttributes.CONTENT_TYPE_MUSIC)
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setVolume(1f, 1f)
            if (iqama) {
                // صوت الإقامة: ملف اختاره المستخدم من جهازه، وإلا التسجيل المدمج، وإلا صوت الأذان
                val customPath = NotificationPrefs.iqamaCustomPath(this)
                val customFile = if (customPath != null) java.io.File(customPath) else null
                if (customFile != null && customFile.exists() && customFile.length() > 1000) {
                    mp.setDataSource(customFile.absolutePath)
                    IqamaDiag.record(this, "clip", "custom ${customFile.name} ${customFile.length() / 1024}KB")
                } else {
                    val iqamaRes = resources.getIdentifier("iqama_makkah", "raw", packageName)
                    val resId = if (iqamaRes != 0) iqamaRes else NotificationPrefs.voiceRaw(this)
                    mp.setDataSource(this, android.net.Uri.parse("android.resource://$packageName/$resId"))
                    IqamaDiag.record(this, "clip", if (iqamaRes != 0) "built-in" else "adhan fallback")
                }
            } else {
                val selectedVoice = NotificationPrefs.voiceFor(this, prayerIndex)
                val custom = NotificationPrefs.customVoice(this, selectedVoice)
                if (custom != null) {
                    mp.setDataSource(custom.path)
                } else {
                    mp.setDataSource(
                        this,
                        android.net.Uri.parse("android.resource://$packageName/${NotificationPrefs.rawForVoice(this, selectedVoice)}")
                    )
                }
            }
            mp.isLooping = false
            mp.setOnCompletionListener { stopPlayback() }
            mp.setOnErrorListener { _, _, _ -> stopPlayback(); true }
            mp.setOnPreparedListener { p ->
                if (stopped) {
                    try { p.release() } catch (_: Exception) {}
                } else {
                    try {
                        p.start()
                        if (iqama) IqamaDiag.record(this, "player", "playing")
                    } catch (e: Exception) {
                        if (iqama) IqamaDiag.record(this, "player", "فشل التشغيل: ${e.javaClass.simpleName} ${e.message}")
                        stopPlayback()
                    }
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (e: Exception) {
            if (iqama) IqamaDiag.record(this, "player", "فشل التشغيل: ${e.javaClass.simpleName} ${e.message}")
            stopPlayback()
        }
    }

    private fun releasePlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                mp.reset()
                mp.release()
            } catch (_: Exception) {
            }
        }
    }

    /** إيقاف فوري: مفيش أي استنى على المين ثريد */
    private fun stopPlayback() {
        stopped = true
        MediaFocus.abandon(this)
        // نبلّغ شاشة الأذان إن الأذان خلص عشان تقفل وتسيب الشاشة تنطفي
        try {
            sendBroadcast(Intent(ACTION_ADHAN_ENDED).setPackage(packageName))
        } catch (_: Exception) {
        }
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                worker.execute {
                    try {
                        if (mp.isPlaying) mp.stop()
                        mp.release()
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
                Thread {
                    try {
                        if (mp.isPlaying) mp.stop()
                        mp.release()
                    } catch (_: Exception) {
                    }
                }.start()
            }
        }
        try {
            stopSelf()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        stopped = true
        MediaFocus.abandon(this)
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            Thread {
                try {
                    if (mp.isPlaying) mp.stop()
                    mp.release()
                } catch (_: Exception) {
                }
            }.start()
        }
        try {
            worker.shutdown()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_ADHAN_PLAYER"
        const val ACTION_ADHAN_ENDED = "com.example.action.ADHAN_ENDED"
        const val NOTIF_ID = 9001
        const val EXTRA_IQAMA = "iqama"
        const val EXTRA_PRAYER_INDEX = "prayer_index"

        fun start(context: Context, iqama: Boolean = false, prayerIndex: Int = -1): Boolean {
            return try {
                val intent = Intent(context, AdhanPlayerService::class.java)
                    .putExtra(EXTRA_IQAMA, iqama)
                    .putExtra(EXTRA_PRAYER_INDEX, prayerIndex)
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
