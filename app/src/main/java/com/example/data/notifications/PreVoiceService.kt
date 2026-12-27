package com.example.data.notifications

import android.app.Notification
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

/** يشغّل تسجيل "صلاة X بعد قليل" في خدمة مقدمة حتى لا تقتل النظام العملية قبل انتهاء الصوت. */
class PreVoiceService : Service() {
    private var mp: MediaPlayer? = null
    @Volatile private var stopped = false
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            handleStart(intent)
        } catch (t: Throwable) {
            CrashLog.record(this, "service/prevoice", t)
            try { stopSelf() } catch (_: Throwable) {}
            START_NOT_STICKY
        }
    }

    private fun handleStart(intent: Intent?): Int {
        stopped = false
        val res = intent?.getIntExtra(EXTRA_RES, 0) ?: 0
        if (res == 0) { stopSelf(); return START_NOT_STICKY }
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "الصلاة بعد قليل"
        AdhanNotificationScheduler.ensureChannels(this)
        val n: Notification = NotificationCompat.Builder(this, AdhanNotificationScheduler.CHANNEL_PRE_VOICE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setSilent(true)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) ServiceCompat.startForeground(this, NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            else startForeground(NOTIF_ID, n)
        } catch (_: Exception) { stopSelf(); return START_NOT_STICKY }
        try {
            mp?.release()
            val p = MediaPlayer()
            mp = p
            resources.openRawResourceFd(res)?.use { afd ->
                p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } ?: run { stopSelf(); return START_NOT_STICKY }
            MediaFocus.acquire(this, AudioAttributes.CONTENT_TYPE_SPEECH)
            p.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
            )
            p.setVolume(1f, 1f)
            p.setOnCompletionListener { try { it.release() } catch (_: Exception) {}; mp = null; MediaFocus.abandon(this); stopSelf() }
            p.setOnErrorListener { m, _, _ -> try { m.release() } catch (_: Exception) {}; mp = null; MediaFocus.abandon(this); stopSelf(); true }
            p.setOnPreparedListener { ready ->
                if (stopped) {
                    try { ready.release() } catch (_: Exception) {}
                } else {
                    try { ready.start() } catch (_: Exception) { MediaFocus.abandon(this); stopSelf() }
                }
            }
            p.prepareAsync()
        } catch (_: Exception) { MediaFocus.abandon(this); stopSelf() }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopped = true
        try { mp?.release() } catch (_: Exception) {}
        mp = null
        MediaFocus.abandon(this)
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
