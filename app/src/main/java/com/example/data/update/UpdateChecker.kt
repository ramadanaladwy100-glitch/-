package com.example.data.update

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** A newer public build, read from the small version file in the public download repo. */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val url: String,
    val notes: String,
    val sizeMb: Int
)

/**
 * Checks the public download repo for a newer build. Only the public (dist) build runs this.
 * The payload is a few hundred bytes, fetched at most once a day.
 */
object UpdateChecker {

    /** ملف واحد لكل التطبيقات على GitHub Pages؛ نقرأ منه سطر تطبيقنا فقط */
    const val VERSION_URL = "https://ramadanaladwy100-glitch.github.io/apps/apps.json"
    const val APP_ID = "tarteeli"

    private const val PREFS = "tarteeli_update"
    private const val KEY_LAST = "last_check"
    private const val KEY_SNOOZE = "snooze_until"
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    /** الفحص التلقائي كل ٦ ساعات بدل يوم */
    private const val CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    private const val MAX_BYTES = 32768

    fun shouldCheck(c: Context, force: Boolean = false): Boolean {
        if (force) return true
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - p.getLong(KEY_LAST, 0L) < CHECK_INTERVAL_MS) return false
        if (now < p.getLong(KEY_SNOOZE, 0L)) return false
        return true
    }

    fun markChecked(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST, System.currentTimeMillis()).apply()
    }

    fun snooze(c: Context, days: Int = 3) {
        val until = System.currentTimeMillis() + days * DAY_MS
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_SNOOZE, until).apply()
    }

    /** Pure parse so it can be unit-tested without a network. Null means "nothing to offer". */
    fun parse(json: String, installedVersionCode: Int): UpdateInfo? {
        if (json.isBlank() || json.length > MAX_BYTES) return null
        return try {
            val text = json.trim()
            var o: JSONObject? = null
            var vc = 0
            if (text.startsWith("[")) {
                // لو فيه أكتر من سطر لنفس التطبيق، نختار الأعلى رقمًا
                val arr = org.json.JSONArray(text)
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    if (item.optString("id", "") != APP_ID) continue
                    val v = effectiveVersionCode(item)
                    if (v > vc) { o = item; vc = v }
                }
            } else {
                o = JSONObject(text)
                vc = effectiveVersionCode(o)
            }
            if (o == null) return null
            val url = o.optString("apkUrl", "").ifBlank { o.optString("download", "") }.ifBlank { o.optString("url", "") }.trim()
            if (vc <= installedVersionCode || url.isEmpty() || !url.startsWith("https://")) return null
            UpdateInfo(
                versionCode = vc,
                versionName = o.optString("versionName", ""),
                url = url,
                notes = o.optString("notes", "").ifBlank { "فيه نسخة جديدة من ترتيلي. اضغط للتحميل." },
                sizeMb = o.optInt("sizeMb", 0)
            )
        } catch (_: Exception) {
            null
        }
    }

    /** رقم النسخة: versionCode، وإلا حقل version لو رقم صحيح (زي "217")، وإلا صفر. */
    private fun effectiveVersionCode(o: JSONObject): Int {
        val explicit = o.optInt("versionCode", 0)
        if (explicit > 0) return explicit
        return o.optString("version", "").trim().toIntOrNull() ?: 0
    }

    /** نتيجة الفحص: فشل (مفيش نت مثلاً) أو تم الفحص (وفيه تحديث أو لأ) */
    class CheckResult(val ok: Boolean, val info: UpdateInfo?)

    fun check(installedVersionCode: Int): CheckResult {
        val text = fetchText() ?: return CheckResult(false, null)
        return CheckResult(true, parse(text, installedVersionCode))
    }

    fun fetch(installedVersionCode: Int): UpdateInfo? = check(installedVersionCode).info

    /** One small HTTPS GET. Null on any failure: no network, timeout, bad HTTP status. */
    private fun fetchText(): String? {
        var conn: HttpURLConnection? = null
        return try {
            val c = (URL(VERSION_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
            }
            conn = c
            c.useCaches = false
            if (c.responseCode !in 200..299) return null
            val text = c.inputStream.bufferedReader().use { r ->
                val sb = StringBuilder()
                val buf = CharArray(1024)
                while (sb.length < MAX_BYTES) {
                    val n = r.read(buf)
                    if (n <= 0) break
                    sb.append(buf, 0, n)
                }
                sb.toString()
            }
            text
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) {}
        }
    }
}
