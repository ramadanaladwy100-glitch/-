package com.example.data.ramadan

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R
import com.example.data.notifications.CrashLog
import com.example.data.notifications.FsDiag
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * يشغّل صوت مدفع الإفطار/السحور في المقدمة لحد ما يخلص.
 * صوت الإشعار ما ينفعش يشاور على ملف جوه التطبيق، فبنشغّله من الخدمة.
 */
class CannonPlayerService : Service() {

    @Volatile private var player: MediaPlayer? = null
    @Volatile private var iftar: Boolean = true
    @Volatile private var greetingPlayed: Boolean = false
    @Volatile private var preview: Boolean = false
    private var focusRequest: AudioFocusRequest? = null

    private val legacyFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS ||
            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            FsDiag.record(this, "cannon", "وقف لأن صوت تاني خد التركيز")
            stopPlayback()
        }
    }

    /** لو الأذان (أو أي حاجة تانية) خدت تركيز الصوت، المدفع/التهنئة بيقفوا فورًا — مفيش تراكب */
    private fun requestFocus() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= 26) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val r = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(true)
                    .setOnAudioFocusChangeListener(legacyFocusListener)
                    .build()
                focusRequest = r
                am.requestAudioFocus(r)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    legacyFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun releaseFocus() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= 26) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(legacyFocusListener)
            }
        } catch (_: Throwable) {
        }
        focusRequest = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            if (intent?.action == ACTION_STOP) {
                stopPlayback()
                return START_NOT_STICKY
            }
            RamadanReminders.ensureChannel(this)
            iftar = intent?.getBooleanExtra(EXTRA_IFTAR, true) ?: true
            preview = intent?.action == ACTION_PREVIEW
            if (preview) previewPlaying.value = true
            requestFocus()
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
                .setContentTitle(if (preview) "معاينة مدفع الإفطار" else "مدفع رمضان")
                .setContentText(if (preview) "بيتشغّل من الإعدادات — مش تنبيه" else "مدفع الإفطار")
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
            mp.setOnCompletionListener { if (!playGreetingIfNeeded()) afterLastClip() }
            mp.setOnErrorListener { _, _, _ -> stopPlayback(); true }
            mp.setOnPreparedListener { p ->
                try {
                    p.start()
                    FsDiag.record(this, "cannon", if (preview) "المدفع اشتغل (معاينة)" else "المدفع اشتغل")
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

    /**
     * بعد مدفع الإفطار بس: تهنئة «صومًا مقبولًا وإفطارًا شهيًّا»، لو المستخدم سايبها شغالة.
     * المدفع والفجر مالهمش تهنئة.
     */
    private fun playGreetingIfNeeded(): Boolean {
        if (!iftar || greetingPlayed) return false
        if (!RamadanPrefs.greetingOn(this)) {
            FsDiag.record(this, "greeting", "متوقفة من الإعدادات")
            return false
        }
        greetingPlayed = true
        return try {
            val next = MediaPlayer()
            next.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            next.setVolume(1f, 1f)
            next.setDataSource(this, android.net.Uri.parse("android.resource://$packageName/${R.raw.ramadan_greeting}"))
            next.isLooping = false
            next.setOnCompletionListener { afterLastClip() }
            next.setOnErrorListener { _, _, _ -> stopPlayback(); true }
            next.setOnPreparedListener { p ->
                try {
                    p.start()
                    FsDiag.record(this, "greeting", "التهنئة اشتغلت بعد المدفع")
                } catch (e: Exception) {
                    FsDiag.record(this, "greeting", "فشل التشغيل: ${e.javaClass.simpleName}")
                    stopPlayback()
                }
            }
            val old = player
            player = next
            try {
                old?.reset()
                old?.release()
            } catch (_: Exception) {
            }
            next.prepareAsync()
            true
        } catch (t: Throwable) {
            FsDiag.record(this, "greeting", "خطأ: ${t.javaClass.simpleName}")
            false
        }
    }

    /** بعد آخر كليب في التسلسل: في المعاينة بنكمّل بالأذان، وفي الحقيقي بنقفل */
    private fun afterLastClip() {
        if (preview) {
            startMaghribAdhan()
            stopSelfOnly()
        } else {
            stopPlayback()
        }
    }

    /** المعاينة بتكمل بأذان المغرب بنفس مسار وملف وصوت الأذان الحقيقي */
    private fun startMaghribAdhan() {
        try {
            val idx = com.example.data.notifications.AdhanNotificationScheduler.maghribIndex()
            FsDiag.record(this, "cannon", "المعاينة كمّلت بأذان المغرب (idx=$idx)")
            com.example.data.notifications.AdhanPlayerService.start(this, idx, iqama = false, trial = false)
        } catch (t: Throwable) {
            FsDiag.record(this, "cannon", "فشل تشغيل الأذان في المعاينة: ${t.javaClass.simpleName}")
        }
    }

    /** نقفل خدمة المدفع من غير ما نلمس الأذان اللي بدأ */
    private fun stopSelfOnly() {
        previewPlaying.value = false
        preview = false
        val mp = player
        player = null
        if (mp != null) {
            try {
                mp.reset()
                mp.release()
            } catch (_: Exception) {
            }
        }
        releaseFocus()
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        try { stopSelf() } catch (_: Exception) {}
    }

    private fun stopPlayback() {
        previewPlaying.value = false
        preview = false
        releaseFocus()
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
        previewPlaying.value = false
        preview = false
        releaseFocus()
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
        const val ACTION_PREVIEW = "com.example.action.CANNON_PREVIEW"
        const val EXTRA_IFTAR = "iftar"
        private const val NOTIF_ID = 8120

        /** بيتغيّر لما المعاينة تشتغل أو تقف، عشان زرار الإيقاف يظهر في الشاشة */
        val previewPlaying = MutableStateFlow(false)

        /** معاينة صوت المدفع: نفس خدمة التشغيل بتاعة المدفع المجدول، من غير أي منبّه أو تغيير إعداد */
        fun preview(context: Context): Boolean = try {
            val i = Intent(context, CannonPlayerService::class.java)
                .setAction(ACTION_PREVIEW)
                .putExtra(EXTRA_IFTAR, true)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            true
        } catch (t: Throwable) {
            FsDiag.record(context, "cannon", "فشل تشغيل المعاينة: ${t.javaClass.simpleName}")
            false
        }

        /** بيوقف كل حاجة المعاينة شغّلتها: المدفع والتهنئة والأذان */
        fun stop(context: Context) {
            try {
                context.startService(
                    Intent(context, CannonPlayerService::class.java).setAction(ACTION_STOP)
                )
            } catch (_: Throwable) {
            }
            try {
                context.startService(
                    Intent(context, com.example.data.notifications.AdhanPlayerService::class.java)
                        .setAction(com.example.data.notifications.AdhanPlayerService.ACTION_STOP)
                )
            } catch (_: Throwable) {
            }
            previewPlaying.value = false
        }

        fun start(context: Context, iftar: Boolean = true): Boolean = try {
            val i = Intent(context, CannonPlayerService::class.java).putExtra(EXTRA_IFTAR, iftar)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            true
        } catch (t: Throwable) {
            FsDiag.record(context, "cannon", "فشل تشغيل الخدمة: ${t.javaClass.simpleName}")
            false
        }
    }
}
