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
            val dest = file(page)
            if (dest.exists()) dest.delete()
            tmp.renameTo(dest)
        } catch (e: Exception) {
            try { tmp.delete() } catch (_: Exception) {}
            false
        }
    }

    /** يرسم الصفحة (1..604) في صورة بعرض [width]. تنسب الصفحة كاملة داخل الصورة دون اقتصاص. */
    fun render(page: Int, width: Int): Bitmap? {
        if (!ensure(page)) return null
        return try {
            val svg = file(page).inputStream().use { SVG.getFromInputStream(it) }
            val vb = svg.documentViewBox
            val ratio = if (vb != null && vb.width() > 0f) vb.height() / vb.width() else 550f / 345f
            val h = (width * ratio).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            svg.renderToCanvas(Canvas(bmp), RectF(0f, 0f, width.toFloat(), h.toFloat()))
            bmp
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
