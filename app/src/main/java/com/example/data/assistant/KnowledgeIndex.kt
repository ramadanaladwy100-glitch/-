package com.example.data.assistant

/** تطبيع النص العربي للبحث (بدون تشكيل وبتوحيد الهمزات). */
object KnowledgeIndex {
    fun normalize(s: String): String = s
        .replace(Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]"), "")
        .replace(Regex("[إأآٱ]"), "ا")
        .replace("ة", "ه").replace("ى", "ي").replace("ؤ", "و").replace("ئ", "ي")
        .lowercase()
}
