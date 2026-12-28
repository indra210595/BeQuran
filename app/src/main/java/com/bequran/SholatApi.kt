package com.bequran

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class AladhanResponse(
    val code: Int,
    val data: AladhanData
)

data class AladhanData(
    val timings: PrayerTimings
)

data class PrayerTimings(
    val Imsak: String,
    val Fajr: String,
    val Sunrise: String,
    val Dhuhr: String,
    val Asr: String,
    val Maghrib: String,
    val Isha: String
)

interface AladhanAPI {
    // method=20 -> KEMENAG (Kementerian Agama Republik Indonesia)
    @GET("timings/{date}")
    suspend fun getTimings(
        @Path("date") date: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 20
    ): AladhanResponse
}

object SholatApiClient {
    val api: AladhanAPI = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/v1/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AladhanAPI::class.java)
}
