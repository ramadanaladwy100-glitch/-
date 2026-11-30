package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TarteeliDao {
    @Query("DELETE FROM bookmarks") suspend fun clearBackupBookmarks()
    @Query("DELETE FROM khatmat") suspend fun clearBackupKhatmat()
    // User Stats
    @Query("SELECT * FROM user_stats WHERE id = 1")
    fun getUserStats(): Flow<UserStatsEntity?>

    @Query("SELECT * FROM user_stats WHERE id = 1")
    suspend fun getUserStatsOnce(): UserStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUserStats(stats: UserStatsEntity)

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Delete
    suspend fun deleteBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun deleteBookmarkByAyah(surahNumber: Int, ayahNumber: Int)

    // Khatmat
    @Query("SELECT * FROM khatmat ORDER BY id DESC")
    fun getAllKhatmat(): Flow<List<KhatmaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKhatma(khatma: KhatmaEntity): Long

    @Update
    suspend fun updateKhatma(khatma: KhatmaEntity)

    @Delete
    suspend fun deleteKhatma(khatma: KhatmaEntity)

    // Favorite Audio Tracks
    @Query("SELECT * FROM favorite_tracks ORDER BY timestamp DESC")
    fun getFavoriteTracks(): Flow<List<FavoriteTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteTrack(track: FavoriteTrackEntity): Long

    @Query("DELETE FROM favorite_tracks WHERE reciterId = :reciterId AND surahNumber = :surahNumber")
    suspend fun removeFavoriteTrack(reciterId: String, surahNumber: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_tracks WHERE reciterId = :reciterId AND surahNumber = :surahNumber)")
    suspend fun isTrackFavorite(reciterId: String, surahNumber: Int): Boolean

    // Community Questions
    @Query("SELECT * FROM community_questions ORDER BY timestamp DESC")
    fun getQuestionsNewest(): Flow<List<CommunityQuestionEntity>>

    @Query("SELECT * FROM community_questions ORDER BY likesCount DESC, timestamp DESC")
    fun getQuestionsMostActive(): Flow<List<CommunityQuestionEntity>>

    @Query("SELECT * FROM community_questions WHERE id = :id")
    suspend fun getQuestionById(id: Long): CommunityQuestionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: CommunityQuestionEntity): Long

    @Update
    suspend fun updateQuestion(question: CommunityQuestionEntity)

    @Delete
    suspend fun deleteQuestion(question: CommunityQuestionEntity)

    // Community Answers
    @Query("SELECT * FROM community_answers WHERE questionId = :questionId ORDER BY isBestAnswer DESC, likesCount DESC, timestamp ASC")
    fun getAnswersForQuestion(questionId: Long): Flow<List<CommunityAnswerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnswer(answer: CommunityAnswerEntity): Long

    @Update
    suspend fun updateAnswer(answer: CommunityAnswerEntity)

    @Query("UPDATE community_answers SET isBestAnswer = 0 WHERE questionId = :questionId")
    suspend fun clearBestAnswersForQuestion(questionId: Long)

    @Query("UPDATE community_answers SET isBestAnswer = :isBest WHERE id = :answerId")
    suspend fun setBestAnswer(answerId: Long, isBest: Boolean)

    // Tasbeeh Logs
    @Query("SELECT * FROM tasbeeh_logs ORDER BY timestamp DESC LIMIT 100")
    fun getTasbeehLogs(): Flow<List<TasbeehLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbeehLog(log: TasbeehLogEntity)

    // Favorite Hadiths
    @Query("SELECT * FROM favorite_hadiths ORDER BY timestamp DESC")
    fun getFavoriteHadiths(): Flow<List<FavoriteHadithEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteHadith(favorite: FavoriteHadithEntity)

    @Query("DELETE FROM favorite_hadiths WHERE hadithId = :hadithId")
    suspend fun removeFavoriteHadith(hadithId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_hadiths WHERE hadithId = :hadithId)")
    suspend fun isHadithFavorite(hadithId: String): Boolean

    // Prayer Settings
    @Query("SELECT * FROM prayer_settings WHERE id = 1")
    fun getPrayerSettings(): Flow<PrayerSettingsEntity?>

    @Query("SELECT * FROM prayer_settings WHERE id = 1")
    suspend fun getPrayerSettingsOnce(): PrayerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdatePrayerSettings(settings: PrayerSettingsEntity)

    // Cached Prayer Times
    @Query("SELECT * FROM cached_prayer_times WHERE cacheKey = :cacheKey")
    suspend fun getCachedPrayerTimes(cacheKey: String): CachedPrayerTimesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedPrayerTimes(cached: CachedPrayerTimesEntity)
}
