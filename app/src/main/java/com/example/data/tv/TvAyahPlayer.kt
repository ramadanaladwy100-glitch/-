package com.example.data.tv

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * حالة تشغيل وضع التلفزيون: أي آية شغّالة، والملف اللي بيتحمّل دلوقتي.
 * [index] فهرس الآية جوه السورة (يبدأ من 0).
 */
data class TvPlayback(
    val index: Int = 0,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val error: String? = null,
    /** عدد آيات السورة اللي اتحمّلت على الجهاز، لعرض التقدّم */
    val cachedAyahs: Int = 0,
    val totalAyahs: Int = 0,
    /** مفيش ملفات آية-آية للقارئ ده، فمفيش مزامنة */
    val unsupported: Boolean = false
)

/**
 * مشغّل وضع التلفزيون: بيشغّل ملفات الآيات بالترتيب من [TvAyahCache].
 *
 * كل آية ملف لوحدها، فالآية اللي على الشاشة هي اللي بتتقال بالظبط — مفيش أي تقدير
 * للنِسَب. الملف اللي بعده بيتحمّل في الخلفية قبل ما تحتاجه، فالتشغيل ما بيقفش.
 */
class TvAyahPlayer(
    private val context: Context,
    private val cache: TvAyahCache = TvAyahCache(context)
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var loadJob: Job? = null
    private var prefetchJob: Job? = null
    private var generation = 0

    private val _state = MutableStateFlow(TvPlayback())
    val state: StateFlow<TvPlayback> = _state.asStateFlow()

    private var folder: String = ""
    private var surah: Int = 1
    private var ayahCount: Int = 0

    /** بيبدأ سورة من آية معيّنة. لو القارئ مش مدعوم، الحالة بتبقى unsupported. */
    fun start(folder: String, surah: Int, ayahCount: Int, fromIndex: Int) {
        stop()
        this.folder = folder
        this.surah = surah
        this.ayahCount = ayahCount
        val index = fromIndex.coerceIn(0, (ayahCount - 1).coerceAtLeast(0))
        _state.value = TvPlayback(
            index = index,
            playing = true,
            buffering = true,
            cachedAyahs = cache.cachedCount(folder, surah, ayahCount),
            totalAyahs = ayahCount
        )
        playIndex(index)
    }

    fun pause() {
        val mp = mediaPlayer
        if (mp != null && mp.isPlaying) {
            runCatching { mp.pause() }
            _state.value = _state.value.copy(playing = false)
        }
    }

    fun resume() {
        val mp = mediaPlayer
        if (mp != null) {
            runCatching { mp.start() }
            _state.value = _state.value.copy(playing = true, error = null)
        } else if (_state.value.index in 0 until ayahCount) {
            playIndex(_state.value.index)
        }
    }

    fun toggle() {
        if (_state.value.playing) pause() else resume()
    }

    /** الآية اللي بعدها */
    fun next() {
        if (ayahCount <= 0) return
        val target = (_state.value.index + 1).coerceAtMost(ayahCount - 1)
        playIndex(target)
    }

    /** الآية اللي قبلها */
    fun previous() {
        if (ayahCount <= 0) return
        val target = (_state.value.index - 1).coerceAtLeast(0)
        playIndex(target)
    }

    fun seekToIndex(index: Int) {
        if (ayahCount <= 0) return
        playIndex(index.coerceIn(0, ayahCount - 1))
    }

    fun stop() {
        generation++
        loadJob?.cancel()
        prefetchJob?.cancel()
        loadJob = null
        prefetchJob = null
        releasePlayer()
        _state.value = _state.value.copy(playing = false, buffering = false)
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun releasePlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        runCatching {
            if (mp?.isPlaying == true) mp.stop()
            mp?.release()
        }
    }

    private fun playIndex(index: Int) {
        val gen = ++generation
        loadJob?.cancel()
        prefetchJob?.cancel()
        releasePlayer()
        _state.value = _state.value.copy(
            index = index,
            playing = true,
            buffering = true,
            error = null,
            cachedAyahs = cache.cachedCount(folder, surah, ayahCount),
            totalAyahs = ayahCount
        )
        val ayahNumber = index + 1
        loadJob = scope.launch {
            val file: File? = cache.ensure(folder, surah, ayahNumber)
            if (gen != generation) return@launch
            if (file == null) {
                _state.value = _state.value.copy(
                    playing = false,
                    buffering = false,
                    error = "تعذّر تحميل الآية. اتأكد من الإنترنت وجرّب تاني."
                )
                return@launch
            }
            _state.value = _state.value.copy(cachedAyahs = cache.cachedCount(folder, surah, ayahCount))
            playFile(file, gen)
            prefetch(index + 2)
        }
    }

    private fun playFile(file: File, gen: Int) {
        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { player ->
                if (gen != generation) return@setOnPreparedListener
                runCatching { player.start() }
                _state.value = _state.value.copy(playing = true, buffering = false, error = null)
            }
            mp.setOnCompletionListener {
                if (gen != generation) return@setOnCompletionListener
                if (_state.value.index < ayahCount - 1) playIndex(_state.value.index + 1)
                else _state.value = _state.value.copy(playing = false, buffering = false)
            }
            mp.setOnErrorListener { _, _, _ ->
                if (gen == generation) {
                    _state.value = _state.value.copy(
                        playing = false,
                        buffering = false,
                        error = "تعذّر تشغيل الآية على الجهاز."
                    )
                }
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            if (gen == generation) {
                _state.value = _state.value.copy(
                    playing = false,
                    buffering = false,
                    error = "تعذّر تشغيل الآية على الجهاز."
                )
            }
        }
    }

    /** بينزّل الآية اللي جاية في الخلفية قبل ما نحتاجها */
    private fun prefetch(ayahNumber: Int) {
        if (ayahNumber < 1 || ayahNumber > ayahCount) return
        prefetchJob?.cancel()
        prefetchJob = scope.launch {
            val f = cache.ensure(folder, surah, ayahNumber)
            if (f != null) {
                _state.value = _state.value.copy(cachedAyahs = cache.cachedCount(folder, surah, ayahCount))
            }
        }
    }

    /** بتنزّل السورة كلها (للاستخدام أوفلاين بعد كده) */
    fun downloadWholeSurah(onDone: (Boolean) -> Unit = {}) {
        if (ayahCount <= 0) return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                cache.ensureSurah(folder, surah, ayahCount) { done ->
                    _state.value = _state.value.copy(cachedAyahs = done, totalAyahs = ayahCount)
                }
            }
            onDone(ok)
        }
    }
}
