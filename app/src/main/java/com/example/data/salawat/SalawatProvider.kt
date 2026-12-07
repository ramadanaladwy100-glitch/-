package com.example.data.salawat

data class SalawatItem(
    val id: String,
    val title: String,
    val note: String,
    val audioUrl: String
)

object SalawatProvider {

    // تسجيلات حقيقية للصلاة على النبي ﷺ من أرشيف الإنترنت (archive.org)، قابلة للتحميل مجاناً
    // ملاحظة: تسجيل النقشبندي الكامل وابتهال «صلوا على النبي محمد» اتشالوا بطلب صاحب التطبيق،
    // ومفيش أي نسخة منهم جوه الـ APK — التحميل بيتم من الإنترنت وقت اختيار المستخدم.
    val items: List<SalawatItem> = listOf(
        SalawatItem(
            id = "mix_short",
            title = "اللهم صل وسلم على نبينا محمد + صلوا على النبي (٤٥ ثانية)",
            note = "مقطع قصير يجمع الصيغتين",
            audioUrl = "https://archive.org/download/20251214_20251214_1841/%D8%A7%D9%84%D9%84%D9%87%D9%85%20%D8%B5%D9%84%20%D9%88%D8%B3%D9%84%D9%85%20%D8%B9%D9%84%D9%89%20%D9%86%D8%A8%D9%8A%D9%86%D8%A7%20%D9%85%D8%AD%D9%85%D8%AF%20%20%D8%B5%D9%84%D9%88%D8%A7%20%D8%B9%D9%84%D9%89%20%D8%A7%D9%84%D9%86%D8%A8%D9%8A.mp3"
        )
    )

    /** تسجيلات اتشالت نهائيًا: بنمسح ملفاتها المنزّلة واختياراتها من أجهزة المستخدمين عند التحديث */
    val REMOVED_IDS: List<String> = listOf("naqshabandi_full", "sallu_full")
}
