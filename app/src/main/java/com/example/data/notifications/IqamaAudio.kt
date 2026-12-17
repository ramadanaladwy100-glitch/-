package com.example.data.notifications

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import java.io.File
import java.io.InputStream

/** The personal build can import a recording even when no clip is bundled. */
object IqamaAudio {
    const val BUNDLED_SUDAIS = "sudais"
    const val BUNDLED_HUSARY = "husary"
    private const val PREFS = "tarteeli_iqama"

    data class Source(val label: String, val rawId: Int = 0, val file: File? = null) {
        fun uri(context: Context): Uri? = rawId.takeIf { it != 0 }?.let {
            Uri.parse("android.resource://${context.packageName}/$it")
        }
    }

    /** الإقامة متاحة في أي نسخة فيها تسجيل مدمج (بقرار المستخدم: السديس والحصري في النسختين). */
    fun available(context: Context): Boolean =
        BuildConfig.ASSISTANT_ENABLED || legacy(context) != 0 || husary(context) != 0
    fun legacy(context: Context) = context.resources.getIdentifier("iqama_makkah", "raw", context.packageName)
    fun husary(context: Context) = context.resources.getIdentifier("iqama_husary", "raw", context.packageName)

    /** التسجيلات المدمجة المتاحة في النسخة دي، بالترتيب. */
    fun bundledOptions(context: Context): List<Pair<String, String>> = buildList {
        if (legacy(context) != 0) add(BUNDLED_SUDAIS to "السديس")
        if (husary(context) != 0) add(BUNDLED_HUSARY to "الحصري")
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** اختيار المستخدم من التسجيلات المدمجة؛ الافتراضي السديس. */
    fun bundledChoice(context: Context): String {
        val saved = prefs(context).getString("bundled", BUNDLED_SUDAIS) ?: BUNDLED_SUDAIS
        return if (saved == BUNDLED_HUSARY && husary(context) != 0) BUNDLED_HUSARY else BUNDLED_SUDAIS
    }

    fun setBundledChoice(context: Context, id: String) {
        prefs(context).edit().putString("bundled", id).apply()
        // اختيار تسجيل مدمج يلغي ملف المستخدم عشان الاختيار يبان فورًا
        NotificationPrefs.setIqamaCustomPath(context, null)
    }

    fun selected(context: Context): Source? {
        if (!available(context)) return null
        NotificationPrefs.iqamaCustomPath(context)?.let { path ->
            val file = File(path)
            if (file.isFile && file.length() > 1000) return Source("ملف من جهازك", file = file)
        }
        val choice = bundledChoice(context)
        if (choice == BUNDLED_HUSARY) {
            husary(context).takeIf { it != 0 }?.let { return Source("الحصري", rawId = it) }
        }
        legacy(context).takeIf { it != 0 }?.let { return Source("السديس", rawId = it) }
        return husary(context).takeIf { it != 0 }?.let { Source("الحصري", rawId = it) }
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
