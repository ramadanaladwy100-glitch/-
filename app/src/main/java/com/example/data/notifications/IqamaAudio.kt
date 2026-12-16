package com.example.data.notifications

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import java.io.File
import java.io.InputStream

/** The personal build can import a recording even when no clip is bundled. */
object IqamaAudio {
    data class Source(val label: String, val rawId: Int = 0, val file: File? = null) {
        fun uri(context: Context): Uri? = rawId.takeIf { it != 0 }?.let {
            Uri.parse("android.resource://${context.packageName}/$it")
        }
    }

    fun available(context: Context): Boolean = BuildConfig.ASSISTANT_ENABLED || !BuildConfig.PUBLIC_BUILD && legacy(context) != 0
    fun legacy(context: Context) = context.resources.getIdentifier("iqama_makkah", "raw", context.packageName)

    fun selected(context: Context): Source? {
        if (!available(context)) return null
        NotificationPrefs.iqamaCustomPath(context)?.let { path ->
            val file = File(path)
            if (file.isFile && file.length() > 1000) return Source("ملف من جهازك", file = file)
        }
        val bundledLabel = if (BuildConfig.ASSISTANT_ENABLED) "السديس" else "التسجيل المدمج"
        return legacy(context).takeIf { it != 0 }?.let { Source(bundledLabel, rawId = it) }
    }

    fun importRecording(context: Context, input: InputStream): File {
        check(available(context))
        // Use a fresh file, so replacing this setting never erases an older recording.
        val target = File.createTempFile("iqama-recording-", ".mp3", context.filesDir)
        try {
            input.use { src -> target.outputStream().use { out -> src.copyTo(out) } }
            check(target.length() > 1000)
            NotificationPrefs.setIqamaCustomPath(context, target.absolutePath)
            return target
        } catch (e: Exception) {
            target.delete() // This newly made copy was never assigned to the user.
            throw e
        }
    }
}
