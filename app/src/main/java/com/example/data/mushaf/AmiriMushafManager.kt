package com.example.data.mushaf

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * المصحف الأميري (مصحف الملك فؤاد، المطبعة الأميرية بالقاهرة ١٣٤٢هـ / ١٩٢٤م) — طبعة مصر، ٨٢٧ صفحة.
 * النسخة المصوّرة من مكتبة جامعة برينستون، منشورة على مكتبة نيويورك الرقمية.
 * الكتاب منشور سنة ١٩٢٤ فهو في الملكية العامة. يُنزَّل مرة واحدة (حوالي ٧٩ ميجا) ثم يعمل بدون إنترنت.
 */
class AmiriMushafManager(private val context: Context) {

    private val pdfUrl = "https://mc.dlib.nyu.edu/files/books/princeton_aco000786/princeton_aco000786_lo.pdf"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun pdfFile(): File = File(context.filesDir, "mushaf_amiri.pdf")
    private fun partFile(): File = File(context.filesDir, "mushaf_amiri.pdf.part")

    private val _state = MutableStateFlow<MushafState>(
        if (pdfFile().let { it.exists() && it.length() > 1_000_000 }) MushafState.Ready(pdfFile())
        else MushafState.NotDownloaded
    )
    val state: StateFlow<MushafState> = _state.asStateFlow()

    @Volatile
    private var cancelRequested = false

    fun downloadedBytes(): Long = if (partFile().exists()) partFile().length() else 0L

    fun cancelDownload() { cancelRequested = true }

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
                var done = if (tmp.exists()) tmp.length() else 0L
                val builder = Request.Builder().url(pdfUrl)
                if (done > 0) builder.header("Range", "bytes=$done-")
                client.newCall(builder.build()).execute().use { response ->
                    if (response.code == 200 && done > 0) { done = 0; tmp.delete() }
                    else if (!response.isSuccessful && response.code != 206) throw java.io.IOException("HTTP ${response.code}")
                    val body = response.body ?: throw java.io.IOException("empty body")
                    val total = if (response.code == 206) done + body.contentLength() else body.contentLength()
                    body.byteStream().use { input ->
                        tmp.appendBytes(input, done, total) { p ->
                            if (cancelRequested) throw java.io.IOException("cancelled")
                            _state.value = MushafState.Downloading(p)
                        }
                    }
                }
                if (tmp.length() < 1_000_000) throw java.io.IOException("ملف ناقص")
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                _state.value = MushafState.Ready(target)
            } catch (e: Exception) {
                _state.value = MushafState.Failed(e.message ?: "تعذر التنزيل")
            }
        }.start()
    }

    private fun File.appendBytes(input: java.io.InputStream, already: Long, total: Long, onProgress: (Float) -> Unit) {
        java.io.FileOutputStream(this, already > 0).use { out ->
            val buf = ByteArray(64 * 1024)
            var written = already
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
                written += n
                if (total > 0) onProgress((written.toFloat() / total).coerceIn(0f, 1f))
            }
        }
    }
}
