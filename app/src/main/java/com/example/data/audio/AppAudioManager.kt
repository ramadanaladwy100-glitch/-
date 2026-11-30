package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.example.data.model.CurrentPlayback
import com.example.data.model.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppAudioManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    private val _playbackState = MutableStateFlow(
        CurrentPlayback(
            title = "إذاعة القرآن الكريم",
            subtitle = "بث مباشر من القاهرة",
            isLiveRadio = true,
            state = PlayerState.IDLE
        )
    )
    val playbackState: StateFlow<CurrentPlayback> = _playbackState.asStateFlow()

    fun playStream(
        url: String,
        title: String,
        subtitle: String,
        isLiveRadio: Boolean,
        reciterId: String? = null,
        surahNumber: Int? = null
    ) {
        try {
            stop()

            _playbackState.value = CurrentPlayback(
                title = title,
                subtitle = subtitle,
                isLiveRadio = isLiveRadio,
                state = PlayerState.BUFFERING,
                audioUrl = url,
                reciterId = reciterId,
                surahNumber = surahNumber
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
                    mp.start()
                    _playbackState.value = _playbackState.value.copy(
                        state = PlayerState.PLAYING,
                        durationMs = if (isLiveRadio) 0 else mp.duration.toLong()
                    )
                    startProgressTracker()
                }
                setOnBufferingUpdateListener { _, percent ->
                    // Buffering update
                }
                setOnCompletionListener {
                    _playbackState.value = _playbackState.value.copy(
                        state = PlayerState.PAUSED,
                        currentPositionMs = 0
                    )
                    stopProgressTracker()
                }
                setOnErrorListener { _, _, _ ->
                    _playbackState.value = _playbackState.value.copy(state = PlayerState.ERROR)
                    stopProgressTracker()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _playbackState.value = _playbackState.value.copy(state = PlayerState.ERROR)
        }
    }

    fun playResource(resId: Int, title: String, subtitle: String) {
        try {
            stop()
            _playbackState.value = CurrentPlayback(
                title = title,
                subtitle = subtitle,
                isLiveRadio = false,
                state = PlayerState.BUFFERING,
                audioUrl = "raw://$resId"
            )
            val mp = MediaPlayer.create(context, resId)
            if (mp == null) {
                _playbackState.value = _playbackState.value.copy(state = PlayerState.ERROR)
                return
            }
            mediaPlayer = mp
            mp.setOnCompletionListener {
                _playbackState.value = _playbackState.value.copy(state = PlayerState.PAUSED, currentPositionMs = 0)
                stopProgressTracker()
            }
            mp.setOnErrorListener { _, _, _ ->
                _playbackState.value = _playbackState.value.copy(state = PlayerState.ERROR)
                stopProgressTracker()
                true
            }
            mp.start()
            _playbackState.value = _playbackState.value.copy(
                state = PlayerState.PLAYING,
                durationMs = mp.duration.toLong()
            )
            startProgressTracker()
        } catch (e: Exception) {
            e.printStackTrace()
            _playbackState.value = _playbackState.value.copy(state = PlayerState.ERROR)
        }
    }

    fun togglePlayPause() {
        val current = _playbackState.value
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
                _playbackState.value = current.copy(state = PlayerState.PAUSED)
                stopProgressTracker()
            } else {
                mp.start()
                _playbackState.value = current.copy(state = PlayerState.PLAYING)
                startProgressTracker()
            }
        } ?: run {
            if (current.audioUrl.isNotEmpty()) {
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
                _playbackState.value = _playbackState.value.copy(currentPositionMs = positionMs)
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
        stopProgressTracker()
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaPlayer = null
        _playbackState.value = _playbackState.value.copy(state = PlayerState.IDLE)
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        progressRunnable = object : Runnable {
            override fun run() {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying && !_playbackState.value.isLiveRadio) {
                        _playbackState.value = _playbackState.value.copy(
                            currentPositionMs = mp.currentPosition.toLong(),
                            durationMs = mp.duration.toLong()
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

    fun release() {
        stop()
    }
}
