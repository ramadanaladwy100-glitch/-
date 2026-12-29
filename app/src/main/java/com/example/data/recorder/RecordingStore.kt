package com.example.data.recorder

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Recording(
    val id: String,
    val title: String,
    val path: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAt: Long,
    val sampleRate: Int = WavTools.SAMPLE_RATE,
    val presetLabel: String = "",
    val hasRawMaster: Boolean = false
)

data class PreviewBundle(
    val rawFile: File,
    val enhancedFile: File,
    val result: ProcessingResult,
    val rawWaveform: List<Float>,
    val enhancedWaveform: List<Float>
)

/**
 * Keeps the user's recordings strictly local on the phone (zero cloud upload, zero subscriptions):
 * - Mastered WAV in files/recordings/<id>.wav
 * - Untouched original RAW WAV in files/recordings/raw/<id>.wav (enables A/B compare & re-mastering)
 * - Titles and preset metadata stored in SharedPreferences.
 */
class RecordingStore(private val context: Context) {

    private val prefs by lazy { context.getSharedPreferences("recording_titles", Context.MODE_PRIVATE) }

    private fun root(): File = File(context.filesDir, "recordings").apply { mkdirs() }
    fun rawDir(): File = File(root(), "raw").apply { mkdirs() }
    fun previewDir(): File = File(context.cacheDir, "rec_preview").apply { mkdirs() }

    private fun rawForId(id: String): File = File(rawDir(), "$id.wav")

    private fun defaultTitle(file: File): String {
        val fmt = SimpleDateFormat("d MMM yyyy - h:mm a", Locale("ar", "EG"))
        return "تسجيل " + fmt.format(Date(file.lastModified()))
    }

    fun list(): List<Recording> {
        val files = root().listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && it.extension.equals("wav", true) }
            .map { f ->
                val id = f.nameWithoutExtension
                val info = WavTools.parseInfo(f)
                val rawLinked = rawFileFor(id)
                Recording(
                    id = id,
                    title = prefs.getString(id, null) ?: defaultTitle(f),
                    path = f.absolutePath,
                    durationMs = info?.durationMs ?: WavTools.durationMs(f),
                    sizeBytes = f.length(),
                    createdAt = f.lastModified(),
                    sampleRate = info?.sampleRate ?: WavTools.SAMPLE_RATE,
                    presetLabel = prefs.getString("${id}_preset", null) ?: "",
                    hasRawMaster = rawLinked != null && rawLinked.exists()
                )
            }
            .sortedByDescending { it.createdAt }
    }

    fun rawFileFor(id: String): File? {
        val linkedPath = prefs.getString("${id}_raw", null)
        if (!linkedPath.isNullOrBlank()) {
            val f = File(linkedPath)
            if (f.exists()) return f
        }
        val direct = rawForId(id)
        return if (direct.exists()) direct else null
    }

    /** Backwards-compatible default save (mosque reverb). */
    fun save(raw: File, wet: Float, title: String): Recording? =
        saveWithPreset(raw, wet, AcousticPreset.MOSQUE, title)

    /** Backwards-compatible preset save. */
    fun saveWithPreset(raw: File, wet: Float, preset: AcousticPreset, title: String): Recording? {
        val mapped = preset.toRecitationPreset()
        val settings = mapped.toDefaultSettings().copy(
            enhanceEnabled = preset != AcousticPreset.CLEAN,
            reverbEnabled = preset != AcousticPreset.CLEAN && wet > 0.01f,
            reverbAmount = wet.coerceIn(0f, 1f),
            denoiseEnabled = false
        )
        return saveWithSettings(raw, settings, title)?.first
    }

    /** Applies the full studio DSP pipeline and saves high-quality WAV while keeping the raw master. */
    fun saveWithSettings(
        raw: File,
        settings: QuranAudioSettings,
        title: String,
        existingId: String? = null
    ): Pair<Recording, ProcessingResult>? {
        val (samples, sr) = WavTools.readPcmWithInfo(raw)
        if (samples.isEmpty()) return null
        val result = QuranAudioDspEngine.processWithReport(
            input = samples,
            sampleRate = sr,
            settings = settings,
            appendReverbTail = settings.reverbEnabled && !settings.isBypass
        )
        val id = existingId ?: ("rec_" + System.currentTimeMillis())
        val out = File(root(), "$id.wav")
        WavTools.writeWav(out, result.samples, sampleRate = sr)

        // Ensure raw master is preserved cleanly for future re-mastering / A/B compare
        val rawMaster = rawForId(id)
        if (raw.absolutePath != rawMaster.absolutePath) {
            try {
                if (!rawMaster.exists()) raw.copyTo(rawMaster, overwrite = true)
            } catch (_: Throwable) {}
        }

        val name = title.trim().ifBlank { prefs.getString(id, null) ?: defaultTitle(out) }
        val presetLabel = if (!settings.enhanceEnabled) {
            RecitationPreset.NATURAL_RAW.label
        } else {
            settings.preset.label
        }
        prefs.edit()
            .putString(id, name)
            .putString("${id}_preset", presetLabel)
            .putString("${id}_raw", rawMaster.absolutePath)
            .apply()

        val rec = Recording(
            id = id,
            title = name,
            path = out.absolutePath,
            durationMs = WavTools.durationMs(out),
            sizeBytes = out.length(),
            createdAt = out.lastModified(),
            sampleRate = sr,
            presetLabel = presetLabel,
            hasRawMaster = rawMaster.exists()
        )
        return rec to result
    }

    fun rename(id: String, title: String) {
        val name = title.trim()
        if (name.isBlank()) return
        prefs.edit().putString(id, name).apply()
    }

    fun delete(recording: Recording) {
        try { File(recording.path).delete() } catch (_: Throwable) {}
        try {
            val linked = prefs.getString("${recording.id}_raw", null)
            if (linked != null) File(linked).delete()
            rawForId(recording.id).delete()
        } catch (_: Throwable) {}
        prefs.edit()
            .remove(recording.id)
            .remove("${recording.id}_preset")
            .remove("${recording.id}_raw")
            .apply()
    }

    fun titleFor(id: String): String? = prefs.getString(id, null)

    /** Backwards-compatible preview helper. */
    fun preview(raw: File, wet: Float, seconds: Int = 12): File? =
        previewWithPreset(raw, wet, AcousticPreset.MOSQUE, seconds)

    fun previewWithPreset(raw: File, wet: Float, preset: AcousticPreset, seconds: Int = 12): File? {
        val (head, sr) = WavTools.readPcmWithInfo(raw, WavTools.SAMPLE_RATE * seconds)
        if (head.isEmpty()) return null
        val out = File(previewDir(), "preview.wav")
        WavTools.writeWav(out, ReverbProcessor.processPreset(head, wet, preset, sampleRate = sr), sampleRate = sr)
        return out
    }

    /**
     * Generates a synchronized A/B preview pair (untouched raw + full studio processed WAV)
     * together with measured signal statistics and waveform envelopes.
     */
    fun buildPreviewBundle(
        raw: File,
        settings: QuranAudioSettings,
        maxSeconds: Int = 60
    ): PreviewBundle? {
        val sr = WavTools.sampleRateOf(raw)
        val maxSamples = (sr * maxSeconds).coerceAtLeast(sr * 5)
        val samples = WavTools.readPcm(raw, maxSamples)
        if (samples.isEmpty()) return null

        val result = QuranAudioDspEngine.processWithReport(
            input = samples,
            sampleRate = sr,
            settings = settings,
            appendReverbTail = settings.reverbEnabled && !settings.isBypass
        )
        val dir = previewDir()
        val rawOut = File(dir, "ab_raw.wav")
        val enhOut = File(dir, "ab_enhanced.wav")
        // Write raw copy padded with equal silence if reverb tail was appended so durations match cleanly
        val rawDisplay = if (result.tailFramesAdded > 0) {
            ShortArray(result.samples.size).also { samples.copyInto(it) }
        } else samples
        WavTools.writeWav(rawOut, rawDisplay, sampleRate = sr)
        WavTools.writeWav(enhOut, result.samples, sampleRate = sr)

        return PreviewBundle(
            rawFile = rawOut,
            enhancedFile = enhOut,
            result = result,
            rawWaveform = WavTools.waveformEnvelope(samples, 64),
            enhancedWaveform = WavTools.waveformEnvelope(result.samples, 64)
        )
    }
}
