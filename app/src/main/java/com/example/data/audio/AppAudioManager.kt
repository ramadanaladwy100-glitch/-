package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.data.model.CurrentPlayback
import com.example.data.model.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * لاعب واحد للتطبيق: القرّاء والإذاعات والسورة المحمّلة.
 *
 * التشغيل بيستمر لما المستخدم يخرج من التطبيق أو يقفل الشاشة، لأن كل تشغيل
 * بيبدأ [PlaybackService] (خدمة في المقدمة + WakeLock + WifiLock + إشعار
 * فيه إيقاف مؤقت/تشغيل).
 */
class AppAudioManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: Any? = null

    companion object {
        /** اللاعب الحالي — المصحف بيستخدمه عشان يوقف التلاوة قبل ما يشغّل السورة المحمّلة */
        @Volatile
        var current: AppAudioManager? = null
            private set
    }

    private val _playbackState = MutableStateFlow(
        CurrentPlayback(
            title = "إذاعة القرآن الكريم",
            subtitle = "بث مباشر من القاهرة",
            isLiveRadio = true,
            state = PlayerState.IDLE
        )
    )
    val playbackState: StateFlow<CurrentPlayback> = _playbackState.asStateFlow()

    init {
        current = this
    }

    /** بنحدّث الحالة والإشعار مع بعض في كل مرة */
    private fun push(next: CurrentPlayback) {
        _playbackState.value = next
        syncForeground(next)
    }

    private fun syncForeground(s: CurrentPlayback) {
        when (s.state) {
            PlayerState.IDLE, PlayerState.ERROR -> PlaybackService.stop(context)
            else -> PlaybackService.start(
                context = context,
                title = s.title,
                subtitle = s.subtitle,
                playing = s.state == PlayerState.PLAYING,
                toggle = { togglePlayPause() },
                stop = { stop() }
            )
        }
    }

    /** بيقفل اللاعب بس، من غير ما يلمس خدمة التشغيل (عشان ما يحصلش سباق إيقاف/تشغيل) */
    private fun stopPlayerOnly() {
        stopProgressTracker()
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun playStream(
        url: String,
        title: String,
        subtitle: String,
        isLiveRadio: Boolean,
        reciterId: String? = null,
        surahNumber: Int? = null
    ) {
        try {
            stopPlayerOnly()
            push(
                CurrentPlayback(
                    title = title,
                    subtitle = subtitle,
                    isLiveRadio = isLiveRadio,
                    state = PlayerState.BUFFERING,
                    audioUrl = url,
                    reciterId = reciterId,
                    surahNumber = surahNumber
                )
            )

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { mp ->
                    if (_playbackState.value.state == PlayerState.PAUSED) return@setOnPreparedListener
                    requestFocus()
                    mp.start()
                    val dur = if (isLiveRadio) 0L else runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    push(
                        _playbackState.value.copy(
                            state = PlayerState.PLAYING,
                            durationMs = dur
                        )
                    )
                    startProgressTracker()
                }
                setOnBufferingUpdateListener { _, _ ->
                    // Buffering update
                }
                setOnCompletionListener {
                    push(_playbackState.value.copy(state = PlayerState.PAUSED, currentPositionMs = 0))
                    stopProgressTracker()
                }
                setOnErrorListener { _, _, _ ->
                    abandonFocus()
                    push(_playbackState.value.copy(state = PlayerState.ERROR))
                    stopProgressTracker()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            push(_playbackState.value.copy(state = PlayerState.ERROR))
        }
    }

    /** ملف صوت على الجهاز (السورة المحمّلة) */
    fun playFile(
        path: String,
        title: String,
        subtitle: String,
        startMs: Long = 0L
    ) {
        try {
            stopPlayerOnly()
            push(
                CurrentPlayback(
                    title = title,
                    subtitle = subtitle,
                    isLiveRadio = false,
                    state = PlayerState.BUFFERING,
                    audioUrl = "file://$path"
                )
            )
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(path)
                setOnPreparedListener { mp ->
                    if (_playbackState.value.state == PlayerState.PAUSED) return@setOnPreparedListener
                    requestFocus()
                    if (startMs > 0) {
                        try {
                            mp.seekTo(startMs.toInt())
                        } catch (_: Exception) {
                        }
                    }
                    mp.start()
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    push(
                        _playbackState.value.copy(
                            state = PlayerState.PLAYING,
                            durationMs = dur,
                            currentPositionMs = if (startMs > 0) startMs else 0
                        )
                    )
                    startProgressTracker()
                }
                setOnCompletionListener {
                    push(_playbackState.value.copy(state = PlayerState.PAUSED, currentPositionMs = 0))
                    stopProgressTracker()
                }
                setOnErrorListener { _, _, _ ->
                    abandonFocus()
                    push(_playbackState.value.copy(state = PlayerState.ERROR))
                    stopProgressTracker()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            push(_playbackState.value.copy(state = PlayerState.ERROR))
        }
    }

    fun playResource(resId: Int, title: String, subtitle: String) {
        try {
            stopPlayerOnly()
            push(
                CurrentPlayback(
                    title = title,
                    subtitle = subtitle,
                    isLiveRadio = false,
                    state = PlayerState.BUFFERING,
                    audioUrl = "raw://$resId"
                )
            )
            val mp = MediaPlayer.create(context, resId)
            if (mp == null) {
                push(_playbackState.value.copy(state = PlayerState.ERROR))
                return
            }
            mediaPlayer = mp
            mp.setOnCompletionListener {
                push(_playbackState.value.copy(state = PlayerState.PAUSED, currentPositionMs = 0))
                stopProgressTracker()
            }
            mp.setOnErrorListener { _, _, _ ->
                push(_playbackState.value.copy(state = PlayerState.ERROR))
                stopProgressTracker()
                true
            }
            requestFocus()
            mp.start()
            push(
                _playbackState.value.copy(
                    state = PlayerState.PLAYING,
                    durationMs = mp.duration.toLong()
                )
            )
            startProgressTracker()
        } catch (e: Exception) {
            e.printStackTrace()
            push(_playbackState.value.copy(state = PlayerState.ERROR))
        }
    }

    fun togglePlayPause() {
        val current = _playbackState.value
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
                push(current.copy(state = PlayerState.PAUSED))
                stopProgressTracker()
            } else {
                requestFocus()
                mp.start()
                push(current.copy(state = PlayerState.PLAYING))
                startProgressTracker()
            }
        } ?: run {
            if (current.audioUrl.startsWith("file://")) {
                playFile(
                    path = current.audioUrl.removePrefix("file://"),
                    title = current.title,
                    subtitle = current.subtitle,
                    startMs = current.currentPositionMs
                )
            } else if (current.audioUrl.isNotEmpty() && !current.audioUrl.startsWith("raw://")) {
                playStream(
                    url = current.audioUrl,
                    title = current.title,
                    subtitle = current.subtitle,
                    isLiveRadio = current.isLiveRadio,
                    reciterId = current.reciterId,
                    surahNumber = current.surahNumber
                )
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let { mp ->
            if (!_playbackState.value.isLiveRadio) {
                mp.seekTo(positionMs.toInt())
                push(_playbackState.value.copy(currentPositionMs = positionMs))
            }
        }
    }

    fun forward10() {
        mediaPlayer?.let { mp ->
            if (!_playbackState.value.isLiveRadio) {
                val newPos = (mp.currentPosition + 10000).coerceAtMost(mp.duration)
                seekTo(newPos.toLong())
            }
        }
    }

    fun rewind10() {
        mediaPlayer?.let { mp ->
            if (!_playbackState.value.isLiveRadio) {
                val newPos = (mp.currentPosition - 10000).coerceAtLeast(0)
                seekTo(newPos.toLong())
            }
        }
    }

    fun stop() {
        stopPlayerOnly()
        abandonFocus()
        _playbackState.value = _playbackState.value.copy(state = PlayerState.IDLE)
        PlaybackService.stop(context)
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        progressRunnable = object : Runnable {
            override fun run() {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying && !_playbackState.value.isLiveRadio) {
                        val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_playbackState.value.currentPositionMs)
                        val dur = runCatching { mp.duration.toLong() }.getOrDefault(_playbackState.value.durationMs)
                        _playbackState.value = _playbackState.value.copy(
                            currentPositionMs = pos,
                            durationMs = dur
                        )
                    }
                }
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(progressRunnable!!)
    }

    private fun stopProgressTracker() {
        progressRunnable?.let { handler.removeCallbacks(it) }
        progressRunnable = null
    }

    // ---- الصوت: بناخد التركيز ونوقّف لو حد تاني أخده (مكالمة مثلًا) ----
    private fun requestFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                val req = (focusRequest as? AudioFocusRequest) ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { change ->
                        if (change == AudioManager.AUDIOFOCUS_LOSS ||
                            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            handler.post {
                                try {
                                    if (mediaPlayer?.isPlaying == true) {
                                        mediaPlayer?.pause()
                                        push(_playbackState.value.copy(state = PlayerState.PAUSED))
                                        stopProgressTracker()
                                    }
                                } catch (_: Exception) {
                                }
                            }
                        }
                    }
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    { change ->
                        if (change == AudioManager.AUDIOFOCUS_LOSS ||
                            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            handler.post {
                                try {
                                    if (mediaPlayer?.isPlaying == true) {
                                        mediaPlayer?.pause()
                                        push(_playbackState.value.copy(state = PlayerState.PAUSED))
                                        stopProgressTracker()
                                    }
                                } catch (_: Exception) {
                                }
                            }
                        }
                    },
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                (focusRequest as? AudioFocusRequest)?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun release() {
        // لو الصوت شغّال في الخلفية من الخدمة، منقفلوش لما الشاشة تتقفل
        if (!PlaybackService.isRunning) stop()
        if (current === this) current = null
    }
}
