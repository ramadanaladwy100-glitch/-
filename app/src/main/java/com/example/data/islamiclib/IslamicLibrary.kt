package com.example.data.islamiclib

import android.content.Context
import com.example.R
import org.json.JSONArray
import java.io.File

/** تصنيفات المكتبة الإسلامية */
enum class LibCategory(val id: String, val title: String) {
    AQIDAH("aqidah", "العقيدة"),
    TAFSIR("tafsir", "تفسير وعلوم القرآن"),
    HADITH("hadith", "حديث وسنة"),
    SIRA("sira", "السيرة النبوية"),
    FIQH("fiqh", "الفقه"),
    TAZKIYA("tazkiya", "الرقائق وتزكية النفس");

    companion object {
        fun of(id: String?): LibCategory = entries.firstOrNull { it.id == id } ?: TAZKIYA
    }
}

/**
 * كتاب في المكتبة الإسلامية.
 * [kind]: bundledText (نص جوه التطبيق) / bundledJson (أحاديث جوه التطبيق) / download (ينزل عند أول فتح) / unavailable.
 */
data class IslamicBook(
    val slug: String,
    val name: String,
    val author: String,
    val edition: String,
    val source: String,
    val license: String,
    val licenseUrl: String,
    val category: LibCategory,
    val kind: String,
    val path: String,
    val gzBytes: Long,
    val status: String
) {
    val available: Boolean get() = kind != "unavailable"
    val bundled: Boolean get() = kind == "bundledText" || kind == "bundledJson"
    val needsDownload: Boolean get() = kind == "download"
}

object IslamicLibrary {

    /** الأغلفة: غلاف لكل كتاب بتصميمنا (زخرفة إسلامية وخط عربي، بدون ذوات أرواح). */
    private val COVERS: Map<String, Int> = mapOf(
        "riyad" to R.drawable.lib_riyad,
        "nawawi40" to R.drawable.lib_nawawi40,
        "hisn" to R.drawable.lib_hisn,
        "bukhari" to R.drawable.lib_bukhari,
        "muslim" to R.drawable.lib_muslim,
        "saadi" to R.drawable.lib_saadi,
        "muyassar" to R.drawable.lib_muyassar,
        "fadail" to R.drawable.lib_fadail,
        "sira" to R.drawable.lib_sira,
        "dawa" to R.drawable.lib_dawa,
        "wabil" to R.drawable.lib_wabil,
        "mukhtasar" to R.drawable.lib_mukhtasar,
        "madarij" to R.drawable.lib_madarij,
        "sabirin" to R.drawable.lib_sabirin,
        "raheeq" to R.drawable.lib_raheeq
    )

    fun coverOf(slug: String): Int = COVERS[slug] ?: R.drawable.lib_placeholder

    /** كل الأغلفة موجودة؟ (للتستات: مفيش كتاب بغلاف ناقص) */
    fun coversComplete(books: List<IslamicBook>): Boolean = books.all { COVERS.containsKey(it.slug) }

    fun load(context: Context): List<IslamicBook> {
        val raw = context.assets.open("library/manifest.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            IslamicBook(
                slug = o.getString("slug"),
                name = o.getString("name"),
                author = o.optString("author"),
                edition = o.optString("edition"),
                source = o.optString("source"),
                license = o.optString("license"),
                licenseUrl = o.optString("licenseUrl"),
                category = LibCategory.of(o.optString("category")),
                kind = o.optString("kind"),
                path = o.optString("path"),
                gzBytes = o.optLong("gzBytes"),
                status = o.optString("status", "متاح")
            )
        }
    }

    /** مكان النص بعد التحميل (للكتب الكبيرة). */
    fun fileFor(context: Context, book: IslamicBook): File =
        File(File(context.filesDir, "islamiclib").apply { mkdirs() }, "${book.slug}.txt")
}
