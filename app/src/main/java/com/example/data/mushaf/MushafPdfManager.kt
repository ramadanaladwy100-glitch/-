package com.example.data.mushaf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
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

    private companion object { val FULL_PAGE = floatArrayOf(0f, 0f, 1f, 1f) }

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
            // لازم نتأكد إن الملف اللي على الجهاز بنفس حجم الأصل قبل ما نقول للمستخدم إنه اتحفظ
            val written = resolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else -1L
            } ?: -1L
            if (written != src.length()) {
                try { resolver.delete(uri, null, null) } catch (_: Exception) {}
                throw java.io.IOException("الملف اللي اتحفظ حجمه مش مظبوط")
            }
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
        closeRenderer()
        try { partFile().delete() } catch (_: Exception) {}
        try { pdfFile().delete() } catch (_: Exception) {}
        _state.value = MushafState.NotDownloaded
    }

    /** الملف الكامل موجود على الجهاز؟ لو أيوه الصفحات بتترسم منه من غير أي إنترنت. */
    fun isReady(): Boolean = pdfFile().let { it.exists() && it.length() > 1_000_000 }

    private var renderer: PdfRenderer? = null
    private var rendererPfd: ParcelFileDescriptor? = null
    private val renderLock = Any()
    private var knownEdition = false
    private val pageCrops by lazy {
        context.assets.open("mushaf-crops.txt").bufferedReader().useLines { lines ->
            lines.map { row -> row.split(' ').map(String::toFloat).toFloatArray() }.toList()
        }
    }

    private fun matchesCropEdition(file: File): Boolean {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val bytes = ByteArray(256 * 1024)
            while (true) {
                val n = input.read(bytes)
                if (n < 0) break
                digest.update(bytes, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) } ==
            "f66dc0ebc88b172f7167019b86723def155b8f82ba92024413513417ce935622"
    }


    /** يرسم صفحة (1..604) من الملف المحفوظ. null لو الملف مش موجود أو الرسم فشل. */
    fun renderPage(page: Int, widthPx: Int): Bitmap? {
        synchronized(renderLock) {
            if (!isReady()) return null
            return try {
                val r = renderer ?: run {
                    knownEdition = matchesCropEdition(pdfFile())
                    val pfd = ParcelFileDescriptor.open(pdfFile(), ParcelFileDescriptor.MODE_READ_ONLY)
                    rendererPfd = pfd
                    PdfRenderer(pfd).also { renderer = it }
                }
                if (page < 1 || page > r.pageCount) return null
                r.openPage(page - 1).use { p ->
                    // A different edition must never be cropped with these coordinates.
                    val c = if (knownEdition) pageCrops.getOrNull(page - 1) ?: FULL_PAGE else FULL_PAGE
                    val pw = if (p.width > 0) p.width.toFloat() else 345f
                    val ph = if (p.height > 0) p.height.toFloat() else 550f
                    val cropW = ((c[2] - c[0]) * pw).coerceAtLeast(1f)
                    val cropH = ((c[3] - c[1]) * ph).coerceAtLeast(1f)
                    val w = widthPx.coerceIn(400, 2400)
                    val h = ((w * cropH) / cropW).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    // بنكبّر الجزء الداخلي بس وبنحطه على الصورة كلها، فالإطار والهوامش مش بيظهروا خالص
                    val scale = w / cropW
                    val matrix = Matrix()
                    matrix.setScale(scale, scale)
                    matrix.postTranslate(-c[0] * pw * scale, -c[1] * ph * scale)
                    p.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            } catch (e: Throwable) {
                closeRenderer()
                null
            }
        }
    }

    fun closeRenderer() {
        synchronized(renderLock) {
            try { renderer?.close() } catch (_: Exception) {}
            try { rendererPfd?.close() } catch (_: Exception) {}
            renderer = null
            rendererPfd = null
        }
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
                    closeRenderer()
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
