package com.example.data.quran

import android.content.Context
import com.example.data.model.Ayah
import com.example.data.model.QuranPage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Real Quran text (Uthmani script) and Tafsir Al-Muyassar, bundled offline in assets/quran.
 * Source: api.alquran.cloud editions quran-uthmani and ar.muyassar (6236 ayahs, 114 surahs).
 */
object QuranSurahTextProvider {
    private var appContext: Context? = null
    private val cache = HashMap<Int, List<Ayah>>()
    private var pageStarts: List<Pair<Int, Int>>? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun readAsset(name: String): String? {
        val c = appContext ?: return null
        return try {
            c.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun getAyahsForSurah(surahNumber: Int): List<Ayah> {
        cache[surahNumber]?.let { return it }
        val surah = QuranDataProvider.surahList.find { it.number == surahNumber } ?: return emptyList()
        val raw = readAsset("quran/$surahNumber.json") ?: return emptyList()
        val arr = JSONObject(raw).getJSONArray("a")
        val startGlobal = QuranDataProvider.surahList.filter { it.number < surahNumber }.sumOf { it.versesCount }
        val list = ArrayList<Ayah>(arr.length())
        val mokh: JSONArray? = try { readAsset("quran_mokhtasar/$surahNumber.json")?.let { JSONObject(it).getJSONArray("a") } } catch (_: Exception) { null }
        for (i in 0 until arr.length()) {
            val row = arr.getJSONArray(i)
            val text = row.getString(0)
            list.add(
                Ayah(
                    numberInSurah = i + 1,
                    globalNumber = startGlobal + i + 1,
                    surahNumber = surahNumber,
                    surahName = surah.name,
                    text = text,
                    cleanText = QuranDataProvider.normalizeArabic(text),
                    page = row.getInt(1),
                    juz = row.getInt(2),
                    hizb = (row.getInt(3) + 3) / 4,
                    tafsir = row.getString(4),
                    tafsir2 = if (mokh != null && i < mokh.length()) mokh.optString(i, "") else ""
                )
            )
        }
        cache[surahNumber] = list
        return list
    }

    @Synchronized
    private fun starts(): List<Pair<Int, Int>> {
        pageStarts?.let { return it }
        val raw = readAsset("quran/pages.json") ?: return emptyList()
        val arr = JSONArray(raw)
        val l = (0 until arr.length()).map { arr.getJSONArray(it).let { p -> p.getInt(0) to p.getInt(1) } }
        pageStarts = l
        return l
    }

    /** أول آية على الصفحة: (رقم السورة، رقم الآية). */
    fun pageStart(page: Int): Pair<Int, Int>? = starts().getOrNull(page.coerceIn(1, 604) - 1)

    /** Ayahs that actually sit on the given Madani mushaf page (1..604). */
    fun getPage(pageNumber: Int): QuranPage {
        val page = pageNumber.coerceIn(1, 604)
        val s = starts()
        val ayahs = ArrayList<Ayah>()
        if (s.isNotEmpty()) {
            val (sn, an) = s[page - 1]
            val end = if (page < 604) s[page] else null
            var curS = sn
            var curA = an
            while (curS <= 114) {
                val list = getAyahsForSurah(curS)
                if (list.isEmpty()) break
                var done = false
                for (a in list) {
                    if (curS == sn && a.numberInSurah < an) continue
                    if (curS > sn && a.numberInSurah < 1) continue
                    if (end != null && a.surahNumber == end.first && a.numberInSurah >= end.second) { done = true; break }
                    ayahs.add(a)
                }
                if (done) break
                if (end == null && curS == 114) break
                curS++
                curA = 1
            }
        }
        val first = ayahs.firstOrNull()
        return QuranPage(
            pageNumber = page,
            juzNumber = first?.juz ?: 1,
            hizbNumber = first?.hizb ?: 1,
            surahName = first?.surahName ?: "",
            ayahs = ayahs
        )
    }
}
