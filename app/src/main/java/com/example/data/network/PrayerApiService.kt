package com.example.data.network

import retrofit2.http.GET
import retrofit2.http.Query

interface PrayerApiService {

    @GET("v1/timingsByCity")
    suspend fun getTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int? = null,
        @Query("school") school: Int? = null
    ): AladhanResponse

    @GET("v1/timings")
    suspend fun getTimingsByCoordinates(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int? = null,
        @Query("school") school: Int? = null
    ): AladhanResponse
}
