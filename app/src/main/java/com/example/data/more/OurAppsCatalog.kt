package com.example.data.more

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

internal data class OurApp(val id: String, val name: String, val description: String, val url: String, val direct: Boolean)

internal object OurAppsCatalog {
    private const val OWNER_SITE = "ramadanaladwy100-glitch.github.io"
    private const val FEED = "https://$OWNER_SITE/apps/apps.json"
    private val idPattern = Regex("[a-z0-9-]{1,48}")
    // GoFile sends the same HTTP 200 shell for unavailable folders. Only use the
    // two existing folders inspected as accessible for this release. New files should
    // use first-party direct APK URLs so the app can check their bytes at runtime.
    private val reviewedPages = mapOf("cartoon-voice" to "/d/z5A4VstT", "python-zero" to "/d/St3zLE6M")
    private val http = OkHttpClient.Builder().callTimeout(7, TimeUnit.SECONDS).followRedirects(false).build()

    fun parse(json: String): List<OurApp> {
        val array = JSONArray(json)
        return (0 until minOf(array.length(), 40)).mapNotNull { index ->
            val row = array.optJSONObject(index) ?: return@mapNotNull null
            val id = row.optString("id").trim()
            val name = row.optString("name").trim()
            val description = row.optString("tag").trim().ifBlank { row.optString("desc").trim() }
            if (!idPattern.matches(id) || id == "tarteeli" || name.isBlank() || description.isBlank() || row.optString("status") != "available") return@mapNotNull null
            val url = listOf(row.optString("apkUrl"), row.optString("download"))
                .mapNotNull { it.toHttpUrlOrNull() }.firstOrNull { allow(id, it) } ?: return@mapNotNull null
            OurApp(id, name.take(80), description.take(110), url.toString(), isDirect(url))
        }.distinctBy { it.id }
    }

    private fun isDirect(url: HttpUrl) = url.host == OWNER_SITE && url.encodedPath.startsWith("/apps/apk/") && url.encodedPath.endsWith(".apk", ignoreCase = true)

    private fun allow(id: String, url: HttpUrl): Boolean = url.isHttps && url.port == 443 &&
        url.username.isEmpty() && url.password.isEmpty() && url.query == null && url.fragment == null &&
        (isDirect(url) || (url.host == "gofile.io" && reviewedPages[id] == url.encodedPath))

    suspend fun load(): List<OurApp> = withContext(Dispatchers.IO) {
        val rows = http.newCall(Request.Builder().url(FEED).build()).execute().use { response ->
            check(response.isSuccessful) { "Catalog unavailable" }
            val body = checkNotNull(response.body)
            val source = body.source()
            check(!source.request(128 * 1024L)) { "Catalog too large" }
            parse(source.readUtf8())
        }
        // Cap concurrent probes to avoid one bad server blocking the screen for every app.
        coroutineScope { rows.take(12).map { app -> async { app.takeIf { isReachable(it) } } }.awaitAll().filterNotNull() }
    }

    private fun isReachable(app: OurApp): Boolean = runCatching {
        val request = Request.Builder().url(app.url).apply { if (app.direct) header("Range", "bytes=0-3") }.build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return false
            if (!app.direct) return response.header("Content-Type")?.startsWith("text/html") == true
            val source = response.body?.source() ?: return false
            source.request(4) && source.readByteArray(4).contentEquals(byteArrayOf(0x50, 0x4b, 0x03, 0x04))
        }
    }.getOrDefault(false)
}
