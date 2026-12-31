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
    @Volatile private var boosted = false
    @Volatile private var volumeBoostToken: Long = 0L
    @Volatile private var prayerIndex: Int = -1
    @Volatile private var trial: Boolean = false
    @Volatile private var currentKey: String = "adhan"
    @Volatile private var activePlaybackKey: String? = null
    @Volatile private var activeStartedAtMs: Long = 0L
    private var wakeLock: android.os.PowerManager.WakeLock? = null
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate() {
        super.onCreate()
        runCatching { VolumeBoostManager.restorePendingIfAny(this) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // أي استثناء جوه الخدمة بيقتل عملية التطبيق كلها (نافذة "التطبيق بيتوقف")،
        // فبنمسك كل حاجة هنا ونسجلها بدل ما التطبيق يقفل.
        return try {
            handleStart(intent)
        } catch (t: Throwable) {
            CrashLog.record(this, "service/adhan", t)
            try { broadcastFailed(t.javaClass.simpleName) } catch (_: Throwable) {}
            try { stopSelf() } catch (_: Throwable) {}
            START_NOT_STICKY
        }
    }

    private fun handleStart(intent: Intent?): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            return START_NOT_STICKY
        }
        val iqama = intent?.getBooleanExtra(EXTRA_IQAMA, false) == true
        val newTrial = intent?.getBooleanExtra(EXTRA_TRIAL, false) == true
        val newIdx = intent?.getIntExtra(EXTRA_PRAYER_INDEX, -1) ?: -1
        val eventKey = when {
            iqama -> "iqama"
            newTrial -> AdhanNotificationScheduler.KEY_TEST
            newIdx in 0..4 -> AlarmClock.adhanKey(newIdx)
            else -> "adhan_0"
        }

        // منع تشغيل نفس الأذان أو الإقامة مرتين خلال 120 ثانية — محمي بقفل يغلق نافذة السباق قبل تهيئة MediaPlayer
        val now = System.currentTimeMillis()
        val isDup = synchronized(startLock) {
            if (shouldIgnoreDuplicate(
                    incomingKey = eventKey,
                    nowMs = now,
                    lastKey = lastAcceptedEventKey,
                    lastAtMs = lastAcceptedAtMs,
                    activeInService = !stopped && (isPreparingOrPlaying || mediaPlayer != null)
                )
            ) {
                true
            } else {
                lastAcceptedEventKey = eventKey
                lastAcceptedAtMs = now
                activeEventKey = eventKey
                isPreparingOrPlaying = true
                false
            }
        }
        if (isDup) {
            AdhanEventLog.record(this, AdhanEventLog.STAGE_DEDUP_SKIPPED, eventKey, "تم تجاهل طلب تشغيل مكرر لنفس التنبيه")
            return START_NOT_STICKY
        }

        // إيقاف أي معاينة أو تنبيه قبل الصلاة أو مشغل أذان سابق حتى لا يتداخل صوتان في نفس الوقت
        runCatching { com.example.data.audio.AppAudioManager.current?.stop() }
        runCatching { PreVoiceService.stop(this) }
        cancelFallbackNotifications()

        // نأخذ WakeLock فورًا هنا قبل تحضير الصوت أو الإقلاع على الثريد الخلفي حتى لا ينام المعالج في Doze
        acquireWakeLock()

        stopped = false
        trial = newTrial
        prayerIndex = newIdx
        currentKey = eventKey
        activePlaybackKey = eventKey
        activeStartedAtMs = now

        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, AdhanPlayerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // getLaunchIntentForPackage ممكن ترجع null على لانشرات معينة، وساعتها PendingIntent
        // كان بيرمي NullPointerException جوه الخدمة وده كان بيقفل التطبيق كله
        val launch = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, com.example.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val contentPi = PendingIntent.getActivity(
            this, 0, launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, fgsChannel())
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (iqama) "الإقامة" else if (trial) "اختبار الأذان" else "الأذان")
            .setContentText(if (iqama) "حيّ على الصلاة، حيّ على الفلاح" else "حان الآن وقت الصلاة")
            .setContentIntent(contentPi)
            .addAction(0, "إيقاف الأذان", stopIntent)
            .setSilent(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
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
            FsDiag.record(this, "service", "اشتغلت (${if (iqama) "إقامة" else "أذان"})")
            if (iqama) IqamaDiag.record(this, "fg", "ok")
        } catch (e: Exception) {
            val msg = "${e.javaClass.simpleName}: ${(e.message ?: "").take(120)}"
            if (iqama) IqamaDiag.record(this, "fg", "فشل startForeground: $msg")
            FsDiag.record(this, "service", "فشلت: $msg")
            FsDiag.record(this, "service_err", msg)
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, eventKey, "فشل startForeground: $msg")
            synchronized(startLock) {
                isPlayingNow = false
                isPreparingOrPlaying = false
                if (activeEventKey == eventKey) activeEventKey = null
            }
            broadcastFailed(msg)
            playFallbackSound(iqama)
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        // مفيش أي شغل للمشغل على المين ثريد
        try {
            worker.execute { prepareAndPlay(iqama) }
        } catch (e: Exception) {
            if (iqama) IqamaDiag.record(this, "player", "فشل الطابور: ${e.javaClass.simpleName}")
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, eventKey, "فشل جدولة تشغيل الصوت: ${e.javaClass.simpleName}")
            stopPlayback()
        }

        return START_NOT_STICKY
    }


    /**
     * قناة إشعار الخدمة: قناة ثابتة، صامتة، ومضمونة الوجود.
     * السبب: النظام بيرمي Bad notification for startForeground لو الإشعار على قناة
     * مش موجودة أو مقفولة — وده اللي كان بيسيب الأذان من غير صوت.
     */
    internal fun fgsChannel(): String {
        if (Build.VERSION.SDK_INT < 26) return FGS_CHANNEL
        val nm = getSystemService(android.app.NotificationManager::class.java)
        for (id in listOf(FGS_CHANNEL, FGS_CHANNEL + "_b", FGS_CHANNEL + "_c")) {
            val existing = nm.getNotificationChannel(id)
            if (existing == null) {
                nm.createNotificationChannel(
                    android.app.NotificationChannel(id, "تشغيل الأذان في الخلفية", android.app.NotificationManager.IMPORTANCE_LOW).apply {
                        description = "إشعار ثابت بيخلي الأذان يشتغل والتطبيق مقفول"
                        setSound(null, null)
                        enableVibration(false)
                    }
                )
                return id
            }
            if (existing.importance != android.app.NotificationManager.IMPORTANCE_NONE) return id
        }
        return FGS_CHANNEL
    }

    /** لو الخدمة فشلت: إشعار بصوت المؤذن المختار — لا يعمل أبداً إذا كان هناك أذان شغال بالفعل. */
    private fun playFallbackSound(iqama: Boolean) {
        if (isPlayingNow) return
        try {
            AdhanNotificationScheduler.ensureChannels(this)
            val channel = if (iqama) AdhanNotificationScheduler.iqamaSoundChannel(this)
            else NotificationPrefs.voiceChannelFor(this, prayerIndex)
            val n = NotificationCompat.Builder(this, channel)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(if (iqama) "الإقامة" else "الأذان")
                .setContentText("حان الآن وقت الصلاة")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            androidx.core.app.NotificationManagerCompat.from(this).notify(NOTIF_ID + 1, n)
            FsDiag.record(this, "fallback", "إشعار بصوت على $channel")
        } catch (t: Throwable) {
            FsDiag.record(this, "fallback", "فشل: ${t.javaClass.simpleName}")
        }
    }

    private fun cancelFallbackNotifications() {
        runCatching {
            val nm = androidx.core.app.NotificationManagerCompat.from(this)
            nm.cancel(FALLBACK_NOTIF_ID_ACTIVITY)
            nm.cancel(NOTIF_ID + 1)
        }
    }

    private fun prepareAndPlay(iqama: Boolean) {
        try {
            if (stopped) return
            releasePlayer()
            val useAlarmStream = NotificationPrefs.useAlarmStream(this)
            val usage = if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
            val contentType = if (useAlarmStream) AudioAttributes.CONTENT_TYPE_SONIFICATION else AudioAttributes.CONTENT_TYPE_MUSIC

            MediaFocus.acquire(
                context = this,
                contentType = contentType,
                useAlarmStream = useAlarmStream,
                duckOnly = false
            )
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(contentType)
                    .build()
            )
            val volume = if (iqama) NotificationPrefs.iqamaVolume(this) else NotificationPrefs.adhanVolume(this)
            val clipLabel: String
            if (iqama) {
                val source = IqamaAudio.selected(this)
                if (source != null) {
                    val file = source.file
                    if (file != null) mp.setDataSource(file.absolutePath)
                    else mp.setDataSource(this, requireNotNull(source.uri(this)))
                    clipLabel = source.label
                    IqamaDiag.record(this, "clip", source.label)
                } else if (NotificationPrefs.iqamaFallbackToneEnabled(this)) {
                    val toneUri = android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI
                        ?: android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
                    mp.setDataSource(this, toneUri)
                    clipLabel = "نغمة تنبيه الإقامة الافتراضية"
                    IqamaDiag.record(this, "clip", clipLabel)
                } else {
                    mp.release()
                    IqamaDiag.record(this, "clip", "مفيش تسجيل إقامة مختار")
                    AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, currentKey, "لا يوجد تسجيل إقامة مختار")
                    stopPlayback()
                    return
                }
            } else {
                val selectedVoice = NotificationPrefs.voiceFor(this, prayerIndex)
                clipLabel = NotificationPrefs.voiceTitle(this, selectedVoice)
                FsDiag.record(this, "clip", "$selectedVoice idx=$prayerIndex trial=$trial")
                val custom = NotificationPrefs.customVoice(this, selectedVoice)
                if (custom != null) {
                    mp.setDataSource(custom.path)
                } else {
                    val resId = NotificationPrefs.rawForVoice(this, selectedVoice)
                    val safeResId = if (resId != 0) resId else R.raw.adhan_egypt
                    mp.setDataSource(
                        this,
                        android.net.Uri.parse("android.resource://$packageName/$safeResId")
                    )
                }
            }
            mp.isLooping = false
            mp.setOnCompletionListener {
                FsDiag.record(this, "completed", "اكتمل التشغيل بنجاح ($clipLabel)")
                AdhanEventLog.record(this, AdhanEventLog.STAGE_AUDIO_COMPLETED, currentKey, "انتهى تشغيل $clipLabel بنجاح")
                stopPlayback()
            }
            mp.setOnErrorListener { _, what, extra ->
                FsDiag.record(this, "player", "خطأ مشغل: what=$what extra=$extra")
                AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, currentKey, "خطأ في مشغل الصوت (what=$what, extra=$extra)")
                stopPlayback()
                true
            }
            mp.setOnPreparedListener { p ->
                if (stopped) {
                    try { p.release() } catch (_: Exception) {}
                } else {
                    try {
                        acquireWakeLock()
                        val boostRes = VolumeBoostManager.boostFor(this@AdhanPlayerService, useAlarmStream, volume)
                        volumeBoostToken = boostRes.token
                        // عندما يرفع النظام القناة لمستوى الهدف نُبقي صوت المشغل عالياً وواضحاً
                        val effectivePlayerVol = if (boostRes.applied) 1f else volume.coerceIn(0f, 1f)
                        p.setVolume(effectivePlayerVol, effectivePlayerVol)
                        LoudPlayback.attach(this@AdhanPlayerService, p)
                        boosted = true
                        p.start()
                        synchronized(startLock) {
                            isPlayingNow = true
                            isPreparingOrPlaying = true
                            activeEventKey = currentKey
                        }
                        cancelFallbackNotifications()
                        val boostNote = if (boostRes.applied) {
                            " • رُفع مؤقتاً ${boostRes.previousPct}%→${boostRes.activePct}%"
                        } else ""
                        val volWarn = boostRes.warning?.let { " ⚠ $it" }
                            ?: if (boostRes.activePct == 0) " ⚠ صوت النظام مكتوم (0%)" else ""
                        if (iqama) IqamaDiag.record(this, "player", "playing")
                        FsDiag.record(
                            this,
                            "player",
                            if (iqama) "الإقامة بتشتغل (${boostRes.streamName} ${boostRes.activePct}%)$boostNote$volWarn"
                            else "الأذان بيشتغل (${boostRes.streamName} ${boostRes.activePct}%)$boostNote$volWarn"
                        )
                        AdhanEventLog.record(
                            this,
                            AdhanEventLog.STAGE_AUDIO_STARTED,
                            currentKey,
                            "بدأ $clipLabel • ${boostRes.streamName} (${boostRes.activePct}%)$boostNote • التطبيق ${(volume * 100).toInt()}%$volWarn"
                        )
                        broadcastPlaying()
                        SilentDuringPrayer.engage(this)
                    } catch (e: Exception) {
                        if (iqama) IqamaDiag.record(this, "player", "فشل التشغيل: ${e.javaClass.simpleName} ${e.message}")
                        FsDiag.record(this, "player", "فشل التشغيل: ${e.javaClass.simpleName}")
                        AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, currentKey, "فشل بدء الصوت: ${e.javaClass.simpleName}")
                        broadcastFailed(e.javaClass.simpleName)
                        stopPlayback()
                    }
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (e: Exception) {
            if (iqama) IqamaDiag.record(this, "player", "فشل التشغيل: ${e.javaClass.simpleName} ${e.message}")
            FsDiag.record(this, "player", "فشل تحضير الصوت: ${e.javaClass.simpleName}")
            AdhanEventLog.record(this, AdhanEventLog.STAGE_FAILED, currentKey, "فشل تحضير الصوت: ${e.javaClass.simpleName}")
            broadcastFailed(e.javaClass.simpleName)
            stopPlayback()
        }
    }

    private fun broadcastPlaying() {
        try {
            sendBroadcast(Intent(ACTION_ADHAN_PLAYING).setPackage(packageName))
        } catch (_: Exception) {
        }
    }

    private fun broadcastFailed(reason: String) {
        try {
            sendBroadcast(
                Intent(ACTION_ADHAN_FAILED)
                    .setPackage(packageName)
                    .putExtra(EXTRA_FAILURE, reason)
            )
        } catch (_: Exception) {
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
        val endedKey = activePlaybackKey
        activePlaybackKey = null
        synchronized(startLock) {
            isPlayingNow = false
            isPreparingOrPlaying = false
            if (activeEventKey == endedKey) activeEventKey = null
            if (lastAcceptedEventKey == endedKey) lastAcceptedAtMs = 0L
        }
        cancelFallbackNotifications()
        releaseBoost()
        SilentDuringPrayer.release(this)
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
                    } finally {
                        releaseWakeLock()
                    }
                }
            } catch (_: Exception) {
                Thread {
                    try {
                        if (mp.isPlaying) mp.stop()
                        mp.release()
                    } catch (_: Exception) {
                    } finally {
                        releaseWakeLock()
                    }
                }.start()
            }
        } else {
            releaseWakeLock()
        }
        try {
            stopSelf()
        } catch (_: Exception) {
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
                wakeLock = pm?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "tarteeli:adhan")?.apply {
                    setReferenceCounted(false)
                    acquire(5 * 60 * 1000L)
                }
            }
        } catch (_: Throwable) {}
    }

    private fun releaseWakeLock() {
        try { wakeLock?.let { if (it.isHeld) it.release() } } catch (_: Throwable) {}
        wakeLock = null
    }

    private fun releaseBoost() {
        val tok = volumeBoostToken
        volumeBoostToken = 0L
        if (tok != 0L) {
            runCatching { VolumeBoostManager.restore(this, tok) }
        }
        if (!boosted) return
        boosted = false
        try { LoudPlayback.detach() } catch (_: Throwable) {}
    }

    override fun onDestroy() {
        stopped = true
        val endedKey = activePlaybackKey
        activePlaybackKey = null
        synchronized(startLock) {
            isPlayingNow = false
            isPreparingOrPlaying = false
            if (activeEventKey == endedKey) activeEventKey = null
        }
        releaseWakeLock()
        releaseBoost()
        SilentDuringPrayer.release(this)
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
        const val ACTION_ADHAN_PLAYING = "com.example.action.ADHAN_PLAYING"
        const val ACTION_ADHAN_FAILED = "com.example.action.ADHAN_FAILED"
        const val EXTRA_FAILURE = "failure"
        const val NOTIF_ID = 9001
        const val FALLBACK_NOTIF_ID_ACTIVITY = 90
        const val DEDUP_WINDOW_MS = 120_000L
        const val FGS_CHANNEL = "tarteeli_fgs_v1"
        const val EXTRA_IQAMA = "iqama"
        const val EXTRA_TRIAL = "trial"
        const val EXTRA_PRAYER_INDEX = "prayer_index"

        private val startLock = Any()
        @Volatile var isPlayingNow: Boolean = false
            internal set
        @Volatile var isPreparingOrPlaying: Boolean = false
            internal set
        @Volatile var activeEventKey: String? = null
            internal set
        @Volatile private var lastAcceptedEventKey: String? = null
        @Volatile private var lastAcceptedAtMs: Long = 0L

        /** قاعدة منع تكرار تشغيل نفس الأذان/الإقامة أو تداخل صوتين متقاربين خلال نافذة الحماية. */
        fun shouldIgnoreDuplicate(
            incomingKey: String,
            nowMs: Long,
            lastKey: String?,
            lastAtMs: Long,
            activeInService: Boolean
        ): Boolean {
            if (lastKey != null && lastKey == incomingKey && lastAtMs > 0L && (nowMs - lastAtMs) < DEDUP_WINDOW_MS) {
                return true
            }
            // حماية إضافية: إذا كان هناك أذان شغال أو قيد التحضير بالفعل لنفس الصلاة
            if (activeInService && lastKey == incomingKey && (nowMs - lastAtMs) < DEDUP_WINDOW_MS) {
                return true
            }
            return false
        }

        fun start(
            context: Context,
            prayerIndex: Int = -1,
            iqama: Boolean = false,
            trial: Boolean = false
        ): Boolean {
            return try {
                val intent = Intent(context, AdhanPlayerService::class.java)
                    .putExtra(EXTRA_IQAMA, iqama)
                    .putExtra(EXTRA_PRAYER_INDEX, prayerIndex)
                    .putExtra(EXTRA_TRIAL, trial)
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (t: Throwable) {
                // النظام ممكن يرفض تشغيل خدمة في المقدمة من الخلفية (مثلاً لما التنبيه جاي من منبّه
                // غير دقيق). قبل كده كنا بنرمي الاستثناء في السكوت فالسبب كان بيضيع.
                try {
                    FsDiag.record(context, "service", "فشل تشغيل الخدمة: ${t.javaClass.simpleName}: ${t.message?.take(80)}")
                    CrashLog.note(context, "service/start", "${t.javaClass.simpleName}: ${t.message?.take(120)}")
                } catch (_: Throwable) {
                }
                false
            }
        }
    }
}
