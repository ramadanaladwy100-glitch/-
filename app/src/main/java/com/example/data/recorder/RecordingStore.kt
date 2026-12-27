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
    val createdAt: Long
)

/**
 * Keeps the user's own recordings on the phone only: the processed WAV in files/recordings and
 * the untouched original in files/recordings/raw. Titles live in SharedPreferences. Deleting one
 * is only ever started by the user, and only removes that one file.
 */
class RecordingStore(private val context: Context) {

    private val prefs by lazy { context.getSharedPreferences("recording_titles", Context.MODE_PRIVATE) }

    private fun root(): File = File(context.filesDir, "recordings").apply { mkdirs() }
    fun rawDir(): File = File(root(), "raw").apply { mkdirs() }
    fun previewDir(): File = File(context.cacheDir, "rec_preview").apply { mkdirs() }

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
                Recording(
                    id = id,
                    title = prefs.getString(id, null) ?: defaultTitle(f),
                    path = f.absolutePath,
                    durationMs = WavTools.durationMs(f),
                    sizeBytes = f.length(),
                    createdAt = f.lastModified()
                )
            }
            .sortedByDescending { it.createdAt }
    }

    /** Applies the reverb the user chose and stores the result; the raw file stays as it is. */
    fun save(raw: File, wet: Float, title: String): Recording? =
        saveWithPreset(raw, wet, AcousticPreset.MOSQUE, title)

    /** Applies the selected recitation acoustic preset and stores the processed recording. */
    fun saveWithPreset(raw: File, wet: Float, preset: AcousticPreset, title: String): Recording? {
        val samples = WavTools.readPcm(raw)
        if (samples.isEmpty()) return null
        val processed = ReverbProcessor.processPreset(samples, wet, preset)
        val id = "rec_" + System.currentTimeMillis()
        val out = File(root(), "$id.wav")
        WavTools.writeWav(out, processed)
        val name = title.trim().ifBlank { defaultTitle(out) }
        prefs.edit().putString(id, name).apply()
        return Recording(id, name, out.absolutePath, WavTools.durationMs(out), out.length(), out.lastModified())
    }

    fun rename(id: String, title: String) {
        val name = title.trim()
        if (name.isBlank()) return
        prefs.edit().putString(id, name).apply()
    }

    fun delete(recording: Recording) {
        try { File(recording.path).delete() } catch (_: Throwable) {}
        prefs.edit().remove(recording.id).apply()
    }

    fun titleFor(id: String): String? = prefs.getString(id, null)

    /** Processes the first [seconds] of the raw file into the cache so the user can hear the reverb. */
    fun preview(raw: File, wet: Float, seconds: Int = 12): File? =
        previewWithPreset(raw, wet, AcousticPreset.MOSQUE, seconds)

    fun previewWithPreset(raw: File, wet: Float, preset: AcousticPreset, seconds: Int = 12): File? {
        val head = WavTools.head(raw, WavTools.SAMPLE_RATE * seconds)
        if (head.isEmpty()) return null
        val out = File(previewDir(), "preview.wav")
        WavTools.writeWav(out, ReverbProcessor.processPreset(head, wet, preset))
        return out
    }
}
