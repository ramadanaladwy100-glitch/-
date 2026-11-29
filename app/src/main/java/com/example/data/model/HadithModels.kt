package com.example.data.model

data class HadithBook(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val iconEmoji: String,
    val totalHadiths: Int,
    val chaptersCount: Int
)

data class HadithChapter(
    val id: String,
    val bookId: String,
    val number: Int,
    val name: String,
    val hadithCount: Int
)

data class HadithItem(
    val id: String,
    val bookId: String,
    val bookName: String,
    val chapterId: String,
    val chapterName: String,
    val hadithNumber: Int,
    val narrator: String,
    val matn: String,
    val explanation: String,
    val grade: String,
    val reference: String,
    val benefits: List<String> = emptyList(),
    val isFavorite: Boolean = false
)

enum class SeerahEra(val title: String, val badgeColor: String) {
    MAKKAH("العهد المكي", "#1B5E20"),
    MADINAH("العهد المدني", "#00796B"),
    SHAMAIL("الشمائل والأخلاق المحمدية", "#C5A059"),
    LESSONS("مواقف وعِبر خالدة", "#D97706")
}

data class SeerahItem(
    val id: String,
    val era: SeerahEra,
    val orderIndex: Int,
    val title: String,
    val period: String,
    val summary: String,
    val storyContent: String,
    val keyEvents: List<String>,
    val authenticHadithRef: String = "",
    val lessonsLearned: List<String>
)
