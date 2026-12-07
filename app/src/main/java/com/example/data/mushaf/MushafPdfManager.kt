package com.example.data.mushaf

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

sealed class MushafState {
    object NotDownloaded : MushafState()
    data class Downloading(val progress: Float) : MushafState()
    data class Ready(val file: File) : MushafState()
    data class Failed(val message: String) : MushafState()
}

class MushafPdfManager(private val context: Context) {

    // مصحف المدينة - حفص عن عاصم (604 صفحات) من موقع إسلام ويب التابع لوزارة الأوقاف والشؤون الإسلامية بقطر
    private val pdfUrl = "https://dl2.islamweb.net/Audio_Path/quran_list/hafs/quran.pdf"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<MushafState>(
        if (pdfFile().let { it.exists() && it.length() > 1_000_000 }) MushafState.Ready(pdfFile())
        else MushafState.NotDownloaded
    )
    val state: StateFlow<MushafState> = _state.asStateFlow()

    @Volatile
    private var cancelRequested = false

    fun pdfFile(): File = File(context.filesDir, "mushaf_hafs.pdf")
    private fun partFile(): File = File(context.filesDir, "mushaf_hafs.pdf.part")

    /** حجم الجزء المنزّل سابقاً (لمتابعة التنزيل من حيث توقف) */
    fun downloadedBytes(): Long = if (partFile().exists()) partFile().length() else 0L

    fun cancelDownload() {
        cancelRequested = true
    }

    /** ينسخ ملف المصحف لمجلد التنزيلات في الموبايل ويرجع المسار اللي يظهر للمستخدم. */
    fun saveToDownloads(): String {
        val src = pdfFile()
        if (!src.exists() || src.length() < 1_000_000) throw java.io.IOException("الملف مش موجود")
        val name = "Tarteeli-Mushaf-Madinah.pdf"
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Tarteeli")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw java.io.IOException("مقدرتش أعمل الملف")
            resolver.openOutputStream(uri)?.use { out -> src.inputStream().use { it.copyTo(out) } }
                ?: throw java.io.IOException("مقدرتش أكتب الملف")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return "Download/Tarteeli/$name"
        }
        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val out = File(dir, name)
        src.inputStream().use { i -> out.outputStream().use { o -> i.copyTo(o) } }
        return out.absolutePath
    }

    /** مشاركة الملف نفسه مع أي تطبيق تاني (واتساب، درايف، قارئ PDF). */
    fun shareUri(): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".fileprovider", pdfFile())

    fun deleteDownload() {
        cancelRequested = true
        try { partFile().delete() } catch (_: Exception) {}
        try { pdfFile().delete() } catch (_: Exception) {}
        _state.value = MushafState.NotDownloaded
    }

    fun download() {
        if (_state.value is MushafState.Downloading || _state.value is MushafState.Ready) return
        _state.value = MushafState.Downloading(0f)
        cancelRequested = false
        Thread {
            try {
                val target = pdfFile()
                val tmp = partFile()
                // متابعة من حيث توقف التنزيل السابق (الخادم يدعم Range)
                var downloadedBytes = if (tmp.exists()) tmp.length() else 0L

                val requestBuilder = Request.Builder().url(pdfUrl)
                if (downloadedBytes > 0) {
                    requestBuilder.header("Range", "bytes=$downloadedBytes-")
                }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    // 200 = تنزيل من البداية، 206 = متابعة
                    if (response.code == 200 && downloadedBytes > 0) {
                        // الخادم تجاهل Range: نبدأ من جديد
                        downloadedBytes = 0
                        tmp.delete()
                    } else if (!response.isSuccessful && response.code != 206) {
                        throw java.io.IOException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw java.io.IOException("empty body")
                    val total = body.contentLength() + downloadedBytes
                    body.byteStream().use { input ->
                        java.io.FileOutputStream(tmp, downloadedBytes > 0).use { output ->
                            val buffer = ByteArray(256 * 1024)
                            while (true) {
                                if (cancelRequested) throw java.io.IOException("cancelled")
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                if (total > 0) {
                                    _state.value = MushafState.Downloading((downloadedBytes.toFloat() / total).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                }
                if (tmp.renameTo(target)) {
                    _state.value = MushafState.Ready(target)
                } else {
                    throw java.io.IOException("rename failed")
                }
            } catch (e: Exception) {
                if (e.message == "cancelled") {
                    // يبقى الجزء المنزّل محفوظاً للمتابعة لاحقاً
                    _state.value = MushafState.NotDownloaded
                } else {
                    // نحتفظ بالجزء المنزّل حتى تكمل المحاولة التالية من حيث توقف
                    _state.value = MushafState.Failed(e.message ?: "تعذر التنزيل")
                }
            }
        }.start()
    }
}
