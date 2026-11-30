package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class IslamQaAnswer(
    val questionTitle: String,
    val answerText: String,
    val sourceUrl: String
)

sealed class IslamQaResult {
    data class Success(val answer: IslamQaAnswer) : IslamQaResult()
    object NoMatch : IslamQaResult()
    object NetworkError : IslamQaResult()
}

object IslamQaParser {

    private val ANSWER_URL = Regex("""https?://islamqa\.info/ar/answers/(\d+)(/[^\s"<)\\]+)?""")

    /** First islamqa.info Arabic answer link found in a search results page. */
    fun extractFirstAnswerUrl(searchHtml: String): String? {
        val m = ANSWER_URL.find(searchHtml) ?: return null
        return "https://islamqa.info/ar/answers/${m.groupValues[1]}"
    }

    /** Question title + answer text from an islamqa answer page (JSON-LD QAPage). */
    fun extractAnswer(answerHtml: String, sourceUrl: String): IslamQaAnswer? {
        val ld = Regex("""<script type="application/ld\+json">([\s\S]*?)</script>""").find(answerHtml)
            ?: return null
        return try {
            val root = JSONObject(ld.groupValues[1])
            val q = root.getJSONObject("mainEntity")
            val title = q.optString("name").ifBlank { return null }
            val accepted = q.optJSONObject("acceptedAnswer") ?: return null
            val rawText = accepted.optString("text")
            val text = stripHtml(rawText)
            if (text.isBlank()) null else IslamQaAnswer(title, text, sourceUrl)
        } catch (_: Exception) {
            null
        }
    }

    fun stripHtml(html: String): String {
        // decode entities first so encoded tags become real tags we can strip
        var t = androidTextDecode(html)
        t = t.replace(Regex("""<script[\s\S]*?</script>"""), " ")
        t = t.replace(Regex("""<style[\s\S]*?</style>"""), " ")
        t = t.replace(Regex("""<br\s*/?>"""), "\n")
        t = t.replace(Regex("""</p>"""), "\n\n")
        t = t.replace(Regex("""<[^>]+>"""), "")
        t = t.replace(Regex("""[ \t]+"""), " ")
        t = t.replace(Regex("""\n\s*\n\s*\n+"""), "\n\n")
        return t.trim()
    }

    private fun androidTextDecode(s: String): String {
        var t = s
        t = t.replace("&quot;", "\"").replace("&amp;", "&").replace("&lt;", "<")
            .replace("&gt;", ">").replace("&#39;", "'").replace("&apos;", "'")
            .replace("&nbsp;", " ")
        t = Regex("""&#(\d+);""").replace(t) { m ->
            m.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
        }
        return t
    }
}

class IslamQaService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * يبحث في إجابات موقع الإسلام سؤال وجواب (islamqa.info) ويجيب بأقرب إجابة مطابقة.
     * البحث يمر عبر محرك بحث عام مفلتر على الموقع، ثم تُجلب صفحة الإجابة نفسها من الموقع.
     */
    suspend fun searchAnswer(query: String): IslamQaResult = withContext(Dispatchers.IO) {
        try {
            val q = URLEncoder.encode("site:islamqa.info $query", "UTF-8")
            val searchReq = Request.Builder()
                .url("https://lite.duckduckgo.com/lite/?q=$q")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
                .build()
            val searchHtml = client.newCall(searchReq).execute().use { r ->
                if (!r.isSuccessful) return@withContext IslamQaResult.NetworkError
                r.body?.string() ?: return@withContext IslamQaResult.NetworkError
            }
            val answerUrl = IslamQaParser.extractFirstAnswerUrl(searchHtml)
                ?: return@withContext IslamQaResult.NoMatch

            val answerReq = Request.Builder()
                .url(answerUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
                .build()
            val answerHtml = client.newCall(answerReq).execute().use { r ->
                if (!r.isSuccessful) return@withContext IslamQaResult.NetworkError
                r.body?.string() ?: return@withContext IslamQaResult.NetworkError
            }
            val answer = IslamQaParser.extractAnswer(answerHtml, answerUrl)
                ?: return@withContext IslamQaResult.NoMatch
            IslamQaResult.Success(answer)
        } catch (_: Exception) {
            IslamQaResult.NetworkError
        }
    }
}
