package com.example.data.salawat

data class SalawatItem(
    val id: String,
    val title: String,
    val note: String,
    val audioUrl: String
)

object SalawatProvider {

    // تسجيلات حقيقية للصلاة على النبي ﷺ من أرشيف الإنترنت (archive.org)، قابلة للتحميل مجاناً
    val items: List<SalawatItem> = listOf(
        SalawatItem(
            id = "naqshabandi_full",
            title = "اللهم صلي وسلم على نبينا محمد — النقشبندي (كامل، ١٨ دقيقة)",
            note = "التسجيل الشهير المتداول في مكبرات المساجد، مكرر ١٠٠ مرة",
            audioUrl = "https://archive.org/download/K.I.S.S1/%D8%A7%D9%84%D9%84%D9%87%D9%85%20%D8%B5%D9%84%D9%8A%20%D9%88%D8%B3%D9%84%D9%85%20%D8%B9%D9%84%D9%89%20%D9%86%D8%A8%D9%8A%D9%86%D8%A7%20%D9%85%D8%AD%D9%85%D8%AF100%D9%85%D8%B1%D9%87%20%D9%85%D9%83%D8%B1%D8%B1%D9%87%20%20%20%D8%A8%D8%B5%D9%88%D8%AA%20%D8%A7%D9%84%D9%86%D9%82%D8%B4%D8%A8%D9%86%D8%AF%D9%8A.mp3"
        ),
        SalawatItem(
            id = "sallu_full",
            title = "صلوا على النبي محمد (كامل، ٤ دقائق ونصف)",
            note = "ابتهال صلوات متداول",
            audioUrl = "https://archive.org/download/20260626_20260626_1017/%D8%B5%D9%84%D9%88%D8%A7%20%D8%B9%D9%84%D9%89%20%D8%A7%D9%84%D9%86%D8%A8%D9%8A%20%D9%85%D8%AD%D9%85%D8%AF.mp3"
        ),
        SalawatItem(
            id = "mix_short",
            title = "اللهم صل وسلم على نبينا محمد + صلوا على النبي (٤٥ ثانية)",
            note = "مقطع قصير يجمع الصيغتين",
            audioUrl = "https://archive.org/download/20251214_20251214_1841/%D8%A7%D9%84%D9%84%D9%87%D9%85%20%D8%B5%D9%84%20%D9%88%D8%B3%D9%84%D9%85%20%D8%B9%D9%84%D9%89%20%D9%86%D8%A8%D9%8A%D9%86%D8%A7%20%D9%85%D8%AD%D9%85%D8%AF%20%20%D8%B5%D9%84%D9%88%D8%A7%20%D8%B9%D9%84%D9%89%20%D8%A7%D9%84%D9%86%D8%A8%D9%8A.mp3"
        )
    )
}
