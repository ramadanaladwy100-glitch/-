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
 * يشغّل التسجيل المختار للصلاة على النبي (ملف من الموبايل أو محمّل من الإنترنت)
 * في المقدمة حتى يكتمل، لأن صوت الإشعار لا يمكن أن يشير إلى ملف داخل التطبيق.
 */
class SalawatPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var boosted = false
    @Volatile private var stopped = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            handleStart(intent)
        } catch (t: Throwable) {
            CrashLog.record(this, "service/salawat", t)
            try { stopSelf() } catch (_: Throwable) {}
            START_NOT_STICKY
        }
    }

    private fun handleStart(intent: Intent?): Int {
        if (intent?.action == ACTION_STOP) {
            stopped = true
            stopSelf()
            return START_NOT_STICKY
        }
        stopped = false
        val path = intent?.getStringExtra(EXTRA_PATH)
        val res = intent?.getIntExtra(EXTRA_RES, 0) ?: 0
        if (path == null && res == 0) { stopSelf(); return START_NOT_STICKY }
        val phrase = intent?.getStringExtra(EXTRA_PHRASE) ?: "الصلاة على النبي ﷺ"

        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, SalawatPlayerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val launch = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, com.example.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val contentPi = PendingIntent.getActivity(
            this, 0, launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        SalawatScheduler.ensureChannels(this)
        val notification: Notification = NotificationCompat.Builder(this, SalawatScheduler.CH_FG)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(phrase)
            .setContentText("اللهم صلِّ وسلم على نبينا محمد ﷺ")
            .setContentIntent(contentPi)
            .addAction(0, "إيقاف", stopIntent)
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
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
            SalawatDiag.record(this, "fg", "تمام")
        } catch (e: Exception) {
            SalawatDiag.record(this, "fg", "فشل: ${e.javaClass.simpleName} ${e.message?.take(80)}")
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            mediaPlayer?.release()
            // نفس إصلاح الأذان: ميديا بمستوى كامل بدل ستريم المنبه
            MediaFocus.acquire(this, AudioAttributes.CONTENT_TYPE_SPEECH)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setVolume(1f, 1f)
                if (path != null) setDataSource(path) else {
                    val afd = resources.openRawResourceFd(res)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                }
                isLooping = false
                setOnCompletionListener {
                    try { it.release() } catch (_: Exception) {}
                    mediaPlayer = null
                    MediaFocus.abandon(this@SalawatPlayerService)
                    releaseBoost()
                    stopSelf()
                }
                setOnErrorListener { mp, what, extra ->
                    SalawatDiag.record(this@SalawatPlayerService, "player", "خطأ في المشغّل $what/$extra")
                    try { mp.release() } catch (_: Exception) {}
                    mediaPlayer = null
                    MediaFocus.abandon(this@SalawatPlayerService)
                    releaseBoost()
                    stopSelf()
                    true
                }
                setOnPreparedListener { p ->
                    if (stopped) {
                        try { p.release() } catch (_: Exception) {}
                    } else {
                        try {
                            LoudPlayback.attach(this@SalawatPlayerService, p)
                            boosted = true
                            p.start()
                            SalawatDiag.record(this@SalawatPlayerService, "player", "بدأ التشغيل (${p.duration / 1000.0} ثانية)")
                        } catch (e: Exception) {
                            SalawatDiag.record(this@SalawatPlayerService, "player", "فشل: ${e.javaClass.simpleName} ${e.message?.take(80)}")
                            MediaFocus.abandon(this@SalawatPlayerService)
                            releaseBoost()
                            stopSelf()
                        }
                    }
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            SalawatDiag.record(this, "player", "فشل: ${e.javaClass.simpleName} ${e.message?.take(80)}")
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun releaseBoost() {
        if (!boosted) return
        boosted = false
        try { LoudPlayback.detach() } catch (_: Throwable) {}
    }

    override fun onDestroy() {
        stopped = true
        releaseBoost()
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        MediaFocus.abandon(this)
        super.onDestroy()
    }

    companion object {
        private const val NOTIF_ID = 7301
        const val ACTION_STOP = "com.example.action.SALAWAT_STOP"
        const val EXTRA_PATH = "path"
        const val EXTRA_RES = "res"
        const val EXTRA_PHRASE = "phrase"

        fun start(context: Context, phrase: String, path: String? = null, res: Int = 0): Boolean {
            val intent = Intent(context, SalawatPlayerService::class.java).apply {
                if (path != null) putExtra(EXTRA_PATH, path)
                putExtra(EXTRA_RES, res)
                putExtra(EXTRA_PHRASE, phrase)
            }
            return try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
