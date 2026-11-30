package com.example.data.sahih

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * مكتبة الصحيحين: صحيح البخاري وصحيح مسلم كاملين دون إنترنت.
 * البيانات مدمجة في التطبيق (assets) من مشروع hadith-api المرخّص Unlicense
 * (https://github.com/fawazahmed0/hadith-api) مع أسماء الأبواب العربية.
 */
object SahihLibrary {

    const val BOOK_BUKHARI = "bukhari"
    const val BOOK_MUSLIM = "muslim"

    data class Chapter(val number: Int, val nameAr: String)
    data class Hadith(val chapter: Int, val number: Int, val text: String)

    class Book(
        val id: String,
        val title: String,
        val chapters: List<Chapter>,
        val hadiths: List<Hadith>
    ) {
        val hadithsByChapter: Map<Int, List<Hadith>> = hadiths.groupBy { it.chapter }
        val chapterByNumber: Map<Int, Chapter> = chapters.associateBy { it.number }

        // نص مبسّط للبحث (بدون تشكيل وبتطبيع الألف والياء والتاء المربوطة)، يُحسب عند أول بحث
        @Volatile
        var normalized: List<String>? = null
    }

    private val cache = mutableMapOf<String, Book>()

    fun isLoaded(id: String): Boolean = cache.containsKey(id)

    suspend fun load(context: Context, id: String): Book = withContext(Dispatchers.IO) {
        cache[id] ?: run {
            val file = if (id == BOOK_BUKHARI) "sahih_bukhari.json" else "sahih_muslim.json"
            val text = context.assets.open(file).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(text)

            val chaptersArr = root.getJSONArray("chapters")
            val chapters = ArrayList<Chapter>(chaptersArr.length())
            for (i in 0 until chaptersArr.length()) {
                val o = chaptersArr.getJSONObject(i)
                chapters.add(Chapter(o.getInt("n"), o.getString("ar")))
            }

            val hArr = root.getJSONArray("hadiths")
            val hadiths = ArrayList<Hadith>(hArr.length())
            for (i in 0 until hArr.length()) {
                val o = hArr.getJSONObject(i)
                hadiths.add(Hadith(o.getInt("b"), o.getInt("n"), o.getString("t")))
            }

            Book(id, root.getString("book"), chapters, hadiths).also { cache[id] = it }
        }
    }

    private val tashkeel = Regex("[\\u064B-\\u0652\\u0670\\u0640]")

    fun normalizeArabic(s: String): String {
        val noTashkeel = s.replace(tashkeel, "")
        val sb = StringBuilder(noTashkeel.length)
        for (c in noTashkeel) {
            sb.append(
                when (c) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى' -> 'ي'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    'ة' -> 'ه'
                    else -> c
                }
            )
        }
        return sb.toString().lowercase()
    }

    suspend fun search(context: Context, book: Book, query: String): List<Hadith> = withContext(Dispatchers.Default) {
        val q = normalizeArabic(query.trim())
        if (q.length < 2) return@withContext emptyList()
        val norm = book.normalized ?: book.hadiths.map { normalizeArabic(it.text) }.also { book.normalized = it }
        val result = ArrayList<Hadith>(200)
        for (i in norm.indices) {
            if (norm[i].contains(q)) {
                result.add(book.hadiths[i])
                if (result.size >= 200) break
            }
        }
        result
    }
}
