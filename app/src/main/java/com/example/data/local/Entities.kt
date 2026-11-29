package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalTasbeehCount: Long = 0,
    val totalPagesRead: Int = 0,
    val streakDays: Int = 1,
    val dailyWirdTargetPages: Int = 10,
    val todayWirdPagesRead: Int = 0,
    val lastReadSurahNumber: Int = 1,
    val lastReadSurahName: String = "الفاتحة",
    val lastReadAyahNumber: Int = 1,
    val lastReadPageNumber: Int = 1,
    val totalRadioListeningMinutes: Int = 0,
    val totalKhatmatCount: Int = 0,
    val lastActiveDateStr: String = ""
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val note: String,
    val colorHex: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "khatmat")
data class KhatmaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val currentPagesRead: Int = 0,
    val totalPages: Int = 604,
    val startDate: Long = System.currentTimeMillis(),
    val targetDays: Int = 30,
    val isCompleted: Boolean = false
)

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reciterId: String,
    val reciterName: String,
    val surahNumber: Int,
    val surahName: String,
    val audioUrl: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_questions")
data class CommunityQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorName: String,
    val authorAvatarSeed: String,
    val title: String,
    val content: String,
    val category: String,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isSolved: Boolean = false
)

@Entity(tableName = "community_answers")
data class CommunityAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val authorName: String,
    val authorTitle: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val isBestAnswer: Boolean = false
)

@Entity(tableName = "tasbeeh_logs")
data class TasbeehLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dhikrText: String,
    val count: Int,
    val dateStr: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_hadiths")
data class FavoriteHadithEntity(
    @PrimaryKey val hadithId: String,
    val bookId: String,
    val bookName: String,
    val matn: String,
    val narrator: String,
    val grade: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "prayer_settings")
data class PrayerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val isAutoLocation: Boolean = false,
    val country: String = "Egypt",
    val countryArabic: String = "مصر",
    val city: String = "Cairo",
    val cityArabic: String = "القاهرة",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val calculationMethodId: Int = 5, // 5 = Egyptian General Authority of Survey
    val juristicMethodId: Int = 0, // 0 = Shafi/Maliki/Hanbali, 1 = Hanafi
    val fajrAdjustmentMinutes: Int = 0,
    val dhuhrAdjustmentMinutes: Int = 0,
    val asrAdjustmentMinutes: Int = 0,
    val maghribAdjustmentMinutes: Int = 0,
    val ishaAdjustmentMinutes: Int = 0,
    val notificationsEnabled: Boolean = true,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_prayer_times")
data class CachedPrayerTimesEntity(
    @PrimaryKey val cacheKey: String, // e.g. "Cairo_Egypt_2026-08-25"
    val locationTitle: String,
    val fajrTime: String,
    val sunriseTime: String,
    val dhuhrTime: String,
    val asrTime: String,
    val maghribTime: String,
    val ishaTime: String,
    val hijriDate: String,
    val gregorianDate: String,
    val timestamp: Long = System.currentTimeMillis()
)

