package com.example.data.model

data class PrayerTimeItem(
    val nameArabic: String,
    val nameEnglish: String,
    val timeFormatted: String,
    val hour24: Int,
    val minute: Int,
    val isNext: Boolean = false,
    val isPassed: Boolean = false,
    val iconName: String
)

data class PrayerTimesData(
    val fajr: PrayerTimeItem,
    val sunrise: PrayerTimeItem,
    val dhuhr: PrayerTimeItem,
    val asr: PrayerTimeItem,
    val maghrib: PrayerTimeItem,
    val isha: PrayerTimeItem,
    val imsak: PrayerTimeItem? = null,
    val midnight: PrayerTimeItem? = null,
    val nextPrayerName: String,
    val timeRemainingFormatted: String,
    val hijriDateFormatted: String,
    val gregorianDateFormatted: String,
    val locationName: String = "القاهرة، مصر",
    val calculationMethodName: String = "الهيئة المصرية العامة للمساحة",
    val isLiveApi: Boolean = true
) {
    val allPrayers: List<PrayerTimeItem>
        get() = listOf(fajr, sunrise, dhuhr, asr, maghrib, isha)
}

data class CityInfo(
    val id: String,
    val nameArabic: String,
    val nameEnglish: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String = "UTC"
)

data class CountryInfo(
    val id: String,
    val nameArabic: String,
    val nameEnglish: String,
    val flagEmoji: String,
    val defaultMethodId: Int,
    val cities: List<CityInfo>
)

data class CalculationMethodInfo(
    val id: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val description: String
)

data class JuristicSchoolInfo(
    val id: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val description: String
)

data class PrayerSettings(
    val isAutoLocation: Boolean = false,
    val country: String = "Egypt",
    val countryArabic: String = "مصر",
    val city: String = "Cairo",
    val cityArabic: String = "القاهرة",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val calculationMethodId: Int = 5,
    val juristicMethodId: Int = 0,
    val fajrAdjustmentMinutes: Int = 0,
    val dhuhrAdjustmentMinutes: Int = 0,
    val asrAdjustmentMinutes: Int = 0,
    val maghribAdjustmentMinutes: Int = 0,
    val ishaAdjustmentMinutes: Int = 0,
    val notificationsEnabled: Boolean = true,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)
