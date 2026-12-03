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

/**
 * يشغّل الأذان كاملاً في المقدمة عند دخول وقت الصلاة.
 * صوت الإشعار نفسه يحمل الأذان أيضاً، وهذه الخدمة احتياط إضافي للأجهزة
 * التي تقصّ صوت الإشعار الطويل.
 */
class AdhanPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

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
        AdhanNotificationScheduler.ensureChannels(this)
        val notifChannel = if (iqama) AdhanNotificationScheduler.CHANNEL_IQAMA_SILENT else NotificationPrefs.voiceChannel(this)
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

        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                if (iqama) {
                    // صوت الإقامة: ملف اختاره المستخدم من جهازه، وإلا التسجيل المدمج، وإلا صوت الأذان
                    val customPath = NotificationPrefs.iqamaCustomPath(this@AdhanPlayerService)
                    val customFile = if (customPath != null) java.io.File(customPath) else null
                    if (customFile != null && customFile.exists() && customFile.length() > 1000) {
                        setDataSource(customFile.absolutePath)
                        IqamaDiag.record(this@AdhanPlayerService, "clip", "custom ${customFile.name} ${customFile.length() / 1024}KB")
                    } else {
                        val iqamaRes = this@AdhanPlayerService.resources.getIdentifier("iqama_makkah", "raw", this@AdhanPlayerService.packageName)
                        val resId = if (iqamaRes != 0) iqamaRes else NotificationPrefs.voiceRaw(this@AdhanPlayerService)
                        setDataSource(this@AdhanPlayerService, android.net.Uri.parse("android.resource://$packageName/$resId"))
                        IqamaDiag.record(this@AdhanPlayerService, "clip", if (iqamaRes != 0) "built-in" else "adhan fallback")
                    }
                } else {
                val selectedVoice = NotificationPrefs.voice(this@AdhanPlayerService)
                val custom = NotificationPrefs.customVoice(this@AdhanPlayerService, selectedVoice)
                if (custom != null) {
                    setDataSource(custom.path)
                } else {
                    setDataSource(
                        this@AdhanPlayerService,
                        android.net.Uri.parse("android.resource://$packageName/${NotificationPrefs.voiceRaw(this@AdhanPlayerService)}")
                    )
                }
                }
                isLooping = false
                setOnCompletionListener {
                    try { it.release() } catch (_: Exception) {}
                    mediaPlayer = null
                    stopSelf()
                }
                setOnErrorListener { mp, _, _ ->
                    try { mp.release() } catch (_: Exception) {}
                    mediaPlayer = null
                    stopSelf()
                    true
                }
                prepare()
                start()
                if (iqama) IqamaDiag.record(this@AdhanPlayerService, "player", "playing")
            }
        } catch (e: Exception) {
            if (iqama) IqamaDiag.record(this, "player", "فشل التشغيل: ${e.javaClass.simpleName} ${e.message}")
            stopSelf()
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_ADHAN_PLAYER"
        const val NOTIF_ID = 9001
        const val EXTRA_IQAMA = "iqama"

        fun start(context: Context, iqama: Boolean = false): Boolean {
            return try {
                val intent = Intent(context, AdhanPlayerService::class.java).putExtra(EXTRA_IQAMA, iqama)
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
