package com.example.data.recorder

import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Synchronized A/B studio preview player allowing instant mid-playback toggling
 * between the untouched original recording (Dry) and the mastered recording (Wet)
 * at the exact same position without restarting from 00:00.
 */
class AbAudioPlayer {

    private var rawPlayer: MediaPlayer? = null
    private var enhancedPlayer: MediaPlayer? = null

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _playingEnhanced = MutableStateFlow(true)
    val playingEnhanced: StateFlow<Boolean> = _playingEnhanced.asStateFlow()

    private val _positionMs = MutableStateFlow(0)
    val positionMs: StateFlow<Int> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0)
    val durationMs: StateFlow<Int> = _durationMs.asStateFlow()

    private var loadedTag: String? = null

    fun prepare(rawFile: File, enhancedFile: File, tag: String): Boolean {
        if (loadedTag == tag && rawPlayer != null && enhancedPlayer != null) return true
        release()
        return try {
            val rp = MediaPlayer().apply {
                setDataSource(rawFile.absolutePath)
                prepare()
            }
            val ep = MediaPlayer().apply {
                setDataSource(enhancedFile.absolutePath)
                prepare()
            }
            val onDone = MediaPlayer.OnCompletionListener {
                _playing.value = false
                try { rp.pause(); rp.seekTo(0) } catch (_: Throwable) {}
                try { ep.pause(); ep.seekTo(0) } catch (_: Throwable) {}
                _positionMs.value = 0
            }
            rp.setOnCompletionListener(onDone)
            ep.setOnCompletionListener(onDone)
            rawPlayer = rp
            enhancedPlayer = ep
            loadedTag = tag
            _durationMs.value = maxOf(rp.duration, ep.duration)
            applyVolumes(_playingEnhanced.value)
            true
        } catch (_: Throwable) {
            release()
            false
        }
    }

    fun start(enhanced: Boolean = _playingEnhanced.value) {
        val rp = rawPlayer ?: return
        val ep = enhancedPlayer ?: return
        _playingEnhanced.value = enhanced
        applyVolumes(enhanced)
        try {
            val pos = currentPositionMs()
            rp.seekTo(pos)
            ep.seekTo(pos)
            rp.start()
            ep.start()
            _playing.value = true
        } catch (_: Throwable) {
            _playing.value = false
        }
    }

    fun setEnhancedMode(enhanced: Boolean) {
        _playingEnhanced.value = enhanced
        applyVolumes(enhanced)
    }

    fun toggleMode(): Boolean {
        val next = !_playingEnhanced.value
        setEnhancedMode(next)
        return next
    }

    fun seekTo(ms: Int) {
        val clamped = ms.coerceIn(0, _durationMs.value.coerceAtLeast(0))
        try { rawPlayer?.seekTo(clamped) } catch (_: Throwable) {}
        try { enhancedPlayer?.seekTo(clamped) } catch (_: Throwable) {}
        _positionMs.value = clamped
    }

    fun pollPosition(): Int {
        val pos = currentPositionMs()
        _positionMs.value = pos
        return pos
    }

    fun pause() {
        try { rawPlayer?.pause() } catch (_: Throwable) {}
        try { enhancedPlayer?.pause() } catch (_: Throwable) {}
        _playing.value = false
    }

    fun stop() {
        try { rawPlayer?.pause(); rawPlayer?.seekTo(0) } catch (_: Throwable) {}
        try { enhancedPlayer?.pause(); enhancedPlayer?.seekTo(0) } catch (_: Throwable) {}
        _playing.value = false
        _positionMs.value = 0
    }

    fun release() {
        loadedTag = null
        try { rawPlayer?.stop() } catch (_: Throwable) {}
        try { rawPlayer?.release() } catch (_: Throwable) {}
        try { enhancedPlayer?.stop() } catch (_: Throwable) {}
        try { enhancedPlayer?.release() } catch (_: Throwable) {}
        rawPlayer = null
        enhancedPlayer = null
        _playing.value = false
        _positionMs.value = 0
        _durationMs.value = 0
    }

    private fun currentPositionMs(): Int = try {
        (if (_playingEnhanced.value) enhancedPlayer?.currentPosition else rawPlayer?.currentPosition) ?: 0
    } catch (_: Throwable) {
        0
    }

    private fun applyVolumes(enhanced: Boolean) {
        try {
            if (enhanced) {
                rawPlayer?.setVolume(0f, 0f)
                enhancedPlayer?.setVolume(1f, 1f)
            } else {
                rawPlayer?.setVolume(1f, 1f)
                enhancedPlayer?.setVolume(0f, 0f)
            }
        } catch (_: Throwable) {}
    }
}
