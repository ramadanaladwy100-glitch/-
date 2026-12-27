package com.example.data.download

import android.content.Context
import com.example.data.model.Reciter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

sealed class SurahDownloadStatus {
    object NotDownloaded : SurahDownloadStatus()
    data class Downloading(val progress: Float) : SurahDownloadStatus()
    object Downloaded : SurahDownloadStatus()
    data class Failed(val message: String) : SurahDownloadStatus()
}

data class DownloadedSurah(val reciterId: String, val reciterName: String, val surahNumber: Int, val path: String, val sizeBytes: Long)

class SurahDownloadManager private constructor(private val context: Context) {
    companion object {
        @Volatile private var instance: SurahDownloadManager? = null
        fun get(context: Context): SurahDownloadManager = instance ?: synchronized(this) {
            instance ?: SurahDownloadManager(context.applicationContext).also { instance = it }
        }
    }
    private val locks = java.util.concurrent.ConcurrentHashMap<String, Mutex>()
    private val activeCalls = java.util.concurrent.ConcurrentHashMap<String, okhttp3.Call>()
    fun stopBatchFile(reciterId: String) { activeCalls.remove(reciterId)?.cancel() }
    fun remainingBytes(reciterId: String, sizes: List<Long>): Long = sizes.mapIndexed { i, size ->
        if (isDownloaded(reciterId, i + 1)) 0L else size
    }.sum()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _statuses = MutableStateFlow<Map<String, SurahDownloadStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, SurahDownloadStatus>> = _statuses.asStateFlow()

    private val namePrefs by lazy { context.getSharedPreferences("surah_dl_names", Context.MODE_PRIVATE) }
    private fun rememberName(r: Reciter) {
        val label = if (r.riwayah.isNotBlank() && r.riwayah != "حفص عن عاصم") "${r.name} (${r.riwayah})" else r.name
        namePrefs.edit().putString(r.id, label).apply()
    }
    fun savedName(reciterId: String): String? = namePrefs.getString(reciterId, null)

    /** كل السور المحمّلة لكل القرّاء، من الملفات نفسها، تعمل بدون إنترنت */
    fun listDownloaded(nameFor: (String) -> String?): List<DownloadedSurah> {
        val out = mutableListOf<DownloadedSurah>()
        File(context.filesDir, "surah_audio").listFiles()?.forEach { dir ->
            if (!dir.isDirectory) return@forEach
            val rname = savedName(dir.name) ?: nameFor(dir.name) ?: dir.name
            dir.listFiles()?.forEach { f ->
                val n = f.nameWithoutExtension.toIntOrNull()
                if (f.isFile && f.extension == "mp3" && n != null && f.length() > 0) {
                    out.add(DownloadedSurah(dir.name, rname, n, f.absolutePath, f.length()))
                }
            }
        }
        return out.sortedWith(compareBy({ it.reciterName }, { it.surahNumber }))
    }

    private fun key(reciterId: String, surahNumber: Int) = "${reciterId}_$surahNumber"

    fun localFile(reciterId: String, surahNumber: Int): File {
        val dir = File(context.filesDir, "surah_audio/$reciterId")
        return File(dir, String.format(java.util.Locale.ROOT, "%03d.mp3", surahNumber))
    }

    fun isDownloaded(reciterId: String, surahNumber: Int): Boolean =
        localFile(reciterId, surahNumber).let { it.exists() && it.length() > 0 }

    fun refresh() {
        val downloaded = HashMap<String, SurahDownloadStatus>()
        val root = File(context.filesDir, "surah_audio")
        root.listFiles()?.forEach { reciterDir ->
            if (reciterDir.isDirectory) {
                reciterDir.listFiles()?.forEach { f ->
                    val num = f.nameWithoutExtension.toIntOrNull()
                    if (f.isFile && f.extension == "mp3" && num != null && f.length() > 0) {
                        downloaded[key(reciterDir.name, num)] = SurahDownloadStatus.Downloaded
                    }
                }
            }
        }
        _statuses.update { map -> map.filterValues { it is SurahDownloadStatus.Downloading || it is SurahDownloadStatus.Failed } + downloaded }
    }

    fun status(reciterId: String, surahNumber: Int): SurahDownloadStatus =
        _statuses.value[key(reciterId, surahNumber)]
            ?: if (isDownloaded(reciterId, surahNumber)) SurahDownloadStatus.Downloaded else SurahDownloadStatus.NotDownloaded

    fun download(reciter: Reciter, surahNumber: Int) {
        scope.launch { try { fetch(reciter, surahNumber) } catch (_: IOException) {} }
    }

    internal suspend fun fetch(
        reciter: Reciter,
        surahNumber: Int,
        paused: () -> Boolean = { false },
        fromBatch: Boolean = false
    ) {
        val k = key(reciter.id, surahNumber)
        locks.computeIfAbsent(k) { Mutex() }.withLock {
            if (paused()) throw IOException("paused")
            if (isDownloaded(reciter.id, surahNumber)) {
                _statuses.update { it + (k to SurahDownloadStatus.Downloaded) }
                return@withLock
            }
            rememberName(reciter)
            _statuses.update { it + (k to SurahDownloadStatus.Downloading(0f)) }
            val target = localFile(reciter.id, surahNumber)
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, target.name + ".part")
            try {
                val url = reciter.serverUrl + String.format(java.util.Locale.ROOT, "%03d.mp3", surahNumber)
                val call = client.newCall(Request.Builder().url(url).build())
                if (fromBatch) activeCalls[reciter.id] = call
                if (paused()) throw IOException("paused")
                call.execute().use { response ->
                    if (!response.isSuccessful) throw HttpDownloadException(response.code)
                    val body = response.body ?: throw IOException("empty body")
                    val total = body.contentLength()
                    if (total > 0 && total > context.filesDir.usableSpace) throw DownloadSpaceException()
                    var bytes = 0L
                    var lastPercent = -1
                    body.byteStream().use { input ->
                        tmp.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                if (paused()) throw IOException("paused")
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                bytes += read
                                val pc = if (total > 0) (100 * bytes / total).toInt().coerceIn(0, 100) else -1
                                if (pc != lastPercent) {
                                    lastPercent = pc
                                    _statuses.update { it + (k to SurahDownloadStatus.Downloading(pc / 100f)) }
                                }
                            }
                        }
                    }
                    if (bytes == 0L || (total >= 0 && bytes != total)) throw IOException("incomplete")
                }
                if (paused()) throw IOException("paused")
                if (target.exists() && target.length() == 0L) target.delete()
                if (!tmp.renameTo(target)) {
                    try {
                        tmp.copyTo(target, overwrite = true)
                        tmp.delete()
                    } catch (copyErr: IOException) {
                        throw IOException("rename failed", copyErr)
                    }
                }
                _statuses.update { it + (k to SurahDownloadStatus.Downloaded) }
            } catch (e: IOException) {
                tmp.delete()
                _statuses.update { it + (k to if (paused()) SurahDownloadStatus.NotDownloaded else SurahDownloadStatus.Failed(e.message ?: "تعذر التنزيل")) }
                throw e
            } finally {
                if (fromBatch) activeCalls.remove(reciter.id)
            }
        }
    }

    fun delete(reciterId: String, surahNumber: Int) {
        localFile(reciterId, surahNumber).delete()
        _statuses.update { it + (key(reciterId, surahNumber) to SurahDownloadStatus.NotDownloaded) }
    }
}

internal class HttpDownloadException(val code: Int) : IOException("HTTP $code")
internal class DownloadSpaceException : IOException("المساحة مش كفاية")
