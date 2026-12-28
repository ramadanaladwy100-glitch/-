package com.example.data.notifications

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * سجل منظم لدورة حياة الأذان والاختبار على الجهاز نفسه:
 * جدولة ← استقبال ← تشغيل الخدمة ← بدء الصوت ← اكتمال الصوت (أو فشل/تجاوز/فوات).
 */
object AdhanEventLog {
    private const val PREFS = "tarteeli_adhan_event_log"
    private const val KEY_EVENTS = "events_json"
    private const val MAX_EVENTS = 30

    const val STAGE_SCHEDULED = "SCHEDULED"
    const val STAGE_CANCELLED = "CANCELLED"
    const val STAGE_RECEIVED = "RECEIVED"
    const val STAGE_SERVICE_STARTED = "SERVICE_STARTED"
    const val STAGE_AUDIO_STARTED = "AUDIO_STARTED"
    const val STAGE_AUDIO_COMPLETED = "AUDIO_COMPLETED"
    const val STAGE_DEDUP_SKIPPED = "DEDUP_SKIPPED"
    const val STAGE_MISSED = "MISSED"
    const val STAGE_FAILED = "FAILED"
    const val STAGE_SYSTEM = "SYSTEM"

    data class Event(
        val ts: Long,
        val stage: String,
        val key: String,
        val detail: String
    ) {
        fun stageArabic(): String = when (stage) {
            STAGE_SCHEDULED -> "تمت الجدولة"
            STAGE_CANCELLED -> "تم الإلغاء"
            STAGE_RECEIVED -> "وصل التنبيه"
            STAGE_SERVICE_STARTED -> "بدأت خدمة الصوت"
            STAGE_AUDIO_STARTED -> "بدأ تشغيل الأذان"
            STAGE_AUDIO_COMPLETED -> "اكتمل الأذان بنجاح"
            STAGE_DEDUP_SKIPPED -> "تم منع التكرار"
            STAGE_MISSED -> "فات الموعد"
            STAGE_FAILED -> "فشل"
            STAGE_SYSTEM -> "النظام"
            else -> stage
        }

        fun timeText(): String = SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(Date(ts))
    }

    @Synchronized
    fun record(c: Context, stage: String, key: String, detail: String) {
        try {
            val prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val arr = runCatching { JSONArray(prefs.getString(KEY_EVENTS, "[]") ?: "[]") }.getOrDefault(JSONArray())
            val obj = JSONObject()
                .put("ts", System.currentTimeMillis())
                .put("stage", stage)
                .put("key", key)
                .put("detail", detail.take(220))
            val updated = JSONArray().put(obj)
            val keep = (MAX_EVENTS - 1).coerceAtMost(arr.length())
            for (i in 0 until keep) {
                arr.optJSONObject(i)?.let { updated.put(it) }
            }
            prefs.edit().putString(KEY_EVENTS, updated.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    fun recent(c: Context, limit: Int = MAX_EVENTS): List<Event> {
        return try {
            val prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val arr = JSONArray(prefs.getString(KEY_EVENTS, "[]") ?: "[]")
            val count = limit.coerceAtMost(arr.length())
            buildList(count) {
                for (i in 0 until count) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        Event(
                            ts = o.optLong("ts", 0L),
                            stage = o.optString("stage", ""),
                            key = o.optString("key", ""),
                            detail = o.optString("detail", "")
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun clear(c: Context) {
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_EVENTS).apply()
        } catch (_: Throwable) {
        }
    }

    fun report(c: Context, limit: Int = 15): String {
        val list = recent(c, limit)
        if (list.isEmpty()) return "لا توجد أحداث مسجلة بعد."
        return list.joinToString("\n") { ev ->
            val label = if (ev.key.isBlank()) "" else " [${AlarmClock.label(ev.key)}]"
            "• ${ev.timeText()} — ${ev.stageArabic()}$label: ${ev.detail}"
        }
    }
}
