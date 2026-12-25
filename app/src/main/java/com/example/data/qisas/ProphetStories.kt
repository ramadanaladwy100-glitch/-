package com.example.data.qisas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** آية في القصة: نصها واسم السورة ورقم الآية. */
data class ProphetVerse(val surah: Int, val surahName: String, val ayah: Int, val text: String)

/** حديث في القصة: متنه وكتابه ورقمه ودرجته. */
data class ProphetHadith(val book: String, val number: Int, val grade: String, val text: String)

/** فصل من القصة: عنوان + فقرات + آياته + أحاديثه. */
data class ProphetChapter(
    val number: Int,
    val title: String,
    val paragraphs: List<String>,
    val verses: List<ProphetVerse>,
    val hadiths: List<ProphetHadith>
)

/** قصة نبي كاملة كما هي في الحزمة المعتمدة (assets/prophets). */
data class ProphetStory(
    val id: String,
    val name: String,
    val order: Int,
    val summaryLine: String,
    val intro: String,
    val chapters: List<ProphetChapter>,
    val lessons: List<String>,
    val notes: String,
    val sources: String,
    val limitedMaterial: Boolean,
    val wordCount: Int,
    val verseCount: Int,
    val hadithCount: Int
) {
    /** سطر تحت الاسم في الفهرس. */
    val factsLine: String
        get() = "${chapters.size} فصلًا · $verseCount آية · $hadithCount حديث"
}

/**
 * قصص الأنبياء الـ٢٥ — مادة معتمدة من المستخدم، محفوظة جوه التطبيق (أوفلاين)
 * في assets/prophets: manifest.json + ملف لكل نبي. مفيش تحميل ولا إنترنت.
 */
object ProphetStories {

    const val MANIFEST = "prophets/manifest.json"

    private var cached: List<ProphetStory>? = null

    /** كل القصص بترتيب المانيفست (زمني). */
    fun all(context: Context): List<ProphetStory> {
        cached?.let { return it }
        val loaded = try {
            val root = JSONObject(readAsset(context, MANIFEST))
            val arr = root.optJSONArray("prophets") ?: JSONArray()
            val list = ArrayList<ProphetStory>(arr.length())
            for (i in 0 until arr.length()) {
                val row = arr.getJSONObject(i)
                parse(context, row.optString("id"), row)?.let { list.add(it) }
            }
            list.sortedBy { it.order }
        } catch (_: Throwable) {
            emptyList()
        }
        cached = loaded
        return loaded
    }

    fun byId(context: Context, id: String): ProphetStory? = all(context).firstOrNull { it.id == id }

    /** يفضّي الكاش — للاختبارات. */
    fun clearCache() {
        cached = null
    }

    // ------------------------------------------------------------------ قراءة

    private fun readAsset(context: Context, path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }

    private fun parse(context: Context, id: String, row: JSONObject?): ProphetStory? {
        if (id.isNullOrBlank()) return null
        val body = try {
            JSONObject(readAsset(context, "prophets/$id.json"))
        } catch (_: Throwable) {
            return null
        }
        val chapters = ArrayList<ProphetChapter>()
        val chArr = body.optJSONArray("chapters") ?: JSONArray()
        for (i in 0 until chArr.length()) {
            val c = chArr.getJSONObject(i)
            val verses = ArrayList<ProphetVerse>()
            val vArr = c.optJSONArray("verses") ?: JSONArray()
            for (v in 0 until vArr.length()) {
                val o = vArr.getJSONObject(v)
                val text = o.optString("text").trim()
                if (text.isEmpty()) continue
                verses.add(
                    ProphetVerse(
                        surah = o.optInt("surah"),
                        surahName = o.optString("surah_name"),
                        ayah = o.optInt("ayah"),
                        text = text
                    )
                )
            }
            val hadiths = ArrayList<ProphetHadith>()
            val hArr = c.optJSONArray("hadiths") ?: JSONArray()
            for (h in 0 until hArr.length()) {
                val o = hArr.getJSONObject(h)
                val text = o.optString("text").trim()
                if (text.isEmpty()) continue
                hadiths.add(
                    ProphetHadith(
                        book = o.optString("book"),
                        number = o.optInt("number"),
                        grade = o.optString("grade"),
                        text = text
                    )
                )
            }
            val paragraphs = ArrayList<String>()
            val pArr = c.optJSONArray("paragraphs") ?: JSONArray()
            for (p in 0 until pArr.length()) {
                val t = pArr.optString(p).trim()
                if (t.isNotEmpty()) paragraphs.add(t)
            }
            chapters.add(
                ProphetChapter(
                    number = c.optInt("number", chapters.size + 1),
                    title = c.optString("title").trim(),
                    paragraphs = paragraphs,
                    verses = verses,
                    hadiths = hadiths
                )
            )
        }
        val lessons = ArrayList<String>()
        val lArr = body.optJSONArray("lessons") ?: JSONArray()
        for (l in 0 until lArr.length()) {
            val t = lArr.optString(l).trim()
            if (t.isNotEmpty()) lessons.add(t)
        }
        return ProphetStory(
            id = id,
            name = body.optString("name", row?.optString("name").orEmpty()).trim(),
            order = body.optInt("order", row?.optInt("order") ?: 0),
            summaryLine = body.optString("summary_line").trim(),
            intro = body.optString("intro").trim(),
            chapters = chapters,
            lessons = lessons,
            notes = body.optString("notes").trim(),
            sources = body.optString("sources").trim(),
            limitedMaterial = row?.optBoolean("limited_material") ?: (chapters.sumOf { it.verses.size } < 12),
            wordCount = row?.optInt("word_count") ?: body.optInt("word_count"),
            verseCount = chapters.sumOf { it.verses.size },
            hadithCount = chapters.sumOf { it.hadiths.size }
        )
    }
}
