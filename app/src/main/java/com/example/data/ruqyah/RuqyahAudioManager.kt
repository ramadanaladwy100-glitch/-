package com.example.data.ruqyah

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed class RuqyahDlState {
    data object Idle : RuqyahDlState()
    data class Downloading(val progress: Float) : RuqyahDlState()
    data object Ready : RuqyahDlState()
    data class Failed(val message: String) : RuqyahDlState()
}

data class RuqyahPlayerState(
    val trackId: String? = null,
    val title: String = "",
    val reciter: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val repeatMode: Int = 1, // 1, 3, 7, or -1 (continuous/infinite)
    val repeatDone: Int = 0,
    val continuousNext: Boolean = true,
    val error: String? = null
)

/**
 * مشغّل ومدير تحميل الرقية الشرعية:
 * - تحميل حقيقي للاستماع بدون إنترنت مع شريط تقدّم.
 * - تشغيل متواصل بين التسجيلات + تكرار قابل للضبط (1، 3، 7، متواصل).
 * - تحكم كامل: تشغيل / إيقاف مؤقت / استئناف / تقديم وتأخير.
 */
object RuqyahAudioManager {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private var player: MediaPlayer? = null
    private var progressJob: Job? = null
    private val dlJobs = HashMap<String, Job>()

    private val _state = MutableStateFlow(RuqyahPlayerState())
    val state: StateFlow<RuqyahPlayerState> = _state

    private val _downloads = MutableStateFlow<Map<String, RuqyahDlState>>(emptyMap())
    val downloads: StateFlow<Map<String, RuqyahDlState>> = _downloads

    private fun dir(ctx: Context): File = File(ctx.filesDir, "ruqyah_audio").apply { mkdirs() }
    fun localFile(ctx: Context, trackId: String): File = File(dir(ctx), "$trackId.mp3")
    fun isDownloaded(ctx: Context, trackId: String): Boolean {
        val f = localFile(ctx, trackId)
        return f.exists() && f.length() > 10_000L
    }

    fun syncDownloaded(ctx: Context) {
        val map = _downloads.value.toMutableMap()
        RuqyahData.audioTracks.forEach { t ->
            if (isDownloaded(ctx, t.id)) map[t.id] = RuqyahDlState.Ready
        }
        _downloads.value = map
    }

    fun setRepeatMode(mode: Int) {
        _state.value = _state.value.copy(repeatMode = mode, repeatDone = 0)
    }

    fun setContinuousNext(enabled: Boolean) {
        _state.value = _state.value.copy(continuousNext = enabled)
    }

    fun download(ctx: Context, track: RuqyahAudioTrack) {
        if (dlJobs[track.id]?.isActive == true) return
        val appCtx = ctx.applicationContext
        _downloads.value = _downloads.value + (track.id to RuqyahDlState.Downloading(0f))
        dlJobs[track.id] = scope.launch(Dispatchers.IO) {
            val tmp = File(dir(appCtx), "${track.id}.part")
            val dst = localFile(appCtx, track.id)
            try {
                val req = Request.Builder().url(track.url).build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                    val body = resp.body ?: throw IllegalStateException("استجابة فارغة")
                    val total = body.contentLength()
                    var readTotal = 0L
                    var lastEmit = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(tmp).use { out ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val r = input.read(buf)
                                if (r <= 0) break
                                out.write(buf, 0, r)
                                readTotal += r
                                val now = System.currentTimeMillis()
                                if (now - lastEmit > 160L) {
                                    lastEmit = now
                                    val p = if (total > 0) (readTotal.toFloat() / total).coerceIn(0f, 1f) else 0.1f
                                    _downloads.value = _downloads.value + (track.id to RuqyahDlState.Downloading(p))
                                }
                            }
                        }
                    }
                }
                if (dst.exists()) dst.delete()
                if (!tmp.renameTo(dst)) {
                    tmp.copyTo(dst, overwrite = true)
                    tmp.delete()
                }
                _downloads.value = _downloads.value + (track.id to RuqyahDlState.Ready)
            } catch (e: Exception) {
                tmp.delete()
                _downloads.value = _downloads.value + (track.id to RuqyahDlState.Failed("تعذّر التحميل: تحقق من الاتصال"))
            }
        }
    }

    fun deleteDownload(ctx: Context, trackId: String) {
        localFile(ctx, trackId).delete()
        _downloads.value = _downloads.value - trackId
    }

    fun play(ctx: Context, track: RuqyahAudioTrack, resetRepeatCount: Boolean = true) {
        val cur = _state.value
        if (cur.trackId == track.id && player != null && !cur.isBuffering && cur.error == null) {
            togglePlayPause()
            return
        }
        val appCtx = ctx.applicationContext
        val offline = localFile(appCtx, track.id).takeIf { it.exists() && it.length() > 10_000L }
        releasePlayerOnly()

        _state.value = cur.copy(
            trackId = track.id,
            title = track.title,
            reciter = track.reciter,
            isPlaying = false,
            isBuffering = true,
            positionMs = 0,
            durationMs = 0,
            repeatDone = if (resetRepeatCount) 0 else cur.repeatDone,
            error = null
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setOnPreparedListener { ready ->
                    ready.start()
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isBuffering = false,
                        durationMs = ready.duration.coerceAtLeast(0),
                        error = null
                    )
                    startProgressLoop()
                }
                setOnCompletionListener {
                    handleTrackCompleted(appCtx, track)
                }
                setOnErrorListener { _, _, _ ->
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        error = "تعذّر تشغيل التسجيل. تحقق من الإنترنت أو جرّب التحميل."
                    )
                    true
                }
                if (offline != null) setDataSource(offline.absolutePath) else setDataSource(track.url)
                prepareAsync()
            }
            player = mp
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                error = "تعذّر فتح مشغل الصوت"
            )
        }
    }

    private fun handleTrackCompleted(ctx: Context, track: RuqyahAudioTrack) {
        val st = _state.value
        val done = st.repeatDone + 1
        when {
            st.repeatMode == -1 -> {
                _state.value = st.copy(repeatDone = done, positionMs = 0)
                player?.seekTo(0)
                player?.start()
            }
            done < st.repeatMode -> {
                _state.value = st.copy(repeatDone = done, positionMs = 0)
                player?.seekTo(0)
                player?.start()
            }
            st.continuousNext -> {
                val list = RuqyahData.audioTracks
                val idx = list.indexOfFirst { it.id == track.id }
                val next = list.getOrNull(idx + 1)
                if (next != null) {
                    play(ctx, next, resetRepeatCount = true)
                } else {
                    _state.value = st.copy(isPlaying = false, positionMs = st.durationMs, repeatDone = done)
                    stopProgressLoop()
                }
            }
            else -> {
                _state.value = st.copy(isPlaying = false, positionMs = st.durationMs, repeatDone = done)
                stopProgressLoop()
            }
        }
    }

    fun togglePlayPause() {
        val mp = player ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                stopProgressLoop()
                _state.value = _state.value.copy(isPlaying = false)
            } else {
                mp.start()
                startProgressLoop()
                _state.value = _state.value.copy(isPlaying = true)
            }
        } catch (_: Exception) {}
    }

    fun seekTo(ms: Int) {
        val mp = player ?: return
        try {
            val clamped = ms.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
            mp.seekTo(clamped)
            _state.value = _state.value.copy(positionMs = clamped)
        } catch (_: Exception) {}
    }

    fun stop() {
        releasePlayerOnly()
        _state.value = RuqyahPlayerState(
            repeatMode = _state.value.repeatMode,
            continuousNext = _state.value.continuousNext
        )
    }

    private fun startProgressLoop() {
        stopProgressLoop()
        progressJob = scope.launch {
            while (isActive) {
                val mp = player
                if (mp != null && _state.value.isPlaying) {
                    try {
                        _state.value = _state.value.copy(
                            positionMs = mp.currentPosition.coerceAtLeast(0),
                            durationMs = mp.duration.coerceAtLeast(0)
                        )
                    } catch (_: Exception) {}
                }
                delay(350L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releasePlayerOnly() {
        stopProgressLoop()
        try {
            player?.stop()
        } catch (_: Exception) {}
        try {
            player?.release()
        } catch (_: Exception) {}
        player = null
    }
}
