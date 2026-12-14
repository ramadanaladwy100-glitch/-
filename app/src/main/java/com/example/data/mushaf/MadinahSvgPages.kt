package com.example.data.mushaf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import com.caverock.androidsvg.SVG
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * صفحات مصحف المدينة النبوية (رواية حفص، مجمع الملك فهد لطباعة المصحف الشريف) بصيغة SVG.
 * المجمع يتيح نسخة رقمية كاملة مجانًا للاستخدام في البرامج والتطبيقات
 * (https://dm.qurancomplex.gov.sa/rights/). الصفحات منشورة بصيغة SVG في مشروع quran-ws/quran-svg
 * (ترخيص طبقة البيانات CC BY 4.0، وحقوق صفحات المصحف للمجمع).
 * تُنزَّل كل صفحة عند أول فتح ثم تُحفظ على الجهاز.
 */
class MadinahSvgPages(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun dir(): File = File(context.filesDir, "madinah_svg").apply { mkdirs() }
    fun file(page: Int): File = File(dir(), String.format(java.util.Locale.ROOT, "%03d.svg", page))
    fun isCached(page: Int) = file(page).let { it.exists() && it.length() > 1000 }

    /** ينزّل الصفحة إن لم تكن محفوظة. يرجع true عند النجاح. */
    fun ensure(page: Int): Boolean {
        if (isCached(page)) return true
        val tmp = File(dir(), String.format(java.util.Locale.ROOT, "%03d.svg.part", page))
        return try {
            val req = Request.Builder().url(String.format(java.util.Locale.ROOT, "%s/%03d.svg", BASE, page)).build()
            client.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return false
                val body = r.body ?: return false
                tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            if (tmp.length() < 1000) { tmp.delete(); return false }
            tmp.renameTo(file(page))
        } catch (e: Exception) {
            try { tmp.delete() } catch (_: Exception) {}
            false
        }
    }

    /** الصفحات أصلاً من غير إطار. نشيل المساحة الفاضية خارج كل النص فقط. */
    fun render(page: Int, width: Int): Bitmap? {
        if (!ensure(page)) return null
        return try {
            val svg = file(page).inputStream().use { SVG.getFromInputStream(it) }
            val vb = svg.documentViewBox
            val ratio = if (vb != null && vb.width() > 0f) vb.height() / vb.width() else 550f / 345f
            val h = (width * ratio).toInt()
            val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
            svg.renderToCanvas(Canvas(bmp), RectF(0f, 0f, width.toFloat(), h.toFloat()))
            var left = width
            var right = -1
            var top = h
            var bottom = -1
            val row = IntArray(width)
            for (y in 0 until h) {
                bmp.getPixels(row, 0, width, 0, y, width, 1)
                for (x in row.indices) {
                    // Any visible, non-white ink counts, including light verse markers.
                    val pixel = row[x]
                    if ((pixel ushr 24) == 0 || (pixel and 0x00ffffff) == 0x00ffffff) continue
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    bottom = y
                }
            }
            if (right < left || bottom < top) return bmp
            val pad = (width / 100).coerceAtLeast(2)
            left = (left - pad).coerceAtLeast(0)
            right = (right + pad + 1).coerceAtMost(width)
            top = (top - pad).coerceAtLeast(0)
            bottom = (bottom + pad + 1).coerceAtMost(h)
            Bitmap.createBitmap(bmp, left, top, right - left, bottom - top).also {
                if (it !== bmp) bmp.recycle()
            }
        } catch (e: Throwable) {
            try { file(page).delete() } catch (_: Exception) {}
            null
        }
    }

    companion object {
        const val PAGES = 604
        const val BASE = "https://cdn.quran.ws/svg/pages/v1.1.1/hafs-kfqc"
    }
}
