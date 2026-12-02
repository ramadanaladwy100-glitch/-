package com.example.data.download

import android.content.Context
import com.example.data.model.Reciter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

class SurahDownloadManager(private val context: Context) {

    private val client = OkHttpClient()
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
        return File(dir, String.format("%03d.mp3", surahNumber))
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
        val inProgress = _statuses.value.filterValues { it is SurahDownloadStatus.Downloading }
        _statuses.value = inProgress + downloaded
    }

    fun status(reciterId: String, surahNumber: Int): SurahDownloadStatus =
        _statuses.value[key(reciterId, surahNumber)]
            ?: if (isDownloaded(reciterId, surahNumber)) SurahDownloadStatus.Downloaded else SurahDownloadStatus.NotDownloaded

    fun download(reciter: Reciter, surahNumber: Int) {
        val k = key(reciter.id, surahNumber)
        if (_statuses.value[k] is SurahDownloadStatus.Downloading) return
        if (isDownloaded(reciter.id, surahNumber)) {
            _statuses.value = _statuses.value + (k to SurahDownloadStatus.Downloaded)
            return
        }
        rememberName(reciter)
        _statuses.value = _statuses.value + (k to SurahDownloadStatus.Downloading(0f))
        scope.launch {
            try {
                val url = "${reciter.serverUrl}${String.format("%03d", surahNumber)}.mp3"
                val target = localFile(reciter.id, surahNumber)
                target.parentFile?.mkdirs()
                val tmp = File(target.parentFile, target.name + ".part")
                client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    if (!response.isSuccessful) throw java.io.IOException("HTTP ${response.code}")
                    val body = response.body ?: throw java.io.IOException("empty body")
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        tmp.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var downloadedBytes = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                if (total > 0) {
                                    _statuses.value = _statuses.value +
                                        (k to SurahDownloadStatus.Downloading((downloadedBytes.toFloat() / total).coerceIn(0f, 1f)))
                                }
                            }
                        }
                    }
                }
                if (tmp.renameTo(target)) {
                    _statuses.value = _statuses.value + (k to SurahDownloadStatus.Downloaded)
                } else {
                    throw java.io.IOException("rename failed")
                }
            } catch (e: Exception) {
                _statuses.value = _statuses.value + (k to SurahDownloadStatus.Failed(e.message ?: "خطأ غير معروف"))
            }
        }
    }

    fun delete(reciterId: String, surahNumber: Int) {
        localFile(reciterId, surahNumber).delete()
        _statuses.value = _statuses.value + (key(reciterId, surahNumber) to SurahDownloadStatus.NotDownloaded)
    }
}
