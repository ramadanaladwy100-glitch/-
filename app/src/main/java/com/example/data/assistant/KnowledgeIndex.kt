package com.example.data.assistant

import android.content.Context
import com.example.data.quran.QuranDataProvider
import com.example.data.quran.QuranSurahTextProvider
import com.example.data.sahih.SahihLibrary
import org.json.JSONArray
import kotlin.math.ln

/**
 * مساعد ترتيلي: بحث ذكي (BM25) داخل نصوص التطبيق المجانية وبدون إنترنت.
 * لا يؤلف كلامًا: يرجع أقرب آيات (مع التفسير الميسر) وأحاديث (البخاري ومسلم والأربعين النووية) بمصدرها.
 */
object KnowledgeIndex {
    enum class Kind(val label: String) { QURAN("قرآن"), BUKHARI("صحيح البخاري"), MUSLIM("صحيح مسلم"), NAWAWI("الأربعون النووية") }

    data class Doc(val kind: Kind, val source: String, val text: String, val extra: String? = null)
    data class Hit(val doc: Doc, val score: Double)

    private val docs = ArrayList<Doc>()
    private var lengths = IntArray(0)
    /** قائمة long بدون boxing: توفر ذاكرة كبيرة على الموبايلات الضعيفة */
    class LongList {
        private var a = LongArray(4)
        var size = 0
            private set
        fun add(v: Long) { if (size == a.size) a = a.copyOf(size * 2); a[size++] = v }
        operator fun get(i: Int): Long = a[i]
        fun trim() { if (a.size != size && size > 0) a = a.copyOf(size) }
    }
    private val postings = HashMap<String, LongList>() // term -> (docId shl 16 | tf)
    private var avgLen = 1.0
    @Volatile var ready = false
        private set

    private val STOP = setOf(
        "ما", "ماذا", "من", "في", "على", "عن", "الي", "الى", "هل", "هو", "هي", "هذا", "هذه", "ذلك", "تلك", "كل", "او", "ان", "انا", "انت", "لا", "لم", "لن", "قد", "كان", "يا", "مع", "ثم", "بعد", "قبل", "عند", "الذي", "التي",
        "ايه", "اي", "ازاي", "كيف", "ليه", "لماذا", "فين", "اين", "امتي", "متي", "عايز", "عاوز", "اعرف", "قولي", "قول", "عن", "بتاع", "بتاعه", "دي", "ده", "دا", "حكم", "اشرح", "فضل", "معني", "حديث", "احاديث", "اية", "ايات", "قران", "نص"
    )

    fun normalize(s: String): String = s
        .replace(Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]"), "")
        .replace(Regex("[إأآٱ]"), "ا")
        .replace("ة", "ه").replace("ى", "ي").replace("ؤ", "و").replace("ئ", "ي")
        .lowercase()

    /** تجذير خفيف: إزالة أل التعريف وبعض السوابق */
    private fun stem(w: String): String {
        var t = w
        for (p in listOf("وال", "بال", "كال", "فال", "لل", "ال")) if (t.startsWith(p) && t.length - p.length >= 3) { t = t.removePrefix(p); break }
        if (t.length > 4 && t.startsWith("و")) t = t.drop(1)
        if (t.length > 4 && (t.endsWith("ات") || t.endsWith("ون") || t.endsWith("ين") || t.endsWith("ها") || t.endsWith("هم"))) t = t.dropLast(2)
        if (t.length > 4 && t.endsWith("ه")) t = t.dropLast(1)
        return t
    }

    fun tokens(s: String): List<String> = normalize(s)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.length >= 2 && it !in STOP }
        .map { stem(it) }
        .filter { it.length >= 2 }

    @Synchronized
    fun build(context: Context) {
        if (ready) return
        QuranSurahTextProvider.init(context)
        docs.clear(); postings.clear()
        // القرآن: الآية ومعها التفسير الميسر
        for (s in QuranDataProvider.surahList) {
            for (a in QuranSurahTextProvider.getAyahsForSurah(s.number)) {
                add(Doc(Kind.QURAN, "سورة ${s.name}، آية ${a.numberInSurah}", a.text, a.tafsir.takeIf { it.isNotBlank() }), a.cleanText + " " + a.tafsir)
            }
        }
        for (id in listOf(SahihLibrary.BOOK_BUKHARI, SahihLibrary.BOOK_MUSLIM)) {
            val book = kotlinx.coroutines.runBlocking { SahihLibrary.load(context, id) }
            val kind = if (id == SahihLibrary.BOOK_BUKHARI) Kind.BUKHARI else Kind.MUSLIM
            for (h in book.hadiths) add(Doc(kind, "${kind.label}، حديث رقم ${h.number}", h.text, book.chapterByNumber[h.chapter]?.nameAr), h.text + " " + (book.chapterByNumber[h.chapter]?.nameAr ?: ""))
        }
        val arr = JSONArray(context.assets.open("nawawi40.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(Doc(Kind.NAWAWI, "الأربعون النووية، حديث ${o.getInt("n")}", o.getString("t")), o.getString("t"))
        }
        for (l in postings.values) l.trim()
        avgLen = lengths.take(docs.size).average().coerceAtLeast(1.0)
        ready = true
    }

    private fun add(d: Doc, indexText: String) {
        val id = docs.size
        docs.add(d)
        val toks = tokens(indexText)
        if (lengths.size <= id) lengths = lengths.copyOf(maxOf(16, lengths.size * 2))
        lengths[id] = toks.size
        val tf = HashMap<String, Int>()
        for (t in toks) tf[t] = (tf[t] ?: 0) + 1
        for ((t, c) in tf) postings.getOrPut(t) { LongList() }.add((id.toLong() shl 16) or minOf(c, 65535).toLong())
    }

    fun search(query: String, k: Int = 5, kinds: Set<Kind>? = null): List<Hit> {
        if (!ready) return emptyList()
        val qt = tokens(query).distinct()
        if (qt.isEmpty()) return emptyList()
        val n = docs.size.toDouble()
        val scores = HashMap<Int, Double>()
        val cover = HashMap<Int, Int>()
        for (t in qt) {
            val p = postings[t] ?: continue
            val idf = ln(1 + (n - p.size + 0.5) / (p.size + 0.5))
            for (pi in 0 until p.size) {
                val e = p[pi]
                val id = (e shr 16).toInt(); val tf = (e and 0xFFFF).toInt()
                val len = lengths[id]
                val s = idf * (tf * 2.2) / (tf + 1.2 * (0.25 + 0.75 * len / avgLen))
                scores[id] = (scores[id] ?: 0.0) + s
                cover[id] = (cover[id] ?: 0) + 1
            }
        }
        // تفضيل الوثائق التي تحوي كل كلمات السؤال
        val matched = scores.entries.map { it.key to it.value }
            .filter { kinds == null || docs[it.first].kind in kinds }
            .filter { (cover[it.first] ?: 0) * 2 >= qt.size }
            .sortedByDescending { it.second }
        // تنويع: على الأكثر 2 من كل نوع في أول النتائج
        val out = ArrayList<Hit>()
        val perKind = HashMap<Kind, Int>()
        for ((id, sc) in matched) {
            val d = docs[id]
            if ((perKind[d.kind] ?: 0) >= 2 && kinds == null) continue
            perKind[d.kind] = (perKind[d.kind] ?: 0) + 1
            out.add(Hit(d, sc))
            if (out.size >= k) break
        }
        return out
    }

    val RULING_WORDS = listOf("يجوز", "حلال", "حرام", "فتوي", "حكم", "يصح", "مكروه", "جائز")
    fun looksLikeRuling(q: String): Boolean { val n = normalize(q); return RULING_WORDS.any { n.contains(it) } }
}
