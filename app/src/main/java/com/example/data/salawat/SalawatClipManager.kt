package com.example.data.salawat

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
import com.example.data.notifications.SalawatPrefs
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class CustomSalawatClip(
    val id: String, // "file:<key>"
    val title: String,
    val path: String
)

sealed class SalawatDownloadStatus {
    object NotDownloaded : SalawatDownloadStatus()
    data class Downloading(val progress: Float) : SalawatDownloadStatus()
    object Downloaded : SalawatDownloadStatus()
    data class Failed(val message: String) : SalawatDownloadStatus()
}

/**
 * تسجيلات صلاة على النبي مخصصة: ملفات يختارها المستخدم من موبايله أو يحمّلها من الإنترنت.
 * تُخزن الملفات داخل مساحة التطبيق وتُحفظ القائمة في SharedPreferences.
 */
class SalawatClipManager(private val context: Context) {

    private val client = OkHttpClient()
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _clips = MutableStateFlow(loadClips(context))
    val clips: StateFlow<List<CustomSalawatClip>> = _clips.asStateFlow()

    private val _statuses = MutableStateFlow<Map<String, SalawatDownloadStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, SalawatDownloadStatus>> = _statuses.asStateFlow()

    init {
        purgeRemovedRecordings()
        registerOrphanDownloads()
    }

    /**
     * تسجيلات اتشالت من الكتالوج نهائيًا (النقشبندي الكامل وابتهال صلوا على النبي):
     * بنمسح الملف المنزّل من مساحة التطبيق ونشيل اختياره من القائمة، ولو كان هو صوت التذكير
     * المختار بنرجّعه لعشوائي بدل ما يفضل معلّق على مقطع مش موجود.
     */
    private fun purgeRemovedRecordings() {
        val removed = SalawatProvider.REMOVED_IDS.map { clipIdFor(it) }.toSet()
        for (itemId in SalawatProvider.REMOVED_IDS) {
            for (f in listOf(localFile(itemId), File(dir(), "dl_$itemId.mp3.part"))) {
                try { if (f.exists()) f.delete() } catch (_: Exception) {}
            }
            _statuses.value = _statuses.value - itemId
        }
        val kept = _clips.value.filterNot { it.id in removed }
        if (kept.size != _clips.value.size) saveClips(kept)
        val sel = SalawatPrefs.clipId(context)
        if (sel in removed) SalawatPrefs.setClipId(context, SalawatPrefs.CLIP_RANDOM)
    }

    private fun dir(): File = File(context.filesDir, "salawat_clips").apply { mkdirs() }

    private fun saveClips(list: List<CustomSalawatClip>) {
        val arr = JSONArray()
        list.forEach { v ->
            arr.put(JSONObject().put("id", v.id).put("title", v.title).put("path", v.path))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("clips", arr.toString()).apply()
        _clips.value = list
    }

    fun addFromUri(uri: Uri, displayName: String?): CustomSalawatClip? {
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
                ?: "تسجيل من الموبايل"
            val clip = CustomSalawatClip("file:$key", title, target.absolutePath)
            saveClips(_clips.value + clip)
            clip
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun remove(id: String) {
        val v = _clips.value.firstOrNull { it.id == id } ?: return
        try { File(v.path).delete() } catch (_: Exception) {}
        saveClips(_clips.value.filter { it.id != id })
    }

    fun localFile(itemId: String): File = File(dir(), "dl_$itemId.mp3")

    fun clipIdFor(itemId: String): String = "file:dl_$itemId"

    fun isDownloaded(itemId: String): Boolean =
        localFile(itemId).let { it.exists() && it.length() > 0 }

    fun status(itemId: String): SalawatDownloadStatus =
        _statuses.value[itemId]
            ?: if (isDownloaded(itemId)) SalawatDownloadStatus.Downloaded else SalawatDownloadStatus.NotDownloaded

    fun download(item: SalawatItem) {
        if (_statuses.value[item.id] is SalawatDownloadStatus.Downloading) return
        if (isDownloaded(item.id)) {
            registerDownloaded(item)
            return
        }
        _statuses.value = _statuses.value + (item.id to SalawatDownloadStatus.Downloading(0f))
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
                                        (item.id to SalawatDownloadStatus.Downloading(done.toFloat() / total))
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
                _statuses.value = _statuses.value + (item.id to SalawatDownloadStatus.Failed(e.message ?: "خطأ في التحميل"))
            }
        }
    }

    private fun registerDownloaded(item: SalawatItem) {
        _statuses.value = _statuses.value + (item.id to SalawatDownloadStatus.Downloaded)
        val cid = clipIdFor(item.id)
        if (_clips.value.none { it.id == cid }) {
            saveClips(_clips.value + CustomSalawatClip(cid, item.title, localFile(item.id).absolutePath))
        }
    }

    private fun registerOrphanDownloads() {
        val cur = _clips.value.toMutableList()
        var changed = false
        SalawatProvider.items.forEach { item ->
            if (isDownloaded(item.id) && cur.none { it.id == clipIdFor(item.id) }) {
                cur.add(CustomSalawatClip(clipIdFor(item.id), item.title, localFile(item.id).absolutePath))
                changed = true
            }
        }
        if (changed) saveClips(cur)
    }

    companion object {
        private const val PREFS = "tarteeli_salawat_clips"

        fun loadClips(context: Context): List<CustomSalawatClip> {
            return try {
                val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString("clips", "[]") ?: "[]"
                val arr = JSONArray(json)
                val out = mutableListOf<CustomSalawatClip>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val f = File(o.getString("path"))
                    if (f.exists() && f.length() > 0) {
                        out.add(CustomSalawatClip(o.getString("id"), o.getString("title"), f.absolutePath))
                    }
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
