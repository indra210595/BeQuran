package com.bequran

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

interface EquranAPI {
    @GET("surat")
    suspend fun getDaftarSurat(): SuratResponse

    @GET("surat/{id}")
    suspend fun getDetailSurat(@Path("id") id: Int): DetailSuratResponse
}

object ApiClient {
    val api: EquranAPI = Retrofit.Builder()
        .baseUrl("https://equran.id/api/v2/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(EquranAPI::class.java)
}
