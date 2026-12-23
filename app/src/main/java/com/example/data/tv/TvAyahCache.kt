package com.example.data.tv

import android.content.Context
import com.example.data.audio.AyahReciters
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ملفات الآيات اللي وضع التلفزيون بيشغّل منها.
 *
 * كل آية ملفها لوحدها (everyayah)، وبننزّلها مرة واحدة للسورة كلها وبنخزّنها على الجهاز،
 * فبعد أول مرة السورة بتشتغل أوفلاين تمامًا. الحجم قريب من ملف السورة الواحد لأن نفس
 * البِت ريت تقريبًا. لو القارئ مش من القراء اللي عندهم ملفات آية-آية، الدالة بترجّع null
 * ووضع التلفزيون بيعرض النص من غير تمييز آية (مفيش مزامنة وهمية).
 */
class TvAyahCache(private val context: Context) {

    private val root: File get() = File(context.filesDir, "tv_ayah")

    /** مجلد السورة: tv_ayah/<folder>/<surah>/ */
    fun surahDir(folder: String, surah: Int): File =
        File(File(root, folder), String.format(java.util.Locale.ROOT, "%03d", surah))

    fun ayahFile(folder: String, surah: Int, ayah: Int): File =
        File(surahDir(folder, surah), String.format(java.util.Locale.ROOT, "%03d.mp3", ayah))

    fun isCached(folder: String, surah: Int, ayah: Int): Boolean =
        ayahFile(folder, surah, ayah).let { it.isFile && it.length() > 0L }

    /** عدد الآيات المحمّلة من السورة */
    fun cachedCount(folder: String, surah: Int, ayahCount: Int): Int =
        (1..ayahCount).count { isCached(folder, surah, it) }

    fun bytesFor(folder: String, surah: Int): Long =
        surahDir(folder, surah).listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun deleteSurah(folder: String, surah: Int) {
        surahDir(folder, surah).deleteRecursively()
    }

    fun deleteAll() {
        root.deleteRecursively()
    }

    /**
     * بتتأكد إن ملف الآية موجود على الجهاز، وبتنزّله لو مش موجود.
     * بترجّع الملف، أو null لو القارئ مش مدعوم أو التنزيل فشل.
     */
    suspend fun ensure(folder: String, surah: Int, ayah: Int): File? = withContext(Dispatchers.IO) {
        val target = ayahFile(folder, surah, ayah)
        if (target.isFile && target.length() > 0L) return@withContext target
        val url = AyahReciters.url(folder, surah, ayah)
        var attempt = 0
        while (attempt < RETRIES) {
            attempt++
            val part = File(target.parentFile, target.name + ".part")
            try {
                target.parentFile?.mkdirs()
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 25000
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) throw java.io.IOException("HTTP $code")
                    conn.inputStream.use { input ->
                        part.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
                    }
                } finally {
                    conn.disconnect()
                }
                if (part.length() <= 0L) throw java.io.IOException("empty file")
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                if (target.length() > 0L) return@withContext target
            } catch (e: Exception) {
                part.delete()
                if (attempt >= RETRIES) return@withContext null
                kotlinx.coroutines.delay(400L * attempt)
            }
        }
        null
    }

    /** بتنزّل كل آيات السورة بالترتيب، وبتنادي [onProgress] بعد كل آية */
    suspend fun ensureSurah(
        folder: String,
        surah: Int,
        ayahCount: Int,
        from: Int = 1,
        onProgress: (downloaded: Int) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        var done = cachedCount(folder, surah, ayahCount)
        onProgress(done)
        for (a in from..ayahCount) {
            if (isCached(folder, surah, a)) continue
            if (ensure(folder, surah, a) == null) return@withContext false
            done++
            onProgress(done)
        }
        true
    }

    private companion object {
        const val RETRIES = 3
    }
}
