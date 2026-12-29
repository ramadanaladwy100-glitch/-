package com.example.data.notifications

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import java.io.File
import java.io.InputStream

/** The personal build can import a recording even when no clip is bundled. */
object IqamaAudio {
    private const val PREFS = "tarteeli_iqama"
    const val DEFAULT_ID = "sudais"

    /**
     * تسجيلات الإقامة المدمجة: المعرّف، الاسم اللي يظهر للمستخدم، واسم المورد في res/raw.
     * السديس هو الافتراضي دايمًا.
     */
    private val BUNDLED = listOf(
        Triple("sudais", "السديس", "iqama_sudais"),
        Triple("husary2", "الحصري ٢", "iqama_husary2"),
        Triple("husary1", "الحصري ١", "iqama_husary1"),
        Triple("makkah", "إقامة مكة", "iqama_makkah_hrm"),
        Triple("madinah", "إقامة المدينة", "iqama_madinah_hrm"),
        Triple("almulla", "علي الملا", "iqama_almulla"),
        Triple("yousef", "يوسف بن نوح (قصيرة)", "iqama_yousef"),
        Triple("afasy", "العفاسي (قصيرة)", "iqama_afasy")
    )

    data class Source(val label: String, val rawId: Int = 0, val file: File? = null) {
        fun uri(context: Context): Uri? = rawId.takeIf { it != 0 }?.let {
            Uri.parse("android.resource://${context.packageName}/$it")
        }
    }

    private fun raw(context: Context, name: String) =
        context.resources.getIdentifier(name, "raw", context.packageName)

    /** مورد السديس: الاسم الجديد، ومعاه الاسم القديم للتوافق. */
    fun legacy(context: Context): Int =
        raw(context, "iqama_sudais").takeIf { it != 0 } ?: raw(context, "iqama_makkah")

    fun husary(context: Context): Int = raw(context, "iqama_husary2")

    private fun idForRaw(context: Context, resId: Int): String? =
        BUNDLED.firstOrNull { raw(context, it.third) == resId }?.first

    /** هل يوجد أي تسجيل إقامة مدمج داخل التطبيق فعلاً؟ */
    fun hasBundled(context: Context): Boolean =
        BUNDLED.any { raw(context, it.third) != 0 } || legacy(context) != 0

    /** هل يوجد ملف إقامة مخصص استورده المستخدم من جهازه؟ */
    fun hasCustomFile(context: Context): Boolean {
        val path = NotificationPrefs.iqamaCustomPath(context) ?: return false
        val file = File(path)
        return file.isFile && file.length() > 1000
    }

    /** الإقامة متاحة دائماً: سواء بتسجيل مدمج أو ملف من الجهاز أو نغمة تنبيه قياسية. */
    fun available(context: Context): Boolean =
        BuildConfig.ASSISTANT_ENABLED || hasBundled(context) || hasCustomFile(context)

    /** هل يمكن جدولة الإقامة الآن (ملف صوتي أو نغمة تنبيه احتياطية مفعّلة)؟ */
    fun canSchedule(context: Context): Boolean =
        selected(context) != null || NotificationPrefs.iqamaFallbackToneEnabled(context)

    /** التسجيلات المدمجة المتاحة فعلاً في النسخة دي. */
    fun bundledOptions(context: Context): List<Pair<String, String>> = buildList {
        BUNDLED.forEach { (id, title, name) ->
            if (raw(context, name) != 0) add(id to title)
        }
        // نسخة قديمة فيها السديس باسم iqama_makkah فقط
        if (none { it.first == DEFAULT_ID } && legacy(context) != 0) add(DEFAULT_ID to "السديس")
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** اختيار المستخدم من التسجيلات المدمجة؛ الافتراضي السديس. */
    fun bundledChoice(context: Context): String {
        val saved = prefs(context).getString("bundled", DEFAULT_ID) ?: DEFAULT_ID
        val available = bundledOptions(context).map { it.first }
        return if (saved in available) saved else (available.firstOrNull() ?: DEFAULT_ID)
    }

    fun setBundledChoice(context: Context, id: String) {
        prefs(context).edit().putString("bundled", id).apply()
        // اختيار تسجيل مدمج يلغي ملف المستخدم عشان الاختيار يبان فورًا
        NotificationPrefs.setIqamaCustomPath(context, null)
    }

    fun selected(context: Context): Source? {
        NotificationPrefs.iqamaCustomPath(context)?.let { path ->
            val file = File(path)
            if (file.isFile && file.length() > 1000) return Source("ملف من جهازك", file = file)
        }
        val choice = bundledChoice(context)
        BUNDLED.firstOrNull { it.first == choice }?.let { (_, title, name) ->
            val res = raw(context, name)
            if (res != 0) return Source(title, rawId = res)
        }
        legacy(context).takeIf { it != 0 }?.let { return Source("السديس", rawId = it) }
        return bundledOptions(context).firstOrNull()?.let { (id, title) ->
            val name = BUNDLED.firstOrNull { it.first == id }?.third ?: return null
            val res = raw(context, name)
            if (res != 0) Source(title, rawId = res) else null
        }
    }

    fun importRecording(context: Context, input: InputStream): File {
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
