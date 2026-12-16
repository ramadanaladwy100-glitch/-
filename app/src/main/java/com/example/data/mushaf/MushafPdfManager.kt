package com.example.data.mushaf

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

sealed class MushafState {
    /** مفيش ملف كامل؛ [partialBytes] اللي نزلناه لحد دلوقتي و[totalBytes] حجم الملف الكامل لو معروف. */
    data class NotDownloaded(val partialBytes: Long = 0L, val totalBytes: Long = 0L) : MushafState()
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : MushafState() {
        val progress: Float
            get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class Ready(val file: File) : MushafState()
    data class Failed(val message: String, val partialBytes: Long = 0L, val totalBytes: Long = 0L) : MushafState()
}

/** إيه اللي نعمله في أول كل محاولة تنزيل، بناء على اللي عندنا واللي رجع من الخادم. */
enum class MushafResumePlan { START, RESUME, ALREADY_COMPLETE, RESTART }

object MushafResume {
    /**
     * @param partBytes اللي محفوظ على الجهاز من المحاولة اللي فاتت
     * @param totalBytes حجم الملف الكامل لو معروف
     * @param code كود رد الخادم
     * @param contentRangeStart أول بايت رجّعه الخادم (من Content-Range) لو الرد 206
     */
    fun decide(partBytes: Long, totalBytes: Long, code: Int, contentRangeStart: Long?): MushafResumePlan {
        if (partBytes > 0 && totalBytes > 0 && partBytes >= totalBytes) return MushafResumePlan.ALREADY_COMPLETE
        if (code == 416) return if (partBytes > 0 && totalBytes > 0 && partBytes >= totalBytes) {
            MushafResumePlan.ALREADY_COMPLETE
        } else {
            MushafResumePlan.RESTART
        }
        if (code == 206) {
            return if (partBytes > 0 && contentRangeStart != null && contentRangeStart == partBytes) {
                MushafResumePlan.RESUME
            } else {
                MushafResumePlan.RESTART
            }
        }
        if (code == 200) return if (partBytes > 0) MushafResumePlan.RESTART else MushafResumePlan.START
        return MushafResumePlan.START
    }
}

class MushafPdfManager(private val context: Context) {

    // مصحف المدينة - حفص عن عاصم (604 صفحات) من موقع إسلام ويب التابع لوزارة الأوقاف والشؤون الإسلامية بقطر
    private val pdfUrl = "https://dl2.islamweb.net/Audio_Path/quran_list/hafs/quran.pdf"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val prefs = context.getSharedPreferences("tarteeli_mushaf_pdf", Context.MODE_PRIVATE)

    @Volatile
    private var totalBytes: Long = prefs.getLong("total_bytes", 0L)

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<MushafState> = _state.asStateFlow()

    @Volatile
    private var cancelRequested = false

    private val worker = AtomicBoolean(false)

    private fun initialState(): MushafState {
        val file = pdfFile()
        if (file.exists()) {
            val known = totalBytes
            val complete = known <= 0 || file.length() == known
            if (file.length() > 1_000_000 && complete) return MushafState.Ready(file)
            // ملف ناقص من محاولة قديمة: منسيبهوش يبقى «جاهز»
            if (!complete) {
                try { file.delete() } catch (_: Exception) {}
            }
        }
        val part = if (partFile().exists()) partFile().length() else 0L
        return MushafState.NotDownloaded(part, totalBytes)
    }

    fun pdfFile(): File = File(context.filesDir, "mushaf_hafs.pdf")
    private fun partFile(): File = File(context.filesDir, "mushaf_hafs.pdf.part")

    /** حجم الملف الكامل لو عرفناه من أي محاولة. */
    fun totalSizeBytes(): Long = totalBytes

    /** حجم الجزء المنزّل سابقاً (لمتابعة التنزيل من حيث توقف) */
    fun downloadedBytes(): Long = if (partFile().exists()) partFile().length() else 0L

    fun cancelDownload() {
        cancelRequested = true
    }

    /** ينسخ ملف المصحف لمجلد التنزيلات في الموبايل ويرجع المسار اللي يظهر للمستخدم. */
    fun saveToDownloads(): String {
        val src = pdfFile()
        if (!src.exists() || src.length() < 1_000_000) throw IOException("ملف المصحف مش موجود على الجهاز")
        val name = "Tarteeli-Mushaf-Madinah.pdf"
        if (Build.VERSION.SDK_INT >= 29) {
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val relative = Environment.DIRECTORY_DOWNLOADS + "/Tarteeli"
            try {
                resolver.delete(
                    collection,
                    "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
                    arrayOf(name, "$relative/")
                )
            } catch (_: Exception) {}
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relative)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values)
                ?: throw IOException("مقدرتش أجهّز مكان الملف في التنزيلات")
            try {
                var written = 0L
                val out = resolver.openOutputStream(uri, "w")
                    ?: throw IOException("مقدرتش أكتب الملف في التنزيلات")
                out.use { o -> src.inputStream().use { i -> written = i.copyTo(o, 256 * 1024) } }
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                // الحجم اللي اتكتب هو اللي يهمنا؛ حجم MediaStore ممكن يفضل -1 لحد ما يتقرأ الملف
                val savedSize = try {
                    resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
                } catch (_: Exception) {
                    -1L
                }
                if (written != src.length() || (savedSize > 0 && savedSize != src.length())) {
                    throw IOException("الملف اللي اتحفظ حجمه مش مظبوط")
                }
                return "Download/Tarteeli/$name"
            } catch (e: Exception) {
                try { resolver.delete(uri, null, null) } catch (_: Exception) {}
                throw if (e is IOException) e else IOException(e.message ?: "مقدرتش أحفظ الملف")
            }
        }
        @Suppress("DEPRECATION")
        val publicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val canWritePublic = Build.VERSION.SDK_INT < 23 ||
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        val target = if (canWritePublic) File(publicDir, name) else File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
            name
        )
        target.parentFile?.mkdirs()
        src.inputStream().use { i -> target.outputStream().use { o -> i.copyTo(o, 256 * 1024) } }
        if (target.length() != src.length()) throw IOException("الملف اللي اتحفظ حجمه مش مظبوط")
        return target.absolutePath
    }

    /** مشاركة الملف نفسه مع أي تطبيق تاني (واتساب، درايف، قارئ PDF). */
    fun shareUri(): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".fileprovider", pdfFile())

    fun deleteDownload() {
        cancelRequested = true
        closeRenderer()
        try { partFile().delete() } catch (_: Exception) {}
        try { pdfFile().delete() } catch (_: Exception) {}
        totalBytes = 0L
        prefs.edit().remove("total_bytes").apply()
        _state.value = MushafState.NotDownloaded(0L, 0L)
    }

    /** الملف الكامل موجود على الجهاز؟ لو أيوه الصفحات بتترسم منه من غير أي إنترنت. */
    fun isReady(): Boolean = pdfFile().let { it.exists() && it.length() > 1_000_000 }

    private var renderer: PdfRenderer? = null
    private var rendererPfd: ParcelFileDescriptor? = null
    private val renderLock = Any()

    /** يرسم صفحة (1..604) من الملف المحفوظ. null لو الملف مش موجود أو الرسم فشل. */
    fun renderPage(page: Int, widthPx: Int): Bitmap? {
        synchronized(renderLock) {
            if (!isReady()) return null
            return try {
                val r = renderer ?: run {
                    val pfd = ParcelFileDescriptor.open(pdfFile(), ParcelFileDescriptor.MODE_READ_ONLY)
                    rendererPfd = pfd
                    PdfRenderer(pfd).also { renderer = it }
                }
                if (page < 1 || page > r.pageCount) return null
                r.openPage(page - 1).use { p ->
                    val ratio = if (p.width > 0) p.height.toFloat() / p.width.toFloat() else 550f / 345f
                    val w = widthPx.coerceIn(400, 1600)
                    val h = (w * ratio).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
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

    private class Cancelled : Exception("cancelled")

    private fun rememberTotal(bytes: Long) {
        if (bytes <= 0 || bytes == totalBytes) return
        totalBytes = bytes
        prefs.edit().putLong("total_bytes", bytes).apply()
    }

    fun download() {
        val current = _state.value
        if (current is MushafState.Downloading || current is MushafState.Ready) return
        // محاولة واحدة بس في نفس الوقت: محاولتين على نفس الملف بيخرّبوا الجزء المحفوظ
        if (!worker.compareAndSet(false, true)) return
        cancelRequested = false
        val part = downloadedBytes()
        _state.value = MushafState.Downloading(part, totalBytes)
        Thread {
            try {
                runDownload()
            } catch (e: Cancelled) {
                _state.value = MushafState.NotDownloaded(downloadedBytes(), totalBytes)
            } catch (e: Exception) {
                _state.value = MushafState.Failed(
                    message = e.message ?: "تعذر التنزيل",
                    partialBytes = downloadedBytes(),
                    totalBytes = totalBytes
                )
            } finally {
                worker.set(false)
            }
        }.apply { name = "mushaf-pdf-download"; isDaemon = true }.start()
    }

    private fun runDownload() {
        val target = pdfFile()
        val tmp = partFile()
        var restarts = 0
        while (true) {
            if (cancelRequested) throw Cancelled()
            var part = if (tmp.exists()) tmp.length() else 0L
            if (part > 0 && totalBytes > 0 && part >= totalBytes) {
                finishDownload(target, tmp)
                return
            }
            val builder = Request.Builder().url(pdfUrl)
            if (part > 0) builder.header("Range", "bytes=$part-")
            val response = client.newCall(builder.build()).execute()
            try {
                val contentRange = response.header("Content-Range")
                val rangeStart = contentRange?.substringAfter("bytes ", "")?.substringBefore("-")?.trim()?.toLongOrNull()
                val rangeTotal = contentRange?.substringAfter("/", "")?.trim()?.toLongOrNull()
                if (rangeTotal != null && rangeTotal > 0) rememberTotal(rangeTotal)

                val plan = MushafResume.decide(part, totalBytes, response.code, rangeStart)
                if (plan == MushafResumePlan.ALREADY_COMPLETE) {
                    finishDownload(target, tmp)
                    return
                }
                if (plan == MushafResumePlan.RESTART) {
                    if (++restarts > 3) throw IOException("الخادم مش بيكمّل من مكانه — امسح الجزء ونزّل من الأول")
                    try { tmp.delete() } catch (_: Exception) {}
                    part = 0L
                    continue
                }
                if (response.code != 200 && response.code != 206) {
                    throw IOException(httpMessage(response.code))
                }
                val body = response.body ?: throw IOException("الخادم مبعتش أي بيانات")
                if (totalBytes <= 0) {
                    val length = body.contentLength()
                    if (length > 0) rememberTotal(length + if (response.code == 206) part else 0L)
                }
                val append = plan == MushafResumePlan.RESUME && part > 0
                if (!append) {
                    try { tmp.delete() } catch (_: Exception) {}
                    part = 0L
                }
                var written = part
                var lastReported = part
                body.byteStream().use { input ->
                    java.io.FileOutputStream(tmp, append).use { output ->
                        val buffer = ByteArray(256 * 1024)
                        while (true) {
                            if (cancelRequested) throw Cancelled()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            written += read
                            if (written - lastReported >= 512 * 1024) {
                                lastReported = written
                                _state.value = MushafState.Downloading(written, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
                _state.value = MushafState.Downloading(written, totalBytes)
                if (totalBytes > 0 && written < totalBytes) {
                    // الاتصال قطع قبل آخر بايت: الجزء محفوظ والمحاولة الجاية تكمّل منه
                    if (++restarts > 3) throw IOException("التنزيل وقف قبل ما يكمل — جرّب تكمّل")
                    continue
                }
                finishDownload(target, tmp)
                return
            } finally {
                try { response.close() } catch (_: Exception) {}
            }
        }
    }

    private fun finishDownload(target: File, tmp: File) {
        val expected = totalBytes
        if (expected > 0 && tmp.length() != expected) {
            throw IOException("الملف ناقص (${tmp.length()} من $expected بايت)")
        }
        if (target.exists()) {
            try { target.delete() } catch (_: Exception) {}
        }
        if (!tmp.renameTo(target)) throw IOException("مقدرتش أخلّص الملف")
        closeRenderer()
        _state.value = MushafState.Ready(target)
    }

    private fun httpMessage(code: Int): String = when (code) {
        403, 404 -> "الملف مش متاح على الخادم دلوقتي ($code)"
        500, 502, 503, 504 -> "الخادم مشغول دلوقتي ($code)"
        else -> "الخادم رد بـ $code"
    }
}
