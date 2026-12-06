package com.example.data.model

data class Surah(
    val number: Int,
    val name: String,
    val englishName: String,
    val revelationType: String, // مكية / مدنية
    val versesCount: Int,
    val startPage: Int,
    val juz: Int
)

data class Ayah(
    val numberInSurah: Int,
    val globalNumber: Int,
    val surahNumber: Int,
    val surahName: String,
    val text: String,
    val cleanText: String, // Without diacritics for fast search
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val tafsir: String,
    val tafsir2: String = ""
)

data class QuranPage(
    val pageNumber: Int,
    val juzNumber: Int,
    val hizbNumber: Int,
    val surahName: String,
    val ayahs: List<Ayah>
)

data class Bookmark(
    val id: Long = 0,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val note: String,
    val colorHex: String,
    val timestamp: Long = System.currentTimeMillis()
)
