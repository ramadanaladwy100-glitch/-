package com.example.data.repository

import com.example.data.hadith.HadithDataProvider
import com.example.data.local.FavoriteHadithEntity
import com.example.data.local.TarteeliDao
import com.example.data.model.HadithBook
import com.example.data.model.HadithChapter
import com.example.data.model.HadithItem
import com.example.data.model.SeerahItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HadithRepository(private val dao: TarteeliDao) {

    val books: List<HadithBook> = HadithDataProvider.books
    val chapters: List<HadithChapter> = HadithDataProvider.chapters
    val seerahList: List<SeerahItem> = HadithDataProvider.seerahChapters

    val favoriteHadiths: Flow<List<FavoriteHadithEntity>> = dao.getFavoriteHadiths()

    fun getAllHadiths(): List<HadithItem> = HadithDataProvider.hadiths

    fun getHadithsByBook(bookId: String): List<HadithItem> {
        return HadithDataProvider.hadiths.filter { it.bookId == bookId }
    }

    fun getHadithsByChapter(chapterId: String): List<HadithItem> {
        return HadithDataProvider.hadiths.filter { it.chapterId == chapterId }
    }

    fun getChaptersByBook(bookId: String): List<HadithChapter> {
        return HadithDataProvider.chapters.filter { it.bookId == bookId }
    }

    fun searchHadiths(query: String): List<HadithItem> {
        if (query.isBlank()) return HadithDataProvider.hadiths
        val cleanQuery = query.trim().lowercase()
        return HadithDataProvider.hadiths.filter { item ->
            item.matn.contains(cleanQuery, ignoreCase = true) ||
            item.narrator.contains(cleanQuery, ignoreCase = true) ||
            item.explanation.contains(cleanQuery, ignoreCase = true) ||
            item.bookName.contains(cleanQuery, ignoreCase = true) ||
            item.chapterName.contains(cleanQuery, ignoreCase = true)
        }
    }

    fun searchSeerah(query: String): List<SeerahItem> {
        if (query.isBlank()) return HadithDataProvider.seerahChapters
        val cleanQuery = query.trim().lowercase()
        return HadithDataProvider.seerahChapters.filter { item ->
            item.title.contains(cleanQuery, ignoreCase = true) ||
            item.summary.contains(cleanQuery, ignoreCase = true) ||
            item.storyContent.contains(cleanQuery, ignoreCase = true) ||
            item.period.contains(cleanQuery, ignoreCase = true)
        }
    }

    suspend fun toggleFavorite(hadith: HadithItem) {
        val isFav = dao.isHadithFavorite(hadith.id)
        if (isFav) {
            dao.removeFavoriteHadith(hadith.id)
        } else {
            dao.insertFavoriteHadith(
                FavoriteHadithEntity(
                    hadithId = hadith.id,
                    bookId = hadith.bookId,
                    bookName = hadith.bookName,
                    matn = hadith.matn,
                    narrator = hadith.narrator,
                    grade = hadith.grade
                )
            )
        }
    }

    suspend fun isFavorite(hadithId: String): Boolean {
        return dao.isHadithFavorite(hadithId)
    }

    fun getHadithOfTheDay(): HadithItem {
        return HadithDataProvider.getHadithOfTheDay()
    }
}
