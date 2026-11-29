package com.example.data.model

data class CommunityQuestion(
    val id: Long = 0,
    val authorName: String,
    val authorAvatarSeed: String,
    val title: String,
    val content: String,
    val category: String, // "فقه", "عقيدة", "تدبر قرآني", "حديث", "سيرة", "عام"
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val answersCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isSolved: Boolean = false,
    val answers: List<CommunityAnswer> = emptyList()
)

data class CommunityAnswer(
    val id: Long = 0,
    val questionId: Long,
    val authorName: String,
    val authorTitle: String = "باحث شرعي",
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isBestAnswer: Boolean = false
)

data class DuaItem(
    val id: Int,
    val title: String,
    val arabicText: String,
    val source: String,
    val dayOfWeek: String
)
