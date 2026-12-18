package com.example.data.ramadan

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
import com.example.data.notifications.CrashLog
import com.example.data.notifications.FsDiag

/**
 * يشغّل صوت مدفع الإفطار/السحور في المقدمة لحد ما يخلص.
 * صوت الإشعار ما ينفعش يشاور على ملف جوه التطبيق، فبنشغّله من الخدمة.
 */
class CannonPlayerService : Service() {

    @Volatile private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            if (intent?.action == ACTION_STOP) {
                stopPlayback()
                return START_NOT_STICKY
            }
            RamadanReminders.ensureChannel(this)
            val stopIntent = PendingIntent.getService(
                this, 0,
                Intent(this, CannonPlayerService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val launch = packageManager.getLaunchIntentForPackage(packageName)
                ?: Intent(this, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val contentPi = PendingIntent.getActivity(
                this, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification: Notification = NotificationCompat.Builder(this, RamadanReminders.CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("مدفع رمضان")
                .setContentText("مدفع الإفطار")
                .setContentIntent(contentPi)
                .addAction(0, "إيقاف", stopIntent)
                .setSilent(true)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    ServiceCompat.startForeground(
                        this, NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIF_ID, notification)
                }
            } catch (_: Exception) {
                // حتى لو النظام رفض المقدمة، بنكمل بالتشغيل
            }
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setVolume(1f, 1f)
            mp.setDataSource(this, android.net.Uri.parse("android.resource://$packageName/${R.raw.iftar_cannon}"))
            mp.isLooping = false
            mp.setOnCompletionListener { stopPlayback() }
            mp.setOnErrorListener { _, _, _ -> stopPlayback(); true }
            mp.setOnPreparedListener { p ->
                try {
                    p.start()
                    FsDiag.record(this, "cannon", "المدفع اشتغل")
                } catch (e: Exception) {
                    FsDiag.record(this, "cannon", "فشل التشغيل: ${e.javaClass.simpleName}")
                    stopPlayback()
                }
            }
            player = mp
            mp.prepareAsync()
            START_NOT_STICKY
        } catch (t: Throwable) {
            CrashLog.record(this, "service/cannon", t)
            FsDiag.record(this, "cannon", "خطأ: ${t.javaClass.simpleName}")
            stopSelf()
            START_NOT_STICKY
        }
    }

    private fun stopPlayback() {
        val mp = player
        player = null
        if (mp != null) {
            try {
                mp.reset()
                mp.release()
            } catch (_: Exception) {
            }
        }
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        try { stopSelf() } catch (_: Exception) {}
    }

    override fun onDestroy() {
        player?.let {
            try {
                it.reset()
                it.release()
            } catch (_: Exception) {
            }
        }
        player = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.action.CANNON_STOP"
        private const val NOTIF_ID = 8120

        fun start(context: Context): Boolean = try {
            val i = Intent(context, CannonPlayerService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            true
        } catch (t: Throwable) {
            FsDiag.record(context, "cannon", "فشل تشغيل الخدمة: ${t.javaClass.simpleName}")
            false
        }
    }
}
