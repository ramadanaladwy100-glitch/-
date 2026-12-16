package com.example.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper

/** Repeats a verified verse segment without starting until its seek has completed. Main-thread only. */
internal class AyahSegmentPlayer {
    private val handler = Handler(Looper.getMainLooper())
    private var active: MediaPlayer? = null
    private var boundary: Runnable? = null

    fun stop() {
        boundary?.let(handler::removeCallbacks)
        boundary = null
        val old = active
        active = null
        runCatching { old?.release() }
    }

    fun start(source: String, repetitions: Int, lookup: (Int) -> AyahSegment?, onLoop: (Int) -> Unit,
              onFinished: () -> Unit, onError: (missingTiming: Boolean) -> Unit) {
        stop()
        val player = MediaPlayer()
        active = player
        var current: AyahSegment? = null
        var finished = 0
        var isPlayingSegment = false

        fun fail(timing: Boolean) {
            if (active !== player) return
            stop()
            onError(timing)
        }

        fun seek() {
            if (active !== player) return
            val ms = current?.startMs ?: return fail(true)
            try {
                if (Build.VERSION.SDK_INT >= 26) player.seekTo(ms.toLong(), MediaPlayer.SEEK_CLOSEST)
                else player.seekTo(ms)
            } catch (_: RuntimeException) { fail(false) }
        }

        fun end() {
            if (active !== player || !isPlayingSegment) return
            isPlayingSegment = false
            boundary?.let(handler::removeCallbacks)
            if (player.isPlaying) player.pause()
            onLoop(++finished)
            if (active !== player) return
            if (finished >= repetitions.coerceAtLeast(1)) {
                stop()
                onFinished()
            } else seek()
        }

        boundary = object : Runnable {
            override fun run() {
                if (active !== player || !isPlayingSegment) return
                try {
                    val remain = (current?.endMs ?: return) - player.currentPosition
                    if (remain <= 0) end() else handler.postDelayed(this, remain.coerceIn(10, 40).toLong())
                } catch (_: RuntimeException) { fail(false) }
            }
        }
        try {
            player.setAudioAttributes(AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).setUsage(AudioAttributes.USAGE_MEDIA).build())
            player.setDataSource(source)
            player.setOnPreparedListener {
                if (active !== it) return@setOnPreparedListener
                current = runCatching { lookup(it.duration) }.getOrNull()
                seek()
            }
            player.setOnSeekCompleteListener {
                if (active !== it) return@setOnSeekCompleteListener
                try {
                    it.start()
                    isPlayingSegment = true
                    boundary?.let(handler::post)
                } catch (_: RuntimeException) { fail(false) }
            }
            player.setOnCompletionListener {
                try { end() } catch (_: RuntimeException) { fail(false) }
            }
            player.setOnErrorListener { _, _, _ -> fail(false); true }
            player.prepareAsync()
        } catch (_: RuntimeException) { fail(false) }
        catch (_: java.io.IOException) { fail(false) }
    }
}
