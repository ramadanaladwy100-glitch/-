package com.example.data.adhan

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class CustomAdhanVoice(
    val id: String, // "file:<key>"
    val title: String,
    val path: String
)

sealed class AdhanDownloadStatus {
    object NotDownloaded : AdhanDownloadStatus()
    data class Downloading(val progress: Float) : AdhanDownloadStatus()
    object Downloaded : AdhanDownloadStatus()
    data class Failed(val message: String) : AdhanDownloadStatus()
}

/**
 * أصوات أذان مخصصة: ملفات يختارها المستخدم من موبايله أو يحمّلها من الإنترنت.
 * تُخزن الملفات داخل مساحة التطبيق وتُحفظ القائمة في SharedPreferences.
 */
class AdhanVoiceManager(private val context: Context) {

    private val client = OkHttpClient()
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _customVoices = MutableStateFlow(loadCustomVoices(context))
    val customVoices: StateFlow<List<CustomAdhanVoice>> = _customVoices.asStateFlow()

    private val _statuses = MutableStateFlow<Map<String, AdhanDownloadStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, AdhanDownloadStatus>> = _statuses.asStateFlow()

    init {
        // أي أذان اكتمل تحميله في جلسة سابقة دون أن يسجَّل في القائمة يظهر في المنتقي
        registerOrphanDownloads()
    }

    private fun registerOrphanDownloads() {
        val all = AdhanProvider.egyptianAdhan + AdhanProvider.worldAdhan
        val cur = _customVoices.value.toMutableList()
        var changed = false
        all.forEach { item ->
            if (isDownloaded(item.id) && cur.none { it.id == voiceIdFor(item.id) }) {
                cur.add(CustomAdhanVoice(voiceIdFor(item.id), item.title, localFile(item.id).absolutePath))
                changed = true
            }
        }
        if (changed) saveVoices(cur)
    }

    private fun dir(): File = File(context.filesDir, "adhan_voices").apply { mkdirs() }

    private fun saveVoices(list: List<CustomAdhanVoice>) {
        val arr = JSONArray()
        list.forEach { v ->
            arr.put(JSONObject().put("id", v.id).put("title", v.title).put("path", v.path))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("voices", arr.toString()).apply()
        _customVoices.value = list
    }

    fun addFromUri(uri: Uri, displayName: String?): CustomAdhanVoice? {
        return try {
            val key = UUID.randomUUID().toString().substring(0, 8)
            val target = File(dir(), "$key.mp3")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (target.length() == 0L) {
                target.delete()
                return null
            }
            val title = displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                ?: "أذان من الموبايل"
            val voice = CustomAdhanVoice("file:$key", title, target.absolutePath)
            saveVoices(_customVoices.value + voice)
            voice
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun remove(id: String) {
        val v = _customVoices.value.firstOrNull { it.id == id } ?: return
        try { File(v.path).delete() } catch (_: Exception) {}
        saveVoices(_customVoices.value.filter { it.id != id })
    }

    fun localFile(adhanId: String): File = File(dir(), "dl_$adhanId.mp3")

    fun voiceIdFor(adhanId: String): String = "file:dl_$adhanId"

    fun isDownloaded(adhanId: String): Boolean =
        localFile(adhanId).let { it.exists() && it.length() > 0 }

    fun status(adhanId: String): AdhanDownloadStatus =
        _statuses.value[adhanId]
            ?: if (isDownloaded(adhanId)) AdhanDownloadStatus.Downloaded else AdhanDownloadStatus.NotDownloaded

    fun download(item: AdhanItem) {
        if (_statuses.value[item.id] is AdhanDownloadStatus.Downloading) return
        if (isDownloaded(item.id)) {
            registerDownloaded(item)
            return
        }
        _statuses.value = _statuses.value + (item.id to AdhanDownloadStatus.Downloading(0f))
        scope.launch {
            val target = localFile(item.id)
            val tmp = File(target.parentFile, target.name + ".part")
            try {
                client.newCall(Request.Builder().url(item.audioUrl).build()).execute().use { response ->
                    if (!response.isSuccessful) throw java.io.IOException("HTTP ${response.code}")
                    val body = response.body ?: throw java.io.IOException("empty body")
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        tmp.outputStream().use { output ->
                            val buf = ByteArray(64 * 1024)
                            var read: Int
                            var done = 0L
                            while (input.read(buf).also { read = it } != -1) {
                                output.write(buf, 0, read)
                                done += read
                                if (total > 0) {
                                    _statuses.value = _statuses.value +
                                        (item.id to AdhanDownloadStatus.Downloading(done.toFloat() / total))
                                }
                            }
                        }
                    }
                }
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                registerDownloaded(item)
            } catch (e: Exception) {
                e.printStackTrace()
                try { tmp.delete() } catch (_: Exception) {}
                _statuses.value = _statuses.value + (item.id to AdhanDownloadStatus.Failed(e.message ?: "خطأ في التحميل"))
            }
        }
    }

    private fun registerDownloaded(item: AdhanItem) {
        _statuses.value = _statuses.value + (item.id to AdhanDownloadStatus.Downloaded)
        val vid = voiceIdFor(item.id)
        if (_customVoices.value.none { it.id == vid }) {
            saveVoices(_customVoices.value + CustomAdhanVoice(vid, item.title, localFile(item.id).absolutePath))
        }
    }

    companion object {
        private const val PREFS = "tarteeli_adhan_voices"

        fun loadCustomVoices(context: Context): List<CustomAdhanVoice> {
            return try {
                val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString("voices", "[]") ?: "[]"
                val arr = JSONArray(json)
                val out = mutableListOf<CustomAdhanVoice>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val f = File(o.getString("path"))
                    if (f.exists() && f.length() > 0) {
                        out.add(CustomAdhanVoice(o.getString("id"), o.getString("title"), f.absolutePath))
                    }
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
