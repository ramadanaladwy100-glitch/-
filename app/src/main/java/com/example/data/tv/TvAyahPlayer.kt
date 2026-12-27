package com.example.data.tv

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import com.example.data.audio.OfflineAyahTimings
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** نتيجة آخر آية في السورة: تكمّل على السورة اللي بعدها، ولا وقفة، ولا السورة الجاية مش محمّلة. */
internal sealed class TvAdvance {
    data class Next(val surah: Int) : TvAdvance()
    data object End : TvAdvance()
    data class NotDownloaded(val surah: Int) : TvAdvance()
}

/** آخر سورة في المصحف = ١١٤. القرار هنا نقي عشان يتختبر من غير صوت. */
internal fun tvAdvanceDecision(currentSurah: Int, isDownloaded: (Int) -> Boolean): TvAdvance {
    if (currentSurah >= 114) return TvAdvance.End
    val next = currentSurah + 1
    return if (isDownloaded(next)) TvAdvance.Next(next) else TvAdvance.NotDownloaded(next)
}

/** هل الآية اللي خلصت هي آخر آية في السورة؟ (وقتها بنقرر نكمّل ولا نقف) */
internal fun tvSurahFinished(index: Int, ayahCount: Int): Boolean = ayahCount > 0 && index >= ayahCount - 1

/** آخر فهرس آية بدأ عند الوقت ده (أو -1 لو لسه قبل أول آية) */
internal fun tvAyahIndexAt(starts: IntArray, positionMs: Int): Int {
    var found = -1
    for (i in starts.indices) {
        if (starts[i] <= positionMs) found = i else break
    }
    return found
}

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

    // مسار السورة المحمّلة: ملف واحد كامل + أوقات الآيات المسجّلة (من غير أي إنترنت)
    private var localStarts: IntArray? = null
    private var tickerJob: Job? = null
    private var onSurahFinished: (() -> Unit)? = null



    /** بيبدأ سورة من آية معيّنة. لو القارئ مش مدعوم، الحالة بتبقى unsupported. */
    fun start(folder: String, surah: Int, ayahCount: Int, fromIndex: Int, onSurahFinished: (() -> Unit)? = null) {
        stop()
        this.onSurahFinished = onSurahFinished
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

    /**
     * يشغّل سورة محمّلة **كاملة** من الملف المحلي ويمشي بالآية على أوقات الآيات المسجّلة
     * (نفس جدول khatma-ayah-starts.bin اللي المصحف بيستخدمه). مفيش أي إنترنت في المسار ده.
     * لو الأوقات مش مطابقة للملف (حجم البايت أو المدة)، بينادي [onFallback] عشان الهوست
     * يرجع لملفات الآيات بدل ما الآية تزحّط.
     */
    internal fun startLocal(
        file: File,
        timings: OfflineAyahTimings,
        reciterId: String,
        surah: Int,
        ayahCount: Int,
        fromIndex: Int,
        onFallback: () -> Unit,
        onSurahFinished: (() -> Unit)? = null
    ) {
        stop()
        this.onSurahFinished = onSurahFinished
        this.folder = ""
        this.surah = surah
        this.ayahCount = ayahCount
        val index = fromIndex.coerceIn(0, (ayahCount - 1).coerceAtLeast(0))
        val gen = ++generation
        _state.value = TvPlayback(
            index = index,
            playing = true,
            buffering = true,
            cachedAyahs = ayahCount,
            totalAyahs = ayahCount
        )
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
                val duration = runCatching { player.duration }.getOrDefault(0)
                // حماية المطابقة: نفس حجم الملف بالبايت وفرق المدة أقل من ١.٨ ثانية
                val starts = IntArray(ayahCount) { i ->
                    timings.startMs(reciterId, surah, i + 1, file.length(), duration) ?: -1
                }
                if (duration <= 0 || starts.any { it < 0 }) {
                    releasePlayer()
                    _state.value = _state.value.copy(playing = false, buffering = false)
                    onFallback()
                    return@setOnPreparedListener
                }
                localStarts = starts
                seekAndStart(player, starts[index])
                _state.value = _state.value.copy(playing = true, buffering = false, error = null)
                startTicker(gen)
            }
            mp.setOnCompletionListener {
                if (gen != generation) return@setOnCompletionListener
                _state.value = _state.value.copy(playing = false, buffering = false)
                // الملف الكامل خلص = السورة خلصت فعلًا (مش مؤقت)
                onSurahFinished?.invoke()
            }
            mp.setOnErrorListener { _, _, _ ->
                if (gen == generation) {
                    releasePlayer()
                    _state.value = _state.value.copy(playing = false, buffering = false)
                    onFallback()
                }
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            if (gen == generation) {
                releasePlayer()
                _state.value = _state.value.copy(playing = false, buffering = false)
                onFallback()
            }
        }
    }

    private fun seekAndStart(player: MediaPlayer, ms: Int) {
        try {
            if (Build.VERSION.SDK_INT >= 26) player.seekTo(ms.toLong(), MediaPlayer.SEEK_CLOSEST)
            else player.seekTo(ms)
            player.start()
        } catch (_: RuntimeException) { }
    }

    /** بيتابع مكان التشغيل ويحدّث الآية اللي على الشاشة على حسب وقت بدايتها */
    private fun startTicker(gen: Int) {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val starts = localStarts ?: break
                if (gen != generation) break
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                val idx = tvAyahIndexAt(starts, pos)
                if (idx >= 0 && idx != _state.value.index) {
                    _state.value = _state.value.copy(index = idx)
                }
                delay(150)
            }
        }
    }

    private fun seekToLocal(index: Int) {
        val starts = localStarts ?: return
        val mp = mediaPlayer ?: return
        val target = index.coerceIn(0, starts.size - 1)
        _state.value = _state.value.copy(index = target, playing = true, error = null)
        seekAndStart(mp, starts[target])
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
        } else if (folder.isNotBlank() && _state.value.index in 0 until ayahCount) {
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
        if (localStarts != null) seekToLocal(target) else playIndex(target)
    }

    /** الآية اللي قبلها */
    fun previous() {
        if (ayahCount <= 0) return
        val target = (_state.value.index - 1).coerceAtLeast(0)
        if (localStarts != null) seekToLocal(target) else playIndex(target)
    }

    fun seekToIndex(index: Int) {
        if (ayahCount <= 0) return
        val target = index.coerceIn(0, ayahCount - 1)
        if (localStarts != null) seekToLocal(target) else playIndex(target)
    }

    fun stop() {
        generation++
        loadJob?.cancel()
        prefetchJob?.cancel()
        tickerJob?.cancel()
        loadJob = null
        prefetchJob = null
        tickerJob = null
        localStarts = null
        onSurahFinished = null
        releasePlayer()
        _state.value = _state.value.copy(playing = false, buffering = false)
    }

    /** رسالة واضحة على الشاشة (مثلًا: السورة الجاية مش محمّلة) */
    fun notice(text: String) {
        _state.value = _state.value.copy(playing = false, buffering = false, error = text)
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
                else {
                    _state.value = _state.value.copy(playing = false, buffering = false)
                    onSurahFinished?.invoke()
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                if (gen == generation) {
                    releasePlayer()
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
                releasePlayer()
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
