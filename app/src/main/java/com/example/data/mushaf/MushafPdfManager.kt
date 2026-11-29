package com.example.data.mushaf

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

sealed class MushafState {
    object NotDownloaded : MushafState()
    data class Downloading(val progress: Float) : MushafState()
    data class Ready(val file: File) : MushafState()
    data class Failed(val message: String) : MushafState()
}

class MushafPdfManager(private val context: Context) {

    // مصحف حفص عن عاصم (604 صفحات) من موقع إسلام ويب التابع لوزارة الأوقاف والشؤون الإسلامية بقطر
    private val pdfUrl = "https://dl2.islamweb.net/Audio_Path/quran_list/hafs/quran.pdf"

    private val client = OkHttpClient()

    private val _state = MutableStateFlow<MushafState>(
        if (pdfFile().let { it.exists() && it.length() > 0 }) MushafState.Ready(pdfFile())
        else MushafState.NotDownloaded
    )
    val state: StateFlow<MushafState> = _state.asStateFlow()

    fun pdfFile(): File = File(context.filesDir, "mushaf_hafs.pdf")

    fun download() {
        if (_state.value is MushafState.Downloading || _state.value is MushafState.Ready) return
        _state.value = MushafState.Downloading(0f)
        Thread {
            try {
                val target = pdfFile()
                val tmp = File(context.filesDir, "mushaf_hafs.pdf.part")
                client.newCall(Request.Builder().url(pdfUrl).build()).execute().use { response ->
                    if (!response.isSuccessful) throw java.io.IOException("HTTP ${response.code}")
                    val body = response.body ?: throw java.io.IOException("empty body")
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        tmp.outputStream().use { output ->
                            val buffer = ByteArray(256 * 1024)
                            var downloadedBytes = 0L
                            while (true) {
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
                _state.value = MushafState.Failed(e.message ?: "تعذر التنزيل")
            }
        }.start()
    }
}
