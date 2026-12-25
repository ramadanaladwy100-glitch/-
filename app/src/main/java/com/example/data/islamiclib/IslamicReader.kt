package com.example.data.islamiclib

import android.content.Context
import org.json.JSONObject
import java.io.File

/** صفحة في القارئ: عنوان اختياري + نصها. */
data class LibPage(val index: Int, val title: String?, val body: String)

/** نتيجة بحث جوه كتاب. */
data class LibHit(val page: Int, val snippet: String)

object IslamicReader {

    private const val PAGE_CHARS = 950

    // ---------------------------------------------------------------- تحميل النص

    /** نص الكتاب كامل (من الأصول أو من الملف اللي نزّلناه). */
    fun rawText(context: Context, book: IslamicBook): String? = try {
        when {
            // نصوص الأصول بتتقرا زي ما هي (aapt بيضغطها في الـAPK أصلاً)
            book.kind == "bundledText" ->
                context.assets.open(book.path).bufferedReader().readText()
            book.kind == "download" -> {
                val f = IslamicLibrary.fileFor(context, book)
                if (f.exists()) f.readText() else null
            }
            else -> null
        }
    } catch (_: Throwable) {
        null
    }

    /**
     * قص الكتب الكبيرة لمكتبات الأحاديث: بنقرا الأصول الموجودة أصلاً في التطبيق
     * (صحيح البخاري وصحيح مسلم) بدل ما ننزّلها تاني.
     */
    fun hadithPages(context: Context, book: IslamicBook): List<LibPage>? = try {
        val raw = context.assets.open(book.path).bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val chapters = root.optJSONArray("chapters")
        val hadiths = root.optJSONArray("hadiths") ?: return null
        val chapterNames = HashMap<String, String>()
        if (chapters != null) {
            for (i in 0 until chapters.length()) {
                val c = chapters.getJSONObject(i)
                chapterNames[c.optString("n")] = c.optString("ar")
            }
        }
        val pages = ArrayList<LibPage>()
        var buf = StringBuilder()
        var title: String? = null
        var count = 0
        fun flush() {
            if (buf.isNotBlank()) {
                pages.add(LibPage(pages.size, title, buf.toString().trim()))
                buf = StringBuilder()
                count = 0
            }
        }
        for (i in 0 until hadiths.length()) {
            val h = hadiths.getJSONObject(i)
            val ch = h.optString("b")
            if (count == 0) title = chapterNames[ch]
            buf.append("• ").append(h.optString("n")).append(". ").append(h.optString("t").trim()).append("\n\n")
            count++
            if (buf.length >= PAGE_CHARS) flush()
        }
        flush()
        pages
    } catch (_: Throwable) {
        null
    }

    /** يقسّم نص عادي لصفحات: بيلزق الأسطر المقطوعة جوه الفقرة ويحترم عناوين الصفحات [جزء/صفحة]. */
    fun paginate(text: String): List<LibPage> {
        val blocks = ArrayList<String>()
        val sb = StringBuilder()
        for (rawLine in text.split('\n')) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                if (sb.isNotBlank()) { blocks.add(sb.toString().trim()); sb.setLength(0) }
                continue
            }
            if (line.startsWith("[")) {
                if (sb.isNotBlank()) { blocks.add(sb.toString().trim()); sb.setLength(0) }
                blocks.add(line)
                continue
            }
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(line)
        }
        if (sb.isNotBlank()) blocks.add(sb.toString().trim())

        val pages = ArrayList<LibPage>()
        var body = StringBuilder()
        var title: String? = null
        for (b in blocks) {
            if (b.startsWith("[")) {
                if (body.isNotBlank()) {
                    pages.add(LibPage(pages.size, title, body.toString().trim()))
                    body = StringBuilder()
                }
                title = b
                continue
            }
            body.append(b).append("\n\n")
            if (body.length >= PAGE_CHARS) {
                pages.add(LibPage(pages.size, title, body.toString().trim()))
                body = StringBuilder()
            }
        }
        if (body.isNotBlank()) pages.add(LibPage(pages.size, title, body.toString().trim()))
        if (pages.isEmpty() && text.isNotBlank()) pages.add(LibPage(0, null, text.trim()))
        return pages
    }

    /** صفحات الكتاب: أحاديث لو الكتاب من مكتبة الأحاديث، وإلا نص عادي. */
    fun pages(context: Context, book: IslamicBook): List<LibPage> {
        if (book.kind == "bundledJson") {
            hadithPages(context, book)?.let { if (it.isNotEmpty()) return it }
        }
        val text = rawText(context, book) ?: return emptyList()
        return paginate(text)
    }

    /** تشكيل عربي بنشيله قبل البحث عشان «الوحي» تلاقي «الْوَحْي». */
    private fun isDiacritic(ch: Char): Boolean =
        (ch in '\u064B'..'\u0652') || ch == '\u0670' || (ch in '\u06D6'..'\u06ED') || ch == '\u0640'

    /** نص مطبّع + خريطة ترجع كل حرف لأصله (عشان نطلّع المقتطف من النص الأصلي). */
    private fun normalize(text: String): Pair<String, IntArray> {
        val sb = StringBuilder(text.length)
        val map = IntArray(text.length)
        var n = 0
        for (i in text.indices) {
            val ch = text[i]
            if (isDiacritic(ch)) continue
            // توحيد الحروف اللي بتتكتب بأكتر من شكل في النصوص القديمة
            sb.append(
                when (ch) {
                    'ى' -> 'ي'
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    else -> ch.lowercaseChar()
                }
            )
            map[n++] = i
        }
        return sb.toString() to map.copyOf(n)
    }

    /** بحث داخل الكتاب — بيتجاهل التشكيل وعلامات الضبط. */
    fun search(pages: List<LibPage>, query: String, limit: Int = 60): List<LibHit> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val normQuery = normalize(q).first
        if (normQuery.isBlank()) return emptyList()
        val hits = ArrayList<LibHit>()
        for (p in pages) {
            val (norm, map) = normalize(p.body)
            val at = norm.indexOf(normQuery)
            if (at >= 0) {
                val orig = map[at]
                val from = (orig - 40).coerceAtLeast(0)
                val to = (orig + normQuery.length + 60).coerceAtMost(p.body.length)
                hits.add(LibHit(p.index, "…" + p.body.substring(from, to).replace('\n', ' ') + "…"))
                if (hits.size >= limit) break
            }
        }
        return hits
    }
}

/** تفضيلات القراءة: المفضلة، آخر صفحة لكل كتاب، حجم الخط، الوضع الليلي. */
object LibPrefs {
    private const val PREFS = "tarteeli_islamic_lib"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favorites(c: Context): Set<String> = p(c).getStringSet("favorites", emptySet()) ?: emptySet()

    fun toggleFavorite(c: Context, slug: String): Boolean {
        val now = favorites(c).toMutableSet()
        val added = if (now.contains(slug)) { now.remove(slug); false } else { now.add(slug); true }
        p(c).edit().putStringSet("favorites", now).apply()
        return added
    }

    fun lastPage(c: Context, slug: String): Int = p(c).getInt("page_$slug", 0)

    fun setLastPage(c: Context, slug: String, page: Int) {
        p(c).edit().putInt("page_$slug", page).apply()
    }

    fun fontScale(c: Context): Float = p(c).getFloat("font_scale", 1f).coerceIn(0.8f, 2.2f)

    fun setFontScale(c: Context, v: Float) {
        p(c).edit().putFloat("font_scale", v.coerceIn(0.8f, 2.2f)).apply()
    }

    fun night(c: Context): Boolean = p(c).getBoolean("night", false)

    fun setNight(c: Context, on: Boolean) {
        p(c).edit().putBoolean("night", on).apply()
    }

    fun downloaded(context: Context, book: IslamicBook): Boolean =
        book.kind == "download" && IslamicLibrary.fileFor(context, book).let { it.exists() && it.length() > 0L }

    fun saveDownloaded(context: Context, book: IslamicBook, text: String): File {
        val f = IslamicLibrary.fileFor(context, book)
        f.writeText(text)
        return f
    }
}
