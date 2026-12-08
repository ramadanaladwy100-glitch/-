package com.example.data.repository

import com.example.data.local.BookmarkEntity
import com.example.data.local.KhatmaEntity
import com.example.data.local.TarteeliDao
import com.example.data.local.UserStatsEntity
import com.example.data.model.Ayah
import com.example.data.model.Bookmark
import com.example.data.model.QuranPage
import com.example.data.model.Surah
import com.example.data.quran.QuranDataProvider
import com.example.data.quran.QuranSurahTextProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QuranRepository(private val dao: TarteeliDao) {

    fun getSurahList(): List<Surah> = QuranDataProvider.surahList

    fun getSurah(surahNumber: Int): Surah? {
        return QuranDataProvider.surahList.find { it.number == surahNumber }
    }

    fun getAyahsForSurah(surahNumber: Int): List<Ayah> {
        return QuranSurahTextProvider.getAyahsForSurah(surahNumber)
    }

    fun getPage(pageNumber: Int): QuranPage {
        return QuranSurahTextProvider.getPage(pageNumber)
    }

    fun searchQuran(query: String): List<Ayah> {
        if (query.isBlank() || query.length < 2) return emptyList()
        val normalizedQuery = QuranDataProvider.normalizeArabic(query)
        val results = mutableListOf<Ayah>()

        for (surahId in 1..114) {
            if (results.size >= 100) break
            val ayahs = QuranSurahTextProvider.getAyahsForSurah(surahId)
            for (ayah in ayahs) {
                if (ayah.cleanText.contains(normalizedQuery, ignoreCase = true) ||
                    QuranDataProvider.normalizeArabic(ayah.surahName).contains(normalizedQuery) ||
                    QuranDataProvider.normalizeArabic(ayah.tafsir).contains(normalizedQuery)) {
                    results.add(ayah)
                }
            }
        }
        return results
    }

    // User Stats & Reading Progress
    val userStats: Flow<UserStatsEntity?> = dao.getUserStats()

    suspend fun updateLastRead(surahNumber: Int, surahName: String, ayahNumber: Int, pageNumber: Int) {
        val current = dao.getUserStatsOnce() ?: UserStatsEntity()
        dao.insertOrUpdateUserStats(
            current.copy(
                lastReadSurahNumber = surahNumber,
                lastReadSurahName = surahName,
                lastReadAyahNumber = ayahNumber,
                lastReadPageNumber = pageNumber
            )
        )
    }

    suspend fun incrementWirdPage(targetChange: Int = 1) {
        val current = dao.getUserStatsOnce() ?: UserStatsEntity()
        val newPages = (current.todayWirdPagesRead + targetChange).coerceAtLeast(0)
        dao.insertOrUpdateUserStats(
            current.copy(
                todayWirdPagesRead = newPages,
                totalPagesRead = current.totalPagesRead + targetChange
            )
        )
    }

    suspend fun setDailyWirdTarget(pages: Int) {
        val current = dao.getUserStatsOnce() ?: UserStatsEntity()
        dao.insertOrUpdateUserStats(current.copy(dailyWirdTargetPages = pages))
    }

    suspend fun incrementTasbeeh(amount: Int = 1) {
        val current = dao.getUserStatsOnce() ?: UserStatsEntity()
        dao.insertOrUpdateUserStats(current.copy(totalTasbeehCount = current.totalTasbeehCount + amount))
    }

    suspend fun addRadioListeningMinutes(minutes: Int) {
        val current = dao.getUserStatsOnce() ?: UserStatsEntity()
        dao.insertOrUpdateUserStats(current.copy(totalRadioListeningMinutes = current.totalRadioListeningMinutes + minutes))
    }

    // Bookmarks
    val bookmarks: Flow<List<Bookmark>> = dao.getAllBookmarks().map { list ->
        list.map {
            Bookmark(
                id = it.id,
                surahNumber = it.surahNumber,
                surahName = it.surahName,
                ayahNumber = it.ayahNumber,
                pageNumber = it.pageNumber,
                note = it.note,
                colorHex = it.colorHex,
                timestamp = it.timestamp
            )
        }
    }

    suspend fun addBookmark(surahNumber: Int, surahName: String, ayahNumber: Int, pageNumber: Int, note: String = "", colorHex: String = "#C9972C") {
        dao.insertBookmark(
            BookmarkEntity(
                surahNumber = surahNumber,
                surahName = surahName,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                note = note,
                colorHex = colorHex
            )
        )
    }

    suspend fun deleteBookmark(id: Long) {
        dao.deleteBookmark(BookmarkEntity(id = id, surahNumber = 0, surahName = "", ayahNumber = 0, pageNumber = 0, note = "", colorHex = ""))
    }

    // Khatmat
    val khatmat: Flow<List<KhatmaEntity>> = dao.getAllKhatmat()

    suspend fun createKhatma(title: String, targetDays: Int): Long {
        return dao.insertKhatma(
            KhatmaEntity(
                title = title,
                currentPagesRead = 0,
                totalPages = 604,
                startDate = System.currentTimeMillis(),
                targetDays = targetDays.coerceAtLeast(1),
                isCompleted = false
            )
        )
    }

    suspend fun deleteKhatma(khatma: KhatmaEntity) {
        dao.deleteKhatma(khatma)
    }

    suspend fun updateKhatmaProgress(khatma: KhatmaEntity, pagesRead: Int) {
        val completed = pagesRead >= khatma.totalPages
        dao.updateKhatma(khatma.copy(currentPagesRead = pagesRead, isCompleted = completed))
        if (completed) {
            val current = dao.getUserStatsOnce() ?: UserStatsEntity()
            dao.insertOrUpdateUserStats(current.copy(totalKhatmatCount = current.totalKhatmatCount + 1))
        }
    }
}
