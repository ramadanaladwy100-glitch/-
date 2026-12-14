package com.example.data.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Calls the app owner's HTTPS proxy. The DeepSeek secret must never be stored in the APK. */
object DeepSeekClient {
    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(50, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    data class Message(val role: String, val content: String)

    suspend fun reply(proxyBaseUrl: String, accessKey: String, messages: List<Message>): String = withContext(Dispatchers.IO) {
        val base = proxyBaseUrl.trim().trimEnd('/')
        require(base.startsWith("https://", ignoreCase = true)) { "عنوان الخادم لازم يبدأ بـ https://" }
        require(accessKey.isNotBlank()) { "مفتاح الوصول مطلوب." }
        require(messages.isNotEmpty()) { "اكتب رسالتك الأول." }

        val jsonMessages = JSONArray()
        messages.takeLast(12).forEach { message ->
            if (message.role == "user" || message.role == "assistant") {
                jsonMessages.put(JSONObject().put("role", message.role).put("content", message.content.take(4000)))
            }
        }
        val payload = JSONObject()
            .put("model", "deepseek-flash")
            .put("messages", jsonMessages)
            .put("stream", false)
            .put("max_tokens", 900)

        val request = Request.Builder()
            .url("$base/v1/chat/completions")
            .header("Accept", "application/json")
            .header("X-App-Key", accessKey.trim())
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                throw IllegalStateException(if (detail.isNotBlank()) detail.take(220) else "تعذر الاتصال بالمساعد (${response.code}).")
            }
            val content = JSONObject(body)
                .optJSONArray("choices")?.optJSONObject(0)
                ?.optJSONObject("message")?.optString("content")
                ?.trim().orEmpty()
            if (content.isBlank()) throw IllegalStateException("وصل رد فارغ من المساعد. جرّب مرة تانية.")
            content
        }
    }
}
