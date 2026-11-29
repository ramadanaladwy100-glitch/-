package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AladhanResponse(
    val code: Int? = null,
    val status: String? = null,
    val data: AladhanData? = null
)

@JsonClass(generateAdapter = true)
data class AladhanData(
    val timings: AladhanTimings? = null,
    val date: AladhanDate? = null,
    val meta: AladhanMeta? = null
)

@JsonClass(generateAdapter = true)
data class AladhanTimings(
    @Json(name = "Fajr") val fajr: String? = null,
    @Json(name = "Sunrise") val sunrise: String? = null,
    @Json(name = "Dhuhr") val dhuhr: String? = null,
    @Json(name = "Asr") val asr: String? = null,
    @Json(name = "Sunset") val sunset: String? = null,
    @Json(name = "Maghrib") val maghrib: String? = null,
    @Json(name = "Isha") val isha: String? = null,
    @Json(name = "Imsak") val imsak: String? = null,
    @Json(name = "Midnight") val midnight: String? = null,
    @Json(name = "Firstthird") val firstThird: String? = null,
    @Json(name = "Lastthird") val lastThird: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanDate(
    val readable: String? = null,
    val timestamp: String? = null,
    val hijri: AladhanHijri? = null,
    val gregorian: AladhanGregorian? = null
)

@JsonClass(generateAdapter = true)
data class AladhanHijri(
    val date: String? = null,
    val format: String? = null,
    val day: String? = null,
    val weekday: AladhanWeekday? = null,
    val month: AladhanMonth? = null,
    val year: String? = null,
    val holidays: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class AladhanGregorian(
    val date: String? = null,
    val format: String? = null,
    val day: String? = null,
    val weekday: AladhanWeekday? = null,
    val month: AladhanMonth? = null,
    val year: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanWeekday(
    val en: String? = null,
    val ar: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanMonth(
    val number: Int? = null,
    val en: String? = null,
    val ar: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanMeta(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null,
    val method: AladhanMethod? = null
)

@JsonClass(generateAdapter = true)
data class AladhanMethod(
    val id: Int? = null,
    val name: String? = null
)
