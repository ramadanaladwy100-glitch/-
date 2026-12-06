package com.example.data.more

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import org.json.JSONObject

// Versioned, portable data only. No database files, secrets, paths or executable content.
data class BackupData(
    val format: String = "tarteeli-backup", val version: Int = 1,
    val stats: UserStatsEntity? = null,
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val khatmat: List<KhatmaEntity> = emptyList(),
    val preferences: Map<String, String> = emptyMap()
)
object BackupStore {
    private val allowed = listOf("tarteeli_more", "tarteeli_mushaf", "tarteeli_profile", "tarteeli_notifications", "tarteeli_salawat")
    private val adapter = Moshi.Builder().add(KotlinJsonAdapterFactory()).build().adapter(BackupData::class.java)
    suspend fun export(c: Context, uri: Uri) {
        val dao = TarteeliDatabase.getDatabase(c).tarteeliDao()
        val prefs = allowed.associateWith { file ->
            val obj = JSONObject()
            c.getSharedPreferences(file, Context.MODE_PRIVATE).all.forEach { (k, v) ->
                val type = when(v) { is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; is Set<*> -> "set"; else -> "s" }
                obj.put(k, JSONObject().put("type", type).put("value", if (v is Set<*>) org.json.JSONArray(v.toList()) else v))
            }
            obj.toString()
        }
        val data = BackupData(stats = dao.getUserStatsOnce(), bookmarks = dao.getAllBookmarks().first(), khatmat = dao.getAllKhatmat().first(), preferences = prefs)
        c.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(adapter.toJson(data)) }
    }
    suspend fun restore(c: Context, uri: Uri) {
        val text = c.contentResolver.openInputStream(uri)!!.use { input ->
            val bytes = input.readBytesLimited(5 * 1024 * 1024)
            String(bytes, Charsets.UTF_8)
        }
        val data = adapter.fromJson(text) ?: error("Invalid backup")
        require(data.format == "tarteeli-backup" && data.version == 1)
        require(data.bookmarks.size <= 10000 && data.khatmat.size <= 1000)
        require(data.bookmarks.all { it.surahNumber in 1..114 && it.ayahNumber in 1..286 && it.pageNumber in 1..604 })
        require(data.khatmat.all { it.totalPages > 0 && it.currentPagesRead in 0..it.totalPages })
        val parsed = data.preferences.filterKeys { it in allowed }.mapValues { JSONObject(it.value) }
        // Validate every preference before touching existing data.
        parsed.forEach { (_, obj) -> obj.keys().forEach { key ->
            val v = obj.getJSONObject(key)
            when(v.getString("type")) { "b" -> v.getBoolean("value"); "i" -> v.getInt("value"); "l" -> v.getLong("value"); "f" -> v.getDouble("value"); "set" -> v.getJSONArray("value"); "s" -> v.getString("value"); else -> error("Invalid preference") }
        } }
        val db = TarteeliDatabase.getDatabase(c); val dao = db.tarteeliDao()
        db.withTransaction {
            dao.clearBackupBookmarks(); dao.clearBackupKhatmat()
            data.stats?.let { dao.insertOrUpdateUserStats(it.copy(id = 1)) }
            data.bookmarks.forEach { dao.insertBookmark(it) }
            data.khatmat.forEach { dao.insertKhatma(it) }
        }
        parsed.forEach { (file, obj) ->
            val e = c.getSharedPreferences(file, Context.MODE_PRIVATE).edit().clear()
            obj.keys().forEach { key ->
                val v = obj.getJSONObject(key)
                when(v.getString("type")) {
                    "b" -> e.putBoolean(key, v.getBoolean("value")); "i" -> e.putInt(key, v.getInt("value"))
                    "l" -> e.putLong(key, v.getLong("value")); "f" -> e.putFloat(key, v.getDouble("value").toFloat())
                    "set" -> { val a = v.getJSONArray("value"); e.putStringSet(key, (0 until a.length()).map { a.getString(it) }.toSet()) }
                    else -> e.putString(key, v.getString("value"))
                }
            }
            check(e.commit())
        }
        com.example.data.notifications.AdhanNotificationScheduler.cancelAll(c)
        com.example.data.notifications.SalawatScheduler.reschedule(c, force = true)
        ReminderScheduler.rescheduleAll(c)
    }
    private fun java.io.InputStream.readBytesLimited(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192)
        while (true) { val n = read(buf); if (n < 0) break; require(out.size() + n <= limit); out.write(buf, 0, n) }
        return out.toByteArray()
    }
}
