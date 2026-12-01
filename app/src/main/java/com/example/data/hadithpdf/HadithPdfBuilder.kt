package com.example.data.hadithpdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.data.sahih.SahihLibrary
import org.json.JSONArray
import java.io.File

/**
 * ينشئ ملفات PDF لكتب الحديث من النصوص المدمجة في التطبيق (مشروع hadith-api، ترخيص Unlicense).
 * الملفات تُنشأ على الجهاز نفسه، فلا تُنسخ أي طبعة مطبوعة محمية.
 */
object HadithPdfBuilder {

    const val PART_SIZE = 500
    private const val PAGE_W = 420
    private const val PAGE_H = 595
    private const val MARGIN = 34f

    data class Entry(val chapter: String?, val number: Int, val text: String)
    data class Part(val bookId: String, val index: Int, val from: Int, val to: Int) {
        val fileName get() = "${bookId}_part${index + 1}.pdf"
    }

    const val BOOK_NAWAWI = "nawawi40"

    fun bookTitle(bookId: String) = when (bookId) {
        SahihLibrary.BOOK_BUKHARI -> "صحيح البخاري"
        SahihLibrary.BOOK_MUSLIM -> "صحيح مسلم"
        else -> "الأربعون النووية"
    }

    suspend fun entries(context: Context, bookId: String): List<Entry> {
        if (bookId == BOOK_NAWAWI) {
            val txt = context.assets.open("nawawi40.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONArray(txt)
            return (0 until arr.length()).map { Entry(null, arr.getJSONObject(it).getInt("n"), arr.getJSONObject(it).getString("t")) }
        }
        val book = SahihLibrary.load(context, bookId)
        return book.hadiths.map { Entry(book.chapterByNumber[it.chapter]?.nameAr, it.number, it.text) }
    }

    fun parts(bookId: String, total: Int): List<Part> {
        if (bookId == BOOK_NAWAWI || total <= PART_SIZE) return listOf(Part(bookId, 0, 0, total))
        val out = ArrayList<Part>()
        var i = 0
        var k = 0
        while (i < total) { out.add(Part(bookId, k++, i, minOf(i + PART_SIZE, total))); i += PART_SIZE }
        return out
    }

    fun dir(context: Context) = File(context.filesDir, "hadith_pdf").apply { mkdirs() }
    fun file(context: Context, part: Part) = File(dir(context), part.fileName)
    fun isReady(context: Context, part: Part) = file(context, part).let { it.exists() && it.length() > 2000 }

    fun build(context: Context, list: List<Entry>, part: Part, onProgress: (Float) -> Unit = {}): File {
        val target = file(context, part)
        val tmp = File(target.parentFile, target.name + ".part")
        val doc = PdfDocument()
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 14f; typeface = Typeface.DEFAULT }
        val head = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(10, 92, 74); textSize = 15f; typeface = Typeface.DEFAULT_BOLD }
        val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 10f }
        val width = (PAGE_W - 2 * MARGIN).toInt()
        val bottom = PAGE_H - MARGIN
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = MARGIN

        fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            y = MARGIN
        }
        fun layout(text: String, p: TextPaint) = StaticLayout.Builder.obtain(text, 0, text.length, p, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(0f, 1.35f)
            .setIncludePad(false)
            .build()
        fun draw(l: StaticLayout) {
            for (i in 0 until l.lineCount) {
                val top = l.getLineTop(i)
                val bot = l.getLineBottom(i)
                if (y + (bot - top) > bottom) newPage()
                val c = page!!.canvas
                c.save()
                c.translate(MARGIN, y - top)
                c.clipRect(0f, top.toFloat(), width.toFloat(), bot.toFloat())
                l.draw(c)
                c.restore()
                y += (bot - top)
            }
        }

        // صفحة العنوان
        newPage()
        y = 150f
        draw(layout(bookTitle(part.bookId), TextPaint(head).apply { textSize = 28f; textAlign = Paint.Align.LEFT }))
        y += 12f
        if (part.bookId != BOOK_NAWAWI && parts(part.bookId, list.size).size > 1) {
            draw(layout("الجزء ${part.index + 1}: من الحديث ${part.from + 1} إلى ${part.to}", body))
        }
        y += 30f
        draw(layout("النص من مشروع hadith-api (ترخيص Unlicense، مجال عام). أُنشئ هذا الملف داخل تطبيق ترتيلي على جهازك من النص المدمج، وليس نسخة من طبعة مطبوعة.", small))

        newPage()
        var lastChapter: String? = null
        val slice = list.subList(part.from, part.to)
        slice.forEachIndexed { idx, e ->
            if (e.chapter != null && e.chapter != lastChapter) {
                lastChapter = e.chapter
                y += 8f
                val h = layout(e.chapter, head)
                if (y + h.height + 60 > bottom) newPage()
                draw(h)
                y += 4f
            }
            val l = layout("${e.number} - ${e.text}", body)
            draw(l)
            y += 10f
            if (idx % 20 == 0) onProgress(idx.toFloat() / slice.size)
        }
        page?.let { doc.finishPage(it) }
        tmp.outputStream().use { doc.writeTo(it) }
        doc.close()
        tmp.renameTo(target)
        onProgress(1f)
        return target
    }
}
